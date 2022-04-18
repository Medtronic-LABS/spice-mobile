package com.mdtlabs.ncd.ui.medicalreview.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.data.model.PatientLifeStyle
import com.mdtlabs.ncd.data.model.PatientLifeStyleRequest
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.ui.medicalreview.repo.MedicalReviewRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LifeStyleViewModel @Inject constructor(private val medicalReviewRepo: MedicalReviewRepository) :
    ViewModel() {

    val patientLifeStyleResponse = MutableLiveData<Resource<ArrayList<PatientLifeStyle>>>()

    fun getPatientLifeStyleDetails(requestPatient: PatientLifeStyleRequest) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                patientLifeStyleResponse.postLoading()
                val response = medicalReviewRepo.getPatientLifeStyleDetails(requestPatient)
                if (response.isSuccessful) {
                    patientLifeStyleResponse.postSuccess(data = response.body())
                } else
                    patientLifeStyleResponse.postError()
            } catch (e: Exception) {
                patientLifeStyleResponse.postError()
            }
        }
    }
}