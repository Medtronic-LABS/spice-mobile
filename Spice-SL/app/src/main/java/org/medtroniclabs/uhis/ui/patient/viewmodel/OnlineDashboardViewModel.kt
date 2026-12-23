package org.medtroniclabs.uhis.ui.patient.viewmodel

import android.content.Context
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.common.StringConverter
import org.medtroniclabs.uhis.data.model.PatientFilterByDivisionDistrictUpazila
import org.medtroniclabs.uhis.data.registration.UserDashboardRequest
import org.medtroniclabs.uhis.data.registration.UserDashboardResponse
import org.medtroniclabs.uhis.db.entity.ChiefDomEntity
import org.medtroniclabs.uhis.db.entity.DistrictEntity
import org.medtroniclabs.uhis.db.entity.DivisionEntity
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.network.utils.ConnectivityManager
import org.medtroniclabs.uhis.repo.MedicalReviewRepository
import org.medtroniclabs.uhis.repo.OnBoardingRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import org.medtroniclabs.uhis.ui.patient.TeleSupportPatientCategory
import javax.inject.Inject

/**
 * Online Dashboard state and API calls.
 * [userDashboardDetails] holds the latest `kpis` response.
 * [patientCategory] is shared with the filter sheet. Default is All.
 * HE and TC also keep the selected location. Division or District is expanded
 * to assigned Upazila ids inside [getUserDashboardDetails].
 */
@HiltViewModel
class OnlineDashboardViewModel @Inject constructor(
    private val onBoardingRepo: OnBoardingRepository,
    private val medicalReviewRepo: MedicalReviewRepository,
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
) : BaseViewModel(dispatcherIO) {
    @Inject
    lateinit var connectivityManager: ConnectivityManager

    private val _userDashboardDetails = MutableStateFlow<Resource<UserDashboardResponse>?>(null)
    val userDashboardDetails: StateFlow<Resource<UserDashboardResponse>?> = _userDashboardDetails.asStateFlow()

    private val _patientCategory = MutableStateFlow(TeleSupportPatientCategory.ALL)
    val patientCategory: StateFlow<TeleSupportPatientCategory> = _patientCategory.asStateFlow()

    private val _location = MutableStateFlow<PatientFilterByDivisionDistrictUpazila?>(null)
    val location: StateFlow<PatientFilterByDivisionDistrictUpazila?> = _location.asStateFlow()

    private val _divisionList = MutableStateFlow<List<DivisionEntity>>(emptyList())
    val divisionList: StateFlow<List<DivisionEntity>> = _divisionList.asStateFlow()

    /**
     * TC District spinner values. Null means the list is still loading.
     */
    private val _districtList = MutableStateFlow<List<DistrictEntity>?>(null)
    val districtList: StateFlow<List<DistrictEntity>?> = _districtList.asStateFlow()

    /**
     * HE / TC Upazila spinner values. Null means the list is still loading.
     */
    private val _upazilaList = MutableStateFlow<List<ChiefDomEntity>?>(null)
    val upazilaList: StateFlow<List<ChiefDomEntity>?> = _upazilaList.asStateFlow()

    /**
     * True when this dashboard is the HE or TC Tele Support KPI screen.
     */
    val isLocationDashboard: Boolean = CommonUtils.isHealthEducator() || CommonUtils.isTeleCounselor()

    private var dashboardJob: Job? = null

    /**
     * Updates Patient Category after Apply. Same value does not emit again.
     */
    fun setPatientCategory(category: TeleSupportPatientCategory) {
        if (_patientCategory.value != category) {
            _patientCategory.value = category
        }
    }

    /**
     * Updates HE or TC location after Apply.
     * No location sends null. One selected Upazila is sent as-is.
     * TC Division-only or District-only is expanded when KPIs load.
     */
    fun setLocation(location: PatientFilterByDivisionDistrictUpazila?) {
        if (_location.value != location) {
            _location.value = location
        }
    }

    /**
     * Clears leftover District and Upazila spinner lists from a previous Filter open.
     */
    fun resetChildLocationLists() {
        _districtList.value = null
        _upazilaList.value = null
    }

    /**
     * Loads TC Division spinner values.
     * Does nothing when country id is missing.
     */
    fun getDivisionList() {
        SecuredPreference.getCountryId()?.let { countryId ->
            launch {
                _divisionList.value = medicalReviewRepo.getDivisionList(countryId)
            }
        }
    }

    /**
     * Loads TC District spinner values under the selected Division.
     */
    fun getDistrictList(divisionId: Long) {
        launch {
            _districtList.value = null
            _districtList.value =
                medicalReviewRepo.getDistrictList().filter { it.divisionId == divisionId }
        }
    }

    /**
     * Loads TC Upazila spinner values assigned under the selected District.
     */
    fun getUpazilaList(districtId: Long) {
        launch {
            _upazilaList.value = null
            _upazilaList.value = medicalReviewRepo.getChiefDomsByDistrictId(districtId)
        }
    }

    /**
     * Loads HE Upazila spinner values.
     * Health Educators have a single district, so assigned Upazilas are listed directly.
     */
    fun getHealthEducatorUpazilaList() {
        launch {
            _upazilaList.value = null
            _upazilaList.value = medicalReviewRepo.getAllChiefDoms()
        }
    }

    /**
     * Builds dashboard-count `upazilaIds` from the applied location.
     * No location stays null.
     * A selected Upazila is sent as-is.
     * TC Division-only or District-only expands to assigned Upazila ids.
     */
    private suspend fun resolveRequestUpazilaIds(): List<Long>? {
        val location = _location.value ?: return null
        return resolveDashboardUpazilaIds(location)
    }

    /**
     * Resolves request `upazilaIds` from a location filter.
     * A selected Upazila wins. Otherwise District or Division expands
     * to assigned Upazila ids. Returns an empty list when that location
     * has no assigned Upazila.
     */
    private suspend fun resolveDashboardUpazilaIds(location: PatientFilterByDivisionDistrictUpazila): List<Long> {
        val selectedUpazilaIds = location.upazilaIds?.takeIf { it.isNotEmpty() }?.distinct()
        if (selectedUpazilaIds != null) {
            return selectedUpazilaIds
        }
        val allUpazila = medicalReviewRepo.getAllChiefDoms()
        return when {
            location.districtId != null -> {
                allUpazila
                    .filter { it.districtId == location.districtId }
                    .map { it.id }
            }

            location.divisionId != null -> {
                val districtIds =
                    medicalReviewRepo
                        .getDistrictList()
                        .filter { it.divisionId == location.divisionId }
                        .mapTo(mutableSetOf()) { it.id }
                allUpazila
                    .filter { it.districtId in districtIds }
                    .map { it.id }
            }

            else -> {
                emptyList()
            }
        }.distinct()
    }

    /**
     * Loads dashboard KPIs. Needs network. Success stores `entity.kpis`.
     * HE / TC resolve location `upazilaIds` in this request.
     * Cancels the previous request so an older response cannot overwrite a newer filter.
     * On error, previous KPI data is cleared and an error message is stored.
     */
    fun getUserDashboardDetails(
        context: Context,
        request: UserDashboardRequest,
    ) {
        dashboardJob?.cancel()
        dashboardJob =
            viewModelScope.launch(dispatcherIO) {
                try {
                    _userDashboardDetails.value =
                        Resource(ResourceState.LOADING, _userDashboardDetails.value?.data)
                    if (connectivityManager.isNetworkAvailable()) {
                        val dashboardRequest =
                            if (isLocationDashboard) {
                                request.copy(upazilaIds = resolveRequestUpazilaIds())
                            } else {
                                request.copy(upazilaIds = null)
                            }
                        ensureActive()
                        val response = onBoardingRepo.getProviderDashboardDetails(dashboardRequest)
                        ensureActive()
                        if (response.isSuccessful) {
                            if (response.body()?.status == true) {
                                _userDashboardDetails.value =
                                    Resource(ResourceState.SUCCESS, response.body()?.entity)
                            } else {
                                _userDashboardDetails.value =
                                    Resource(
                                        ResourceState.ERROR,
                                        message = context.getString(R.string.something_went_wrong),
                                    )
                            }
                        } else {
                            _userDashboardDetails.value =
                                Resource(
                                    ResourceState.ERROR,
                                    message =
                                        StringConverter.getErrorMessage(response.errorBody())
                                            ?: context.getString(R.string.something_went_wrong),
                                )
                        }
                    } else {
                        _userDashboardDetails.value =
                            Resource(
                                ResourceState.ERROR,
                                message = context.getString(R.string.no_internet_error),
                            )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    _userDashboardDetails.value =
                        Resource(
                            ResourceState.ERROR,
                            message = context.getString(R.string.something_went_wrong),
                        )
                }
            }
    }
}
