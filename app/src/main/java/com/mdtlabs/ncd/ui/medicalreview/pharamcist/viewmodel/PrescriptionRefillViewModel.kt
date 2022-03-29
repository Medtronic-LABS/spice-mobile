package com.mdtlabs.ncd.ui.medicalreview.pharamcist.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.data.model.FillPrescriptionListResponse
import com.mdtlabs.ncd.data.model.FillPrescriptionRequest
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.ui.medicalreview.repo.MedicalReviewRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PrescriptionRefillViewModel @Inject constructor(
    private val medicalReviewRepo: MedicalReviewRepository
) : ViewModel() {

    val patientRefillMedicationList =
        MutableLiveData<Resource<ArrayList<FillPrescriptionListResponse>>>()

    fun getPatientRefillMedicationList(request: FillPrescriptionRequest) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                patientRefillMedicationList.postLoading()
                val response = medicalReviewRepo.getPatientFillPrescriptionList(request)
                if (response.isSuccessful) {
                    patientRefillMedicationList.postSuccess(response.body())
                } else {
                    patientRefillMedicationList.postError()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                patientRefillMedicationList.postError()
            }
        }
    }

}