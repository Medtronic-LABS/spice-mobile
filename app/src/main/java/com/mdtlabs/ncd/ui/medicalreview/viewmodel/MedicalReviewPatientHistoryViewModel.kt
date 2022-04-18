package com.mdtlabs.ncd.ui.medicalreview.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.data.model.PatientHistoryRequest
import com.mdtlabs.ncd.data.model.PatientLabTestHistoryResponse
import com.mdtlabs.ncd.data.model.PatientMedicalReviewHistoryResponse
import com.mdtlabs.ncd.data.model.PatientPrescriptionHistoryResponse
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

    var IsCmr = false

    val patientLabTestHistoryResponse =
        MutableLiveData<Resource<PatientLabTestHistoryResponse>>()

    val patientLabTestHistoryResponseByID =
        MutableLiveData<Resource<PatientLabTestHistoryResponse>>()

    var SelectedPatientId: String? = null

    var SelectedPatientMedicalReviewId: String? = null

    var SelectedPatientPrescription: String? = null

    val patientMedicalHistoryListResponse =
        MutableLiveData<Resource<PatientMedicalReviewHistoryResponse>>()

    val patientMedicalHistoryListResponseByID =
        MutableLiveData<Resource<PatientMedicalReviewHistoryResponse>>()

    val patientPrescriptionHistoryResponse =
        MutableLiveData<Resource<PatientPrescriptionHistoryResponse>>()

    val patientPrescriptionHistoryResponseBYID =
        MutableLiveData<Resource<PatientPrescriptionHistoryResponse>>()

    fun getPatientLabTestHistory(request: PatientHistoryRequest) {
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

    fun getPatientLabTestHistoryById(request: PatientHistoryRequest) {
        viewModelScope.launch(Dispatchers.IO) {
            patientLabTestHistoryResponseByID.postLoading()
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

    fun getPatientMedicalHistory(request: PatientHistoryRequest) {
        viewModelScope.launch(Dispatchers.IO) {
            patientMedicalHistoryListResponse.postLoading()
            try {
                val response = medicalReviewRepo.getPatientMedicalReviewHistoryList(request)
                if (response.isSuccessful) {
                    patientMedicalHistoryListResponse.postSuccess(response.body())
                } else {
                    patientMedicalHistoryListResponse.postError()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                patientMedicalHistoryListResponse.postError()
            }
        }
    }

    fun getPatientMedicalHistoryByID(request: PatientHistoryRequest) {
        viewModelScope.launch(Dispatchers.IO) {
            patientMedicalHistoryListResponseByID.postLoading()
            try {
                val response = medicalReviewRepo.getPatientMedicalReviewHistoryList(request)
                if (response.isSuccessful) {
                    patientMedicalHistoryListResponseByID.postSuccess(response.body())
                } else {
                    patientMedicalHistoryListResponseByID.postError()
                }
            } catch (e: Exception) {
                patientMedicalHistoryListResponseByID.postError()
            }
        }
    }

    fun getPatientPrescriptionHistory(request: PatientHistoryRequest) {
        viewModelScope.launch(Dispatchers.IO) {
            patientPrescriptionHistoryResponse.postLoading()
            try {
                val response = medicalReviewRepo.getPatientPrescriptionHistoryList(request)
                if (response.isSuccessful) {
                    patientPrescriptionHistoryResponse.postSuccess(response.body())
                } else {
                    patientPrescriptionHistoryResponse.postError()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                patientPrescriptionHistoryResponse.postError()
            }
        }
    }

    fun getPatientPrescriptionHistoryById(request: PatientHistoryRequest) {
        viewModelScope.launch(Dispatchers.IO) {
            patientPrescriptionHistoryResponseBYID.postLoading()
            try {
                val response = medicalReviewRepo.getPatientPrescriptionHistoryList(request)
                if (response.isSuccessful) {
                    patientPrescriptionHistoryResponseBYID.postSuccess(response.body())
                } else {
                    patientPrescriptionHistoryResponseBYID.postError()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                patientPrescriptionHistoryResponseBYID.postError()
            }
        }
    }

}