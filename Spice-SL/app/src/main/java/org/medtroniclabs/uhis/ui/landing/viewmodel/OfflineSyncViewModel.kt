package org.medtroniclabs.uhis.ui.landing.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.common.DateUtils.DATE_TIME_DISPLAY_FORMAT
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineConstant
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineSyncGate
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.model.landing.OfflineSyncEntityDetail
import org.medtroniclabs.uhis.network.utils.ConnectivityManager
import org.medtroniclabs.uhis.repo.AssessmentRepository
import org.medtroniclabs.uhis.repo.FollowUpRepository
import org.medtroniclabs.uhis.repo.HouseHoldRepository
import org.medtroniclabs.uhis.repo.OfflineSyncRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel
class OfflineSyncViewModel @Inject constructor(
    private val houseHoldRepository: HouseHoldRepository,
    private val assessmentRepository: AssessmentRepository,
    private val followUpRepository: FollowUpRepository,
    private val offlineSyncRepository: OfflineSyncRepository,
    private val syncGate: OfflineSyncGate,
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
) : BaseViewModel(dispatcherIO) {
    private val entityList = mutableListOf(
        OfflineSyncEntityDetail(R.string.households, 0),
        OfflineSyncEntityDetail(R.string.household_members, 0),
        OfflineSyncEntityDetail(R.string.assessments, 0),
        OfflineSyncEntityDetail(R.string.follow_up, 0),
    )

    @Inject
    lateinit var connectivityManager: ConnectivityManager

    val lastSyncedAtLiveData = MutableLiveData<String>()
    val unSyncedCountLiveData = MutableLiveData<List<OfflineSyncEntityDetail>>()
    val oldRequestIdsLiveData = MutableLiveData<List<String?>>()
    val progressLiveData = MutableLiveData<Int>()
    val postRequestIdsLiveData = MutableLiveData<List<String?>>()
    val statusLiveData = MutableLiveData<Pair<Boolean, String?>>()

    /** Emitted when a sync worker held the gate, so the manual upload never started. */
    val syncBlockedLiveData = MutableLiveData<Unit>()

    private var progressJob: Job? = null

    init {
        getLastSyncedAt()

        unSyncedCountLiveData.value = entityList
        getUnSyncedCount()

        viewModelScope.launch {
            val requestIds =
                SecuredPreference.getStringArray(SecuredPreference.EnvironmentKey.OFFLINE_SYNC_REQUEST_ID.name)
            requestIds?.let {
                oldRequestIdsLiveData.postValue(it.toList())
            }
        }
    }

    private fun getLastSyncedAt() {
        val utcLastSyncedAt =
            SecuredPreference.getString(SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED.name)

        if (utcLastSyncedAt != null) {
            val zonedDateTime = ZonedDateTime.parse(utcLastSyncedAt)
            val currentZoneDateTime = zonedDateTime.withZoneSameInstant(ZoneId.systemDefault())
            val formatter = DateTimeFormatter.ofPattern(DATE_TIME_DISPLAY_FORMAT)
            val formattedDateTime = currentZoneDateTime.format(formatter)
            lastSyncedAtLiveData.postValue(formattedDateTime)
        } else {
            lastSyncedAtLiveData.postValue("--")
        }
    }

    private fun updateSyncedCount(
        index: Int,
        unSyncedCount: Int,
    ) {
        entityList[index].unSyncedCount = unSyncedCount
        unSyncedCountLiveData.postValue(entityList)
    }

    private fun getUnSyncedCount() {
        viewModelScope.launch(dispatcherIO) {
            updateSyncedCount(0, houseHoldRepository.getUnSyncedHouseholdCount())
            updateSyncedCount(1, houseHoldRepository.getUnSyncedHouseholdMemberCount())
            updateSyncedCount(2, assessmentRepository.getUnSyncedAssessmentCount())
            updateSyncedCount(3, followUpRepository.getUnSyncedFollowUpCount())
        }
    }

    fun startUploadingData(minutes: Long = 3) {
        if (isPostOfflineSyncAlreadyRunning()) return
        viewModelScope.launch(dispatcherIO) {
            startProgress(minutes)
            // Takes the same gate the two sync workers use, and in the same order (gate first,
            // then the repository's posting mutex), so this can never deadlock against
            // ScheduledSyncWork. The posting mutex alone was not enough: it only stops two posts
            // overlapping, while ScheduledSyncWork releases it during its 10s delays and keeps
            // running. A manual post landing in one of those gaps overwrote
            // OFFLINE_SYNC_REQUEST_ID with its own batch, and the worker's batch - already marked
            // InProgress, so excluded from every later payload - was left with nothing to poll it.
            //
            // tryRun, not runWhenFree: the user is waiting on this tap, so a held gate is
            // reported as "a sync is already running" rather than silently spinning. Matches what
            // OfflineSyncActivity.isManualTriggerBlocked() already shows for the same situation.
            //
            // OFFLINE_SYNC_REQUEST_ID is saved by postOfflineUnSyncedChangesWithMutex() itself,
            // before it even attempts the post - no need to save it again here.
            val requestIds = syncGate.tryRun {
                offlineSyncRepository.postOfflineUnSyncedChangesWithMutex(OfflineConstant.SYNC_MODE_MANUAL)
            }

            if (requestIds == null) {
                progressJob?.cancel()
                syncBlockedLiveData.postValue(Unit)
                return@launch
            }

            postRequestIdsLiveData.postValue(requestIds)
        }
    }

    fun startProgress(minutes: Long) {
        val initialCounterGap = (minutes * 60 * 1000) / 90
        val retryCounterGap = (minutes * 60 * 1000) / 3
        progressJob = viewModelScope.launch(dispatcherIO) {
            repeat(90) {
                progressLiveData.postValue(it)
                delay(initialCounterGap.milliseconds)
            }

            repeat(10) {
                progressLiveData.postValue(90 + it)
                delay(retryCounterGap.milliseconds)
            }
        }
    }

    fun syncCompleted(
        isSuccess: Boolean = false,
        message: String? = null,
    ) {
        getLastSyncedAt()
        progressLiveData.postValue(100)
        progressJob?.cancel()
        statusLiveData.postValue(Pair(isSuccess, message))
    }

    fun isPostOfflineSyncAlreadyRunning() = offlineSyncRepository.isPostOfflineSyncAlreadyRunning()
}
