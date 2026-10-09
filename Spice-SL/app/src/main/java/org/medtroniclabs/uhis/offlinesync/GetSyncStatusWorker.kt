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
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineConstant.KEY_REQUESTS_ID
import org.medtroniclabs.uhis.network.utils.ConnectivityManager
import org.medtroniclabs.uhis.repo.MetaRepository
import org.medtroniclabs.uhis.repo.OfflineSyncRepository
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@HiltWorker
class GetSyncStatusWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted userParameter: WorkerParameters,
    private val offlineSyncRepository: OfflineSyncRepository,
    private val analyticsRepository: AnalyticsRepository,
    private val metaRepository: MetaRepository,
) : CoroutineWorker(context, userParameter) {
    @Inject
    lateinit var connectivityManager: ConnectivityManager

    private val retryCount = 15 // 1 (1*4 - try) initial Call + 3 (3*4 - try) retry
    private val timeDelayForPolling = (45 * 1000L) // 45 seconds once

    override suspend fun doWork(): Result {
        val context = applicationContext
        val requestIds = inputData.getStringArray(KEY_REQUESTS_ID)
        analyticsRepository.logEvent(
            eventName = AnalyticsDefinedParams.GET_SYNC_STATUS_STARTED,
            additionalParams = mapOf(AnalyticsDefinedParams.SYNC_REQUEST_ID_COUNT to requestIds?.size.toString()),
        )
        repeat(retryCount) {
            if (!connectivityManager.isNetworkAvailable()) {
                analyticsRepository.logEvent(
                    eventName = AnalyticsDefinedParams.GET_SYNC_STATUS_FAILED_NETWORK_UNAVAILABLE,
                    isCompleted = false,
                )
                return Result.failure(getFailure())
            }

            var isAllEntitiesSynced = true
            if (!requestIds.isNullOrEmpty()) {
                isAllEntitiesSynced = offlineSyncRepository.getSyncStatusForOffline(requestIds[0])
            }

            if (isAllEntitiesSynced) {
                SecuredPreference.remove(SecuredPreference.EnvironmentKey.OFFLINE_SYNC_REQUEST_ID.name, commit = true)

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
                delay(timeDelayForPolling.milliseconds)
            }
        }
        context.hideNotification()
        analyticsRepository.logEvent(
            eventName = AnalyticsDefinedParams.GET_SYNC_STATUS_FAILED_RETRIES_EXHAUSTED,
            isCompleted = false,
        )
        return Result.failure()
    }

    private fun getFailure(): Data =
        Data
            .Builder()
            .putString("failureReason", "Network Not available")
            .build()
}
