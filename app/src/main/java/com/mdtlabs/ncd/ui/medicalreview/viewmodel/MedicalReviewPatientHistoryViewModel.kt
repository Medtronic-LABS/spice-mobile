package com.mdtlabs.ncd.ui.medicalreview.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.data.model.PatientLabTestHistoryRequest
import com.mdtlabs.ncd.data.model.PatientLabTestHistoryResponse
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.ui.medicalreview.repo.MedicalReviewRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MedicalReviewPatientHistoryViewModel @Inject constructor(
    private val medicalReviewRepo: MedicalReviewRepository
) : ViewModel() {

    val patientLabTestHistoryResponse =
        MutableLiveData<Resource<PatientLabTestHistoryResponse>>()

    val patientLabTestHistoryResponseByID =
        MutableLiveData<Resource<PatientLabTestHistoryResponse>>()

    var SelectedPatientId: String? = null


    fun getPatientLabTestHistory(request: PatientLabTestHistoryRequest) {
        viewModelScope.launch(Dispatchers.IO) {
            patientLabTestHistoryResponse.postLoading()
            try {
                val response = medicalReviewRepo.getPatientLabTestHistory(request)
                if (response.isSuccessful) {
                    patientLabTestHistoryResponse.postSuccess(response.body())
                } else {
                    patientLabTestHistoryResponse.postError()
                }
            } catch (e: Exception) {
                patientLabTestHistoryResponse.postError()
            }
        }
    }

    fun getPatientLabTestHistoryById(request: PatientLabTestHistoryRequest) {
        viewModelScope.launch(Dispatchers.IO) {
            patientLabTestHistoryResponse.postLoading()
            try {
                val response = medicalReviewRepo.getPatientLabTestHistory(request)
                if (response.isSuccessful) {
                    patientLabTestHistoryResponseByID.postSuccess(response.body())
                } else {
                    patientLabTestHistoryResponseByID.postError()
                }
            } catch (e: Exception) {
                patientLabTestHistoryResponseByID.postError()
            }
        }
    }


}