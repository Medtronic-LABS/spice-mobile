package org.medtroniclabs.uhis.offlinesync

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.delay
import org.medtroniclabs.uhis.app.analytics.db.AnalyticsRepository
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.getSyncForegroundInfo
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineConstant
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineSyncGate
import org.medtroniclabs.uhis.repo.MetaRepository
import org.medtroniclabs.uhis.repo.OfflineSyncRepository
import kotlin.time.Duration.Companion.milliseconds

@HiltWorker
class ScheduledSyncWork @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted userParameter: WorkerParameters,
    private val offlineSyncRepository: OfflineSyncRepository,
    private val analyticsRepository: AnalyticsRepository,
    private val metaRepository: MetaRepository,
    private val syncGate: OfflineSyncGate,
) : CoroutineWorker(context, userParameter) {
    // For automatic
    private val syncDelay = 10 * 1000L // 10 Sec

    private val fetchDelay = 10 * 1000L // 10 Sec

    /**
     * Skips the run outright when GetSyncStatusWorker holds the gate, rather than waiting for
     * it.
     *
     * Waiting would keep this worker RUNNING in a KEEP lane, which silently drops every
     * startBackgroundOfflineSync() trigger for the duration and risks WorkManager's execution
     * limit. Skipping is safe because that helper is called from eight places, so the next
     * user action re-enqueues: a skipped run is deferred work, not lost work.
     */
    override suspend fun doWork(): Result = syncGate.tryRun { runSync() } ?: skipRun()

    override suspend fun getForegroundInfo(): ForegroundInfo = applicationContext.getSyncForegroundInfo()

    /**
     * Reports a skipped run and completes successfully, so the unique lane reaches a terminal
     * state immediately instead of holding it with a retry.
     */
    private suspend fun skipRun(): Result {
        analyticsRepository.logEvent(
            eventName = AnalyticsDefinedParams.SCHEDULED_SYNC_SKIPPED_STATUS_ACTIVE,
            isCompleted = false,
        )
        return Result.success()
    }

    private suspend fun runSync(): Result {
        try {
            setForeground(getForegroundInfo())
        } catch (exception: IllegalStateException) {
            // Android 12+ may reject foreground service starts while the app is in the background.
            Log.w("ScheduledSyncWork", "Unable to start foreground sync; continuing as a normal worker", exception)
        }
        analyticsRepository.logEvent(AnalyticsDefinedParams.SCHEDULED_SYNC_STARTED)

        // 0. Config version check (no-op unless server sends a differing configVersion; never throws)
        metaRepository.refreshConfigIfVersionChanged()

        // 1. Update status for old request Id
        if (!getSyncStatus()) {
            logScheduledSyncFailure("getSyncStatus")
            return Result.failure()
        }

        // 2. Post Local changes and Get Status
        if (!postLocalChanges()) {
            logScheduledSyncFailure("postLocalChanges")
            return Result.failure()
        }

        delay(fetchDelay.milliseconds)

        // 3. Fetch Sync data with last synced at
        return if (fetchSyncedData()) {
            analyticsRepository.logEvent(AnalyticsDefinedParams.SCHEDULED_SYNC_SUCCESS)
            Result.success()
        } else {
            logScheduledSyncFailure("fetchSyncedData")
            Result.failure()
        }
    }

    private suspend fun logScheduledSyncFailure(stage: String) {
        analyticsRepository.logEvent(
            eventName = AnalyticsDefinedParams.SCHEDULED_SYNC_FAILED,
            isCompleted = false,
            additionalParams = mapOf(AnalyticsDefinedParams.SYNC_STAGE to stage),
        )
    }

    private suspend fun getSyncStatus(): Boolean {
        val requestIds =
            SecuredPreference.getStringArray(SecuredPreference.EnvironmentKey.OFFLINE_SYNC_REQUEST_ID.name)
        if (requestIds.isNullOrEmpty()) {
            return true
        }

        val uuid = requestIds[0]

        repeat(4) {
            if (offlineSyncRepository.getSyncStatusForOffline(uuid)) {
                // Scoped to the id this loop actually polled: a GetSyncStatusWorker may have
                // posted and stored a newer batch while these retries were sleeping.
                offlineSyncRepository.clearPolledRequestId(uuid)
                return true
            }
            delay(syncDelay.milliseconds)
        }

        return false
    }

    private suspend fun postLocalChanges(): Boolean {
        val requestIds = offlineSyncRepository.postOfflineUnSyncedChangesWithMutex(OfflineConstant.SYNC_MODE_AUTOMATIC)

        // OFFLINE_SYNC_REQUEST_ID is already saved by postOfflineUnSyncedChangesWithMutex() itself,
        // before it even attempts the post - no need to save it again here.
        if (requestIds.isNotEmpty()) {
            // Get Status for new request id
            delay(syncDelay.milliseconds)
            if (!getSyncStatus()) {
                return false
            }
        }

        return true
    }

    private suspend fun fetchSyncedData(): Boolean {
        // Deliberately does NOT clear OFFLINE_SYNC_REQUEST_ID. Every path that reaches here has
        // already been through getSyncStatus(), which clears the id when this run owns it, so an
        // unconditional clear could only ever discard an id belonging to a batch posted by
        // another worker during the fetch delay - which is the failure this change exists to fix.
        val villageIds = metaRepository.getAllSubVillageIds()
        val lastSyncedAt = SecuredPreference.getString(SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED.name)
        return offlineSyncRepository.fetchSyncedData(villageIds, lastSyncedAt)
    }
}
