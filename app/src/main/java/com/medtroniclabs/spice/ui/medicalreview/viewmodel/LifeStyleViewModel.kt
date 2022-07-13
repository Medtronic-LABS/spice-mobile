package com.medtroniclabs.spice.ui.medicalreview.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medtroniclabs.spice.appextensions.postError
import com.medtroniclabs.spice.appextensions.postLoading
import com.medtroniclabs.spice.appextensions.postSuccess
import com.medtroniclabs.spice.data.model.LifeStyleManagement
import com.medtroniclabs.spice.data.model.PatientLifeStyle
import com.medtroniclabs.spice.data.model.PatientLifeStyleRequest
import com.medtroniclabs.spice.db.tables.NutritionLifeStyle
import com.medtroniclabs.spice.network.resource.Resource
import com.medtroniclabs.spice.ui.medicalreview.repo.MedicalReviewRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LifeStyleViewModel @Inject constructor(private val medicalReviewRepo: MedicalReviewRepository) :
    ViewModel() {

    var patientTrackId: String = ""
    var patientVisitId: String = ""
    val patientLifeStyleResponse = MutableLiveData<Resource<ArrayList<PatientLifeStyle>>>()
    val createLifestyleResponse = MutableLiveData<Resource<HashMap<String, Any>>>()
    val lifestyleList = MutableLiveData<List<NutritionLifeStyle>>()
    val lifeStyleReferredList = MutableLiveData<ArrayList<LifeStyleManagement>?>()
    val newReferralData = MutableLiveData<LifeStyleManagement?>()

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
    fun createPatientLifestyle(requestPatient: LifeStyleManagement) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                createLifestyleResponse.postLoading()
                val response = medicalReviewRepo.createPatientLifestyle(requestPatient)
                if (response.isSuccessful) {
                    createLifestyleResponse.postSuccess(data = response.body())
                } else
                    createLifestyleResponse.postError()
            } catch (e: Exception) {
                createLifestyleResponse.postError()
            }
        }
    }

    fun getLifeStyleList()
    {
        viewModelScope.launch(Dispatchers.IO) {
            lifestyleList.postValue(medicalReviewRepo.getLifestyleList())
        }
    }
}