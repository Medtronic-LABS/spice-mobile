package com.mdtlabs.ncd.ui.screening.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.db.tables.ConsentEntity
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.ui.screening.repo.ScreeningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TermsAndConditionViewModel @Inject constructor(private val screeningRepository: ScreeningRepository) :
    ViewModel() {

    var enrollmentConsent = false
    var isFromSummaryPage = false
    var isFromDirectEnrollment = false
    var consentDoneLiveDate = MutableLiveData<Resource<String>>()
    var patientInitial = MutableLiveData<String?>()

    fun fetchConsentRawHTML() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                consentDoneLiveDate.postLoading()
                val response:ConsentEntity = if (enrollmentConsent){
                    screeningRepository.getConsentHtmlRawString(DefinedParams.Enrolment,SecuredPreference.getUserId())
                }else{
                    screeningRepository.getConsentHtmlRawString(
                        DefinedParams.Screening,
                        SecuredPreference.getUserId()
                    )
                }
                consentDoneLiveDate.postSuccess(response.consentHtmlRaw)
            } catch (e: Exception) {
                consentDoneLiveDate.postError(e.message)
            }
        }
    }

}