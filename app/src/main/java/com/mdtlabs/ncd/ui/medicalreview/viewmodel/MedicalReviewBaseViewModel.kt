package com.mdtlabs.ncd.ui.medicalreview.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.data.model.CreateContinuousMedicalRequest
import com.mdtlabs.ncd.data.model.initialEncounterRequest
import com.mdtlabs.ncd.data.model.initialEncounterResponse
import com.mdtlabs.ncd.db.tables.*
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.ui.medicalreview.repo.MedicalReviewReppository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MedicalReviewBaseViewModel @Inject constructor(private val medicalReviewRepo: MedicalReviewReppository) :
    ViewModel() {

    val comorbidityListResponse = MutableLiveData<List<ComorbidityEntity>>()
    val complicationListResponse = MutableLiveData<List<ComplicationEntity>>()
    val lifeStyleListResponse = MutableLiveData<List<LifestyleEntity>>()
    val currentMedicationResponse = MutableLiveData<List<CurrentMedicationEntity>>()
    val physicalExaminationResponse = MutableLiveData<List<PhysicalExaminationEntity>>()
    val chiefCompliants = MutableLiveData<List<ComplaintsEntity>>()
    val validateValues = MutableLiveData<Int>()
    val createFirstMedicalReviewResponse = MutableLiveData<Resource<initialEncounterResponse>>()
    val continuousMedicalReviewResponse = MutableLiveData<Resource<initialEncounterResponse>>()

    val initialEncounterRequest = initialEncounterRequest()
    val continuousMedicalRequest = CreateContinuousMedicalRequest()
    val diagnosisListResponse = MutableLiveData<List<DiagnosisEntity>>()

    fun getComorbidityList() {
        viewModelScope.launch(Dispatchers.IO) {
            comorbidityListResponse.postValue(medicalReviewRepo.getComorbidity())
        }
    }

    fun getComplicationList() {
        viewModelScope.launch(Dispatchers.IO) {
            complicationListResponse.postValue(medicalReviewRepo.getComplication())
        }
    }

    fun getLifeStyleList() {
        viewModelScope.launch(Dispatchers.IO) {
            lifeStyleListResponse.postValue(medicalReviewRepo.getLifeStyle())
        }
    }

    fun getConfirmDiagnosisList() {
        viewModelScope.launch(Dispatchers.IO) {
            diagnosisListResponse.postValue(medicalReviewRepo.getDiagnosis())
        }
    }

    fun getCurrentMedicationList() {
        viewModelScope.launch(Dispatchers.IO) {
            currentMedicationResponse.postValue(medicalReviewRepo.getCurrentMedicationList())
        }
    }

    fun getCurrentMedicationList(type: String) {
        viewModelScope.launch(Dispatchers.IO) {
            currentMedicationResponse.postValue(medicalReviewRepo.getCurrentMedicationList(type))
        }
    }

    fun getPhysicalExaminationEntity() {
        viewModelScope.launch(Dispatchers.IO) {
            physicalExaminationResponse.postValue(medicalReviewRepo.getPhysicalExaminationList())
        }
    }

    fun createFirstMedicalReview(request: initialEncounterRequest) {
        viewModelScope.launch(Dispatchers.IO) {
            createFirstMedicalReviewResponse.postLoading()
            try {
                val response = medicalReviewRepo.createFirstMedicalReview(request)
                if (response.isSuccessful) {
                    createFirstMedicalReviewResponse.postSuccess(response.body())
                } else {
                    createFirstMedicalReviewResponse.postError()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                createFirstMedicalReviewResponse.postError()
            }
        }
    }

    fun getComplaints() {
        viewModelScope.launch(Dispatchers.IO) {
            chiefCompliants.postValue(medicalReviewRepo.getChiefComplaints())
        }
    }

    fun createContinuousMedicalReview(request: CreateContinuousMedicalRequest) {
        continuousMedicalReviewResponse.postLoading()
        viewModelScope.launch(Dispatchers.IO) {
            val response = medicalReviewRepo.createContinuousMedicalReview(request)
            if (response.isSuccessful) {
                continuousMedicalReviewResponse.postSuccess(response.body())
            } else {
                continuousMedicalReviewResponse.postError()
            }
        }
    }

}