package com.mdtlabs.ncd.ui.medicalreview.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.data.model.BPLogListRequest
import com.mdtlabs.ncd.data.model.BPLogListResponse
import com.mdtlabs.ncd.data.model.PatientDetailsModel
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.ui.medicalreview.repo.MedicalReviewRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PatientDetailViewModel @Inject constructor(private val medicalReviewRepo : MedicalReviewRepository) : ViewModel() {

    val patientDetailsResponse = MutableLiveData<Resource<PatientDetailsModel>>()
    val patientBPLogListResponse = MutableLiveData<Resource<BPLogListResponse>>()

    fun getPatientDetails(request: PatientDetailsModel)
    {
        viewModelScope.launch(Dispatchers.IO) {
            patientDetailsResponse.postLoading()
            try {
                val response = medicalReviewRepo.getPatientDetails(request)
                if (response.isSuccessful) {
                    response.body().let {
                        patientDetailsResponse.postSuccess(data = it)
                    }
                } else
                    patientDetailsResponse.postError()
            } catch (e: Exception) {
                e.printStackTrace()
                patientDetailsResponse.postError()
            }
        }
    }

    fun getPatientBPLogList(request: BPLogListRequest) {
        viewModelScope.launch(Dispatchers.IO) {
            patientBPLogListResponse.postLoading()
            try {
                val response = medicalReviewRepo.getPatientBPLogList(request)
                if (response.isSuccessful) {
                    response.body().let {
                        patientBPLogListResponse.postSuccess(data = it)
                    }
                } else
                    patientBPLogListResponse.postError()
            } catch (e: Exception) {
                e.printStackTrace()
                patientBPLogListResponse.postError()
            }
        }
    }
}