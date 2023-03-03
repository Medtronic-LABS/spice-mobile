package com.medtroniclabs.spice.ui.screening.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medtroniclabs.spice.appextensions.postError
import com.medtroniclabs.spice.appextensions.postLoading
import com.medtroniclabs.spice.appextensions.postSuccess
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.db.tables.ConsentEntity
import com.medtroniclabs.spice.di.IoDispatcher
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.network.resource.Resource
import com.medtroniclabs.spice.ui.UIConstants
import com.medtroniclabs.spice.ui.screening.repo.ScreeningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TermsAndConditionViewModel @Inject constructor(
    private val screeningRepository: ScreeningRepository,
    @IoDispatcher private val dispatcherIO: CoroutineDispatcher
    ) :
    ViewModel() {

    var enrollmentConsent = false
    var isFromScreening = false
    var isFromSummaryPage = false
    var isFromDirectEnrollment = false
    var consentDoneLiveDate = MutableLiveData<Resource<String>>()
    var patientInitial = MutableLiveData<String?>()

    fun fetchConsentRawHTML() {
        viewModelScope.launch(dispatcherIO) {
            try {
                consentDoneLiveDate.postLoading()
                val response:ConsentEntity = if (enrollmentConsent){
                    screeningRepository.getConsentHtmlRawString(UIConstants.enrollmentUniqueID,SecuredPreference.getUserId())
                }else{
                    screeningRepository.getConsentHtmlRawString(
                        UIConstants.screeningUniqueID,
                        SecuredPreference.getUserId()
                    )
                }
                consentDoneLiveDate.postSuccess(CommonUtils.formatConsent(response.consentHtmlRaw))
            } catch (e: Exception) {
                consentDoneLiveDate.postError(e.message)
            }
        }
    }

}