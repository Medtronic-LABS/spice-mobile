package org.medtroniclabs.uhis.ui.patient.viewmodel

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.appextensions.postError
import org.medtroniclabs.uhis.appextensions.postLoading
import org.medtroniclabs.uhis.appextensions.postSuccess
import org.medtroniclabs.uhis.common.StringConverter
import org.medtroniclabs.uhis.data.registration.UserDashboardRequest
import org.medtroniclabs.uhis.data.registration.UserDashboardResponse
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.utils.ConnectivityManager
import org.medtroniclabs.uhis.repo.OnBoardingRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import org.medtroniclabs.uhis.ui.patient.TeleSupportPatientCategory
import javax.inject.Inject

/**
 * Online Dashboard state and API calls.
 * [userDashboardDetails] holds the latest `kpis` response.
 * [patientCategory] is shared with the filter sheet. Default is All.
 */
@HiltViewModel
class OnlineDashboardViewModel @Inject constructor(
    private val onBoardingRepo: OnBoardingRepository,
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
) : BaseViewModel(dispatcherIO) {
    @Inject
    lateinit var connectivityManager: ConnectivityManager
    val userDashboardDetails = MutableLiveData<Resource<UserDashboardResponse>>()

    private val _patientCategory = MutableLiveData(TeleSupportPatientCategory.ALL)
    val patientCategory: LiveData<TeleSupportPatientCategory> = _patientCategory

    /**
     * Updates Patient Category after Apply. Same value does not emit again.
     */
    fun setPatientCategory(category: TeleSupportPatientCategory) {
        if (_patientCategory.value != category) {
            _patientCategory.value = category
        }
    }

    /**
     * Loads dashboard KPIs. Needs network. Success stores `entity.kpis`.
     */
    fun getUserDashboardDetails(
        context: Context,
        request: UserDashboardRequest,
    ) {
        viewModelScope.launch(dispatcherIO) {
            try {
                if (connectivityManager.isNetworkAvailable()) {
                    userDashboardDetails.postLoading()
                    val response = onBoardingRepo.getProviderDashboardDetails(request)
                    if (response.isSuccessful) {
                        if (response.body()?.status == true) {
                            userDashboardDetails.postSuccess(response.body()?.entity)
                        } else {
                            userDashboardDetails.postError()
                        }
                    } else {
                        userDashboardDetails.postError(StringConverter.getErrorMessage(response.errorBody()))
                    }
                } else {
                    userDashboardDetails.postError(context.getString(R.string.no_internet_error))
                }
            } catch (e: Exception) {
                userDashboardDetails.postError()
            }
        }
    }
}
