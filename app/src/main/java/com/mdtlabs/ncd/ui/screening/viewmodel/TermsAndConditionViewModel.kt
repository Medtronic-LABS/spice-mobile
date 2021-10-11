package com.mdtlabs.ncd.ui.screening.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.ui.screening.repo.ScreeningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TermsAndConditionViewModel @Inject constructor(private val screeningRepository: ScreeningRepository) :
    ViewModel() {

    var consentDoneLiveDate = MutableLiveData<Resource<String>>()

    fun fetchConsentRawHTML() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                consentDoneLiveDate.postLoading()
                val response = screeningRepository.getConsentHtmlRawString()
                consentDoneLiveDate.postSuccess(response.consentHtmlRaw)
            } catch (e: Exception) {
                consentDoneLiveDate.postError(e.message)
            }
        }
    }

}