package org.medtroniclabs.uhis.ui.landing.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.medtroniclabs.uhis.appextensions.postLoading
import org.medtroniclabs.uhis.data.UserProfile
import org.medtroniclabs.uhis.data.ncd.NCDSupportRequest
import org.medtroniclabs.uhis.db.entity.HealthFacilityEntity
import org.medtroniclabs.uhis.db.entity.MenuEntity
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.network.SingleLiveEvent
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.repo.AssessmentRepository
import org.medtroniclabs.uhis.repo.ConfigRefreshResult
import org.medtroniclabs.uhis.repo.MetaRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import javax.inject.Inject

@HiltViewModel
class LandingViewModel @Inject constructor(
    private val metaRepository: MetaRepository,
    private val assessmentRepository: AssessmentRepository,
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
    private val isNonProd: Boolean,
) : BaseViewModel(dispatcherIO) {
    val menuListLiveData = MutableLiveData<Resource<List<MenuEntity>>>()
    val userProfileLiveData = MutableLiveData<Resource<UserProfile>>()
    val userHealthFacilityLiveData = MutableLiveData<Resource<ArrayList<HealthFacilityEntity>>>()

    val patientUpdateResponse = SingleLiveEvent<Resource<String>>()
    var enteredSupportReason: String? = null
    private val supportResponseMutableLiveData = SingleLiveEvent<Resource<String>>()
    val supportResponseLiveData: LiveData<Resource<String>>
        get() = supportResponseMutableLiveData

    var isSupport = false

    fun getMenus() {
        viewModelScope.launch(dispatcherIO) {
            menuListLiveData.postLoading()
            menuListLiveData.postValue(metaRepository.getMenu())
        }
    }

    fun getUserProfile() {
        viewModelScope.launch(dispatcherIO) {
            userProfileLiveData.postLoading()
            userProfileLiveData.postValue(metaRepository.getUserProfile())
        }
    }

    fun getUserHealthFacility() {
        viewModelScope.launch(dispatcherIO) {
            userHealthFacilityLiveData.postLoading()
            userHealthFacilityLiveData.postValue(metaRepository.getUserHealthFacility())
        }
    }

    fun createSupportRequest(request: NCDSupportRequest) {
        viewModelScope.launch(dispatcherIO) {
            supportResponseMutableLiveData.postLoading()
            patientUpdateResponse.postValue(metaRepository.createSupportRequest(request))
        }
    }

    /**
     * Safety net for assessments left in the Draft sync status by a killed/crashed session
     * (e.g. the app was force-closed mid-assessment). Landing is reached fresh every time, so
     * any assessment flow that was still open is definitely no longer active - safe to promote.
     */
    fun promoteDraftAssessmentsToNotSynced() {
        viewModelScope.launch(dispatcherIO) {
            assessmentRepository.promoteDraftAssessmentsToNotSynced()
        }
    }

    /**
     * Sequentially asks the backend whether this build is still allowed to run.
     * Returns a [Resource] following the same contract as [MetaRepository.checkAppVersion].
     */
    suspend fun checkAppVersion(): Resource<String> =
        withContext(dispatcherIO) {
            metaRepository.checkAppVersion()
        }

    /** App-foreground config version check; swallows all failures. */
    fun refreshConfigIfVersionChanged() {
        viewModelScope.launch(dispatcherIO) {
            // The Home screen loads its menu once; after a real re-pull, reload it quietly (no spinner) so the change shows.
            if (metaRepository.refreshConfigIfVersionChanged() == ConfigRefreshResult.REFRESHED) {
                menuListLiveData.postValue(metaRepository.getMenu())
            }
        }
    }

    fun isNonProdEnv() = isNonProd
}
