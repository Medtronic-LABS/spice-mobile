package org.medtroniclabs.uhis.offlinesync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.delay
import org.medtroniclabs.uhis.app.analytics.db.AnalyticsRepository
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.hideNotification
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineConstant
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineConstant.KEY_REQUESTS_ID
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineSyncGate
import org.medtroniclabs.uhis.network.utils.ConnectivityManager
import org.medtroniclabs.uhis.repo.MetaRepository
import org.medtroniclabs.uhis.repo.OfflineSyncRepository
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeSource

@HiltWorker
class GetSyncStatusWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted userParameter: WorkerParameters,
    private val offlineSyncRepository: OfflineSyncRepository,
    private val analyticsRepository: AnalyticsRepository,
    private val metaRepository: MetaRepository,
    private val syncGate: OfflineSyncGate,
) : CoroutineWorker(context, userParameter) {
    @Inject
    lateinit var connectivityManager: ConnectivityManager

    private val retryCount = 15 // 1 (1*4 - try) initial Call + 3 (3*4 - try) retry
    private val timeDelayForPolling = (45 * 1000L) // 45 seconds once

    // WorkManager stops a worker after 10 minutes and reruns it from scratch, and this one holds
    // the gate for its whole execution - so overrunning does not just restart the poll, it also
    // keeps every ScheduledSyncWork trigger on the skip path meanwhile, leaving new local data
    // unposted. The poll loop alone can exceed that (retryCount x timeDelayForPolling = 11m15s)
    // before the gate wait and any HTTP time are counted, so the run is bounded here instead and
    // stops at whichever comes first. Measured from worker construction, which is immediately
    // before doWork, so the gate wait counts against it too.
    private val runtimeBudget = 8.minutes
    private val startedAt = TimeSource.Monotonic.markNow()

    // Deliberately shorter than ScheduledSyncWork's worst case rather than a bound on it: that
    // run sleeps ~100s (two 4x10s status-poll loops, the 10s post delay and the 10s fetch delay)
    // before counting any HTTP time, so on a slow link it outlasts this wait. Every second spent
    // waiting here comes out of the same WorkManager execution budget the polling loop below
    // already strains, so the gate times out instead - which is reported as "a sync is already
    // running", not as a failure of this one. See gateTimedOut.
    private val gateWaitTimeout = 2.minutes

    /**
     * Waits for ScheduledSyncWork to finish rather than skipping, because OfflineSyncActivity
     * observes this worker's id to drive the progress view and the completion state - a skipped
     * run would leave that UI waiting on a worker that never reports.
     */
    override suspend fun doWork(): Result = syncGate.runWhenFree(gateWaitTimeout) { pollAndFetch() } ?: gateTimedOut()

    /**
     * Reports that ScheduledSyncWork still held the gate when the wait ran out.
     *
     * Nothing has gone wrong here - a sync is simply still running - so this carries a reason the
     * UI can name, rather than the bare failure that made OfflineSyncActivity show a generic
     * sync-failed message for a healthy background run.
     */
    private suspend fun gateTimedOut(): Result {
        analyticsRepository.logEvent(
            eventName = AnalyticsDefinedParams.GET_SYNC_STATUS_GATE_WAIT_TIMEOUT,
            isCompleted = false,
        )
        return Result.failure(failureData(OfflineConstant.FAILURE_REASON_SYNC_IN_PROGRESS))
    }

    private suspend fun pollAndFetch(): Result {
        val context = applicationContext
        val requestIds = inputData.getStringArray(KEY_REQUESTS_ID)

        // Captured when this worker was enqueued and never re-read, so by the time it runs the
        // app may already have posted a newer batch. Everything below is scoped to this id.
        val polledRequestId = requestIds?.firstOrNull()

        analyticsRepository.logEvent(
            eventName = AnalyticsDefinedParams.GET_SYNC_STATUS_STARTED,
            additionalParams = mapOf(AnalyticsDefinedParams.SYNC_REQUEST_ID_COUNT to requestIds?.size.toString()),
        )
        // A plain loop rather than repeat(), so the budget check below can break out of it.
        var budgetExhausted = false
        var pollsRemaining = retryCount
        while (pollsRemaining > 0) {
            pollsRemaining--
            if (!connectivityManager.isNetworkAvailable()) {
                analyticsRepository.logEvent(
                    eventName = AnalyticsDefinedParams.GET_SYNC_STATUS_FAILED_NETWORK_UNAVAILABLE,
                    isCompleted = false,
                )
                return Result.failure(failureData(OfflineConstant.FAILURE_REASON_NO_NETWORK))
            }

            var isAllEntitiesSynced = true
            if (polledRequestId != null) {
                isAllEntitiesSynced = offlineSyncRepository.getSyncStatusForOffline(polledRequestId)
            }

            if (isAllEntitiesSynced) {
                // Only clears the preference when it still holds the id this worker polled. When
                // it was enqueued with no ids at all (the "nothing to post" path), there is no
                // batch to resolve and the preference must be left for whoever owns it.
                // This worker holds an id captured at enqueue time, so it is the likelier of the
                // two pollers to find itself superseded - the 11-Oct-2026 incident exactly.
                if (polledRequestId != null) {
                    offlineSyncRepository.clearPolledRequestId(polledRequestId)
                }

                val villageIds = metaRepository.getAllSubVillageIds()
                val lastSyncedAt =
                    SecuredPreference.getString(SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED.name)
                return if (offlineSyncRepository.fetchSyncedData(villageIds, lastSyncedAt)) {
                    analyticsRepository.logEvent(AnalyticsDefinedParams.GET_SYNC_STATUS_SUCCESS)
                    Result.success()
                } else {
                    analyticsRepository.logEvent(
                        eventName = AnalyticsDefinedParams.GET_SYNC_STATUS_FAILED_FETCH,
                        isCompleted = false,
                    )
                    Result.failure()
                }
            } else {
                // Stops before a sleep that would carry the run past its budget, rather than
                // being killed mid-flight at the 10-minute mark and rerun from scratch.
                if (runtimeBudget - startedAt.elapsedNow() < timeDelayForPolling.milliseconds) {
                    budgetExhausted = true
                    break
                }
                delay(timeDelayForPolling.milliseconds)
            }
        }
        context.hideNotification()
        analyticsRepository.logEvent(
            eventName = AnalyticsDefinedParams.GET_SYNC_STATUS_FAILED_RETRIES_EXHAUSTED,
            isCompleted = false,
            additionalParams = mapOf(
                // Which ceiling ended the run: the time budget or the poll count. Plain strings,
                // as in ScheduledSyncWork.logScheduledSyncFailure.
                AnalyticsDefinedParams.SYNC_STAGE to if (budgetExhausted) "runtimeBudget" else "pollsExhausted",
            ),
        )
        return Result.failure()
    }

    private fun failureData(reason: String): Data =
        Data
            .Builder()
            .putString(OfflineConstant.KEY_FAILURE_REASON, reason)
            .build()
}
