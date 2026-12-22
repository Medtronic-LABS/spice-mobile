package org.medtroniclabs.uhis.ui.boarding.viewmodel

import android.content.Context
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.appextensions.postError
import org.medtroniclabs.uhis.appextensions.postLoading
import org.medtroniclabs.uhis.appextensions.postSuccess
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.ncd.DeviceDetails
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineConstant
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.network.DeviceInformation
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.utils.ConnectivityManager
import org.medtroniclabs.uhis.repo.MetaRepository
import org.medtroniclabs.uhis.repo.OfflineSyncRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import org.medtroniclabs.uhis.ui.boarding.ResourceLoadingSyncProgress
import javax.inject.Inject

@HiltViewModel
class ResourceLoadingViewModel @Inject constructor(
    private val metaRepository: MetaRepository,
    private val offlineSyncRepository: OfflineSyncRepository,
    private val connectivityManager: ConnectivityManager,
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
) : BaseViewModel(dispatcherIO) {
    val oldUserDataSync = MutableLiveData<Resource<List<String>?>>()
    val metaDataCompleteLiveData = MutableLiveData<Resource<Boolean>>()
    val deviceDetailsLiveData = MutableLiveData<Resource<DeviceDetails>>()
    val householdsLiveData = MutableLiveData<Resource<Boolean>>()
    val ncdFollowUpLiveData = MutableLiveData<Resource<Boolean>>()

    /** Posted once the login has uploaded what it could and stopped for a data correction. */
    val dataCorrectionHoldLiveData = MutableLiveData<Boolean>()

    /** 0–100 cumulative sync progress for the resource loading screen. */
    val syncProgressPercent = MutableLiveData(0)

    private val syncDelay = 20 * 1000L // 20 Sec
    var changeFacility = false

    /** Single callback for repositories; avoids repeating `{ …(it) }` at every call site. */
    private val onSyncProgress: (Int) -> Unit = { percent ->
        syncProgressPercent.postValue(percent.coerceIn(0, 100))
    }

    fun syncOldUserData() {
        viewModelScope.launch(dispatcherIO) {
            oldUserDataSync.postLoading()
            try {
                val requestIds = offlineSyncRepository.postOfflineUnSyncedChangesWithMutex(OfflineConstant.SYNC_MODE_MANUAL)
                oldUserDataSync.postSuccess(requestIds)
            } catch (_: Exception) {
                oldUserDataSync.postSuccess(null)
            }
        }
    }

    fun getMetaDataInformation() {
        viewModelScope.launch(dispatcherIO) {
            metaDataCompleteLiveData.postLoading()
            onSyncProgress(ResourceLoadingSyncProgress.USER_DATA_REQUEST_PENDING)
            if (!connectivityManager.isNetworkAvailable()) {
                onSyncProgress(0)
                metaDataCompleteLiveData.postError()
                return@launch
            }
            metaDataCompleteLiveData.postValue(
                metaRepository.getMetaDataInformation(
                    changeFacility,
                    onSyncProgress,
                    storeLocationData = true,
                ),
            )
        }
    }

    fun updateDeviceDetails(context: Context) {
        viewModelScope.launch(dispatcherIO) {
            deviceDetailsLiveData.postLoading()
            onSyncProgress(ResourceLoadingSyncProgress.USER_DATA_REQUEST_PENDING)
            if (!connectivityManager.isNetworkAvailable()) {
                onSyncProgress(0)
                deviceDetailsLiveData.postError()
                return@launch
            }
            deviceDetailsLiveData.postValue(
                metaRepository.updateDeviceDetails(DeviceInformation.getDeviceDetails(context)),
            )
        }
    }

    fun downloadInitialDetails() {
        viewModelScope.launch(dispatcherIO) {
            householdsLiveData.postLoading()

            if (!getSyncStatus()) {
                householdsLiveData.postError()
                return@launch
            }
            onSyncProgress(ResourceLoadingSyncProgress.SYNC_STATUS_COMPLETE)

            if (!checkAndProceedVillageChange()) {
                return@launch
            }
            onSyncProgress(ResourceLoadingSyncProgress.VILLAGE_CHECK_COMPLETE)

            val resyncScope = offlineSyncRepository.pendingResyncScope()
            if (resyncScope == null) {
                offlineSyncRepository.getInsertOrUpdateLocalData(householdsLiveData, onSyncProgress)
            } else if (flushLocalChangesForResync()) {
                offlineSyncRepository.applyResync(resyncScope, householdsLiveData, onSyncProgress)
            } else {
                householdsLiveData.postError()
            }
        }
    }

    /**
     * True when the backend is correcting this user's data and the device must not load the app.
     */
    fun isResyncFrozen(): Boolean = SecuredPreference.getBoolean(SecuredPreference.EnvironmentKey.RESYNC_FROZEN)

    /**
     * Uploads every pending local change, so it reaches the backend before the correction, then
     * stops the login. Stops whatever the upload result; anything left is uploaded before the
     * reset that follows the release. The event reports whether anything is still unsynced, which
     * the batch status alone can't tell: a resolved batch can still leave rows behind.
     */
    fun holdForDataCorrection() {
        viewModelScope.launch(dispatcherIO) {
            val isUploaded = getSyncStatus() &&
                run {
                    offlineSyncRepository.uploadPendingChanges()
                    confirmLocalChangesUploaded() == null
                }
            offlineSyncRepository.logResyncFrozen(isUploaded)
            dataCorrectionHoldLiveData.postValue(true)
        }
    }

    /**
     * Uploads pending local changes before a resync deletes anything.
     *
     * @return false when the upload did not resolve or unsynced rows remain
     */
    private suspend fun flushLocalChangesForResync(): Boolean {
        offlineSyncRepository.uploadPendingChangesForResync()
        val blockedStage = confirmLocalChangesUploaded() ?: return true
        offlineSyncRepository.logResyncBlocked(blockedStage)
        return false
    }

    /**
     * Polls the upload batch, then checks that nothing a delete would remove is still unsynced.
     *
     * @return the stage that is blocking, or null when every local change has reached the backend
     */
    private suspend fun confirmLocalChangesUploaded(): String? {
        if (!getSyncStatus()) {
            return STAGE_UPLOAD_BATCH
        }
        if (offlineSyncRepository.hasUnsyncedLocalData()) {
            return STAGE_UNSYNCED_ROWS
        }
        return null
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
            delay(syncDelay)
        }

        return false
    }

    private suspend fun checkAndProceedVillageChange(): Boolean {
        val prefKey = SecuredPreference.EnvironmentKey.VILLAGE_IDS.name
        val oldVillageIds = SecuredPreference.getLongList(prefKey)
        val newVillageIds = metaRepository.getAllSubVillageIds()
        if (oldVillageIds.isNotEmpty()) {
            val changedVillage = oldVillageIds.subtract(newVillageIds.toSet())
            val newlyAddedVillage = newVillageIds.subtract(oldVillageIds.toSet())
            // Existing village changed remove all data and fresh download for all villages
            if (changedVillage.isNotEmpty()) {
                // The full download that follows deletes every synced table, so every local
                // change - drafts included - must have reached the backend first. On failure
                // VILLAGE_IDS stays unsaved, and the retry detects the change again.
                offlineSyncRepository.uploadPendingChanges()
                if (confirmLocalChangesUploaded() != null) {
                    householdsLiveData.postError()
                    return false
                }
                offlineSyncRepository.clearLastSyncWatermarks()
            } else if (newlyAddedVillage.isNotEmpty()) {
                if (!offlineSyncRepository.fetchSyncedData(newlyAddedVillage.toList(), isNewVillageSync = true)) {
                    householdsLiveData.postError()
                    return false
                }
                onSyncProgress(ResourceLoadingSyncProgress.PARTIAL_VILLAGE_SYNC_DONE)
            }
        }

        SecuredPreference.saveLongList(prefKey, newVillageIds)
        return true
    }

    fun markSyncProgressComplete() {
        onSyncProgress(ResourceLoadingSyncProgress.LOCAL_PERSIST_COMPLETE)
    }

    private companion object {
        const val STAGE_UPLOAD_BATCH = "upload_batch"
        const val STAGE_UNSYNCED_ROWS = "unsynced_rows"
    }
}
