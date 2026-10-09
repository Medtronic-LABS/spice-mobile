package org.medtroniclabs.uhis.offlinesync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.delay
import org.medtroniclabs.uhis.app.analytics.db.AnalyticsRepository
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.hideNotification
import org.medtroniclabs.uhis.appextensions.showNotification
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineConstant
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
) : CoroutineWorker(context, userParameter) {
    // For automatic
    private val syncDelay = 10 * 1000L // 10 Sec

    private val fetchDelay = 10 * 1000L // 10 Sec

    override suspend fun doWork(): Result {
        val context = applicationContext
        context.showNotification()
        analyticsRepository.logEvent(AnalyticsDefinedParams.SCHEDULED_SYNC_STARTED)

        // 1. Update status for old request Id
        if (!getSyncStatus()) {
            context.hideNotification()
            logScheduledSyncFailure("getSyncStatus")
            return Result.failure()
        }

        // 2. Post Local changes and Get Status
        if (!postLocalChanges()) {
            context.hideNotification()
            logScheduledSyncFailure("postLocalChanges")
            return Result.failure()
        }

        delay(fetchDelay.milliseconds)

        // 3. Fetch Sync data with last synced at
        context.hideNotification()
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
                SecuredPreference.remove(SecuredPreference.EnvironmentKey.OFFLINE_SYNC_REQUEST_ID.name, commit = true)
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
        SecuredPreference.remove(SecuredPreference.EnvironmentKey.OFFLINE_SYNC_REQUEST_ID.name, commit = true)
        val villageIds = metaRepository.getAllSubVillageIds()
        val lastSyncedAt = SecuredPreference.getString(SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED.name)
        return offlineSyncRepository.fetchSyncedData(villageIds, lastSyncedAt)
    }
}
