package org.medtroniclabs.uhis.offlinesync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.delay
import org.medtroniclabs.uhis.appextensions.hideNotification
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineConstant.KEY_REQUESTS_ID
import org.medtroniclabs.uhis.db.local.RoomHelper
import org.medtroniclabs.uhis.network.utils.ConnectivityManager
import org.medtroniclabs.uhis.repo.OfflineSyncRepository
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@HiltWorker
class GetSyncStatusWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted userParameter: WorkerParameters,
    private val roomHelper: RoomHelper,
    private val offlineSyncRepository: OfflineSyncRepository,
) : CoroutineWorker(context, userParameter) {
    @Inject
    lateinit var connectivityManager: ConnectivityManager

    private val retryCount = 15 // 1 (1*4 - try) initial Call + 3 (3*4 - try) retry
    private val timeDelayForPolling = (45 * 1000L) // 45 seconds once

    override suspend fun doWork(): Result {
        val context = applicationContext
        val requestIds = inputData.getStringArray(KEY_REQUESTS_ID)
        repeat(retryCount) {
            if (!connectivityManager.isNetworkAvailable()) {
                return Result.failure(getFailure())
            }

            var isAllEntitiesSynced = true
            if (!requestIds.isNullOrEmpty()) {
                isAllEntitiesSynced = offlineSyncRepository.getSyncStatusForOffline(requestIds[0])
            }

            if (isAllEntitiesSynced) {
                SecuredPreference.remove(SecuredPreference.EnvironmentKey.OFFLINE_SYNC_REQUEST_ID.name)

                val villageIds = roomHelper.getAllSubVillageIds()
                val lastSyncedAt =
                    SecuredPreference.getString(SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED.name)
                return if (offlineSyncRepository.fetchSyncedData(villageIds, lastSyncedAt)) {
                    Result.success()
                } else {
                    Result.failure()
                }
            } else {
                delay(timeDelayForPolling.milliseconds)
            }
        }
        context.hideNotification()
        return Result.failure()
    }

    private fun getFailure(): Data =
        Data
            .Builder()
            .putString("failureReason", "Network Not available")
            .build()
}
