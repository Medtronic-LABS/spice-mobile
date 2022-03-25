package com.mdtlabs.ncd.ui.medicalreview.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.*
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.medicalreview.repo.MedicalReviewRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.lang.reflect.Type
import javax.inject.Inject

@HiltViewModel
class PatientDetailViewModel @Inject constructor(private val medicalReviewRepo : MedicalReviewRepository) : ViewModel() {

    val patientDetailsResponse = MutableLiveData<Resource<PatientDetailsModel>>()
    val patientBPLogListResponse = MutableLiveData<Resource<BPLogListResponse>>()
    val patientBloodGlucoseListResponse = MutableLiveData<Resource<BloodGlucoseListResponse>>()
    var patientId : String? = null
    var patientVisitId: String? = null
    val searchResponse = MutableLiveData<Resource<ArrayList<LabTestSearchResponse>?>>()
    var selectedLabTest: LabTestSearchResponse? = null
    val medicationSearchResponse = MutableLiveData<Resource<MedicationSearchRespModel>>()
    var selectedMedication: MedicationSearchRespModel.MedicationData? = null

    var patientTrackId : String = ""
    var mentalHealthQuestions = MutableLiveData<Resource<LocalSpinnerResponse>>()
    var mentalHealthCreateResponse = MutableLiveData<Resource<HashMap<String, Any>>>()
    var pregnancyCreateResponse = MutableLiveData<Resource<HashMap<String, Any>>>()
    val confirmDiagnosisRequestData = ConfirmDiagnosesRequest()
    val confirmDiagnosisRequest = MutableLiveData<Resource<HashMap<String, Any>>>()
    fun getPatientDetails()
    {
        patientId?.let {
            val request = PatientDetailsModel(it)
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
    }

    fun getPatientBPLogList(request: AssessmentListRequest) {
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

    fun getPatientBloodGlucoseList(request: AssessmentListRequest) {
        viewModelScope.launch(Dispatchers.IO) {
            patientBloodGlucoseListResponse.postLoading()
            try {
                val response = medicalReviewRepo.getPatientBloodGlucoseList(request)
                if (response.isSuccessful) {
                    response.body().let {
                        patientBloodGlucoseListResponse.postSuccess(data = it)
                    }
                } else
                    patientBloodGlucoseListResponse.postError()
            } catch (e: Exception) {
                e.printStackTrace()
                patientBloodGlucoseListResponse.postError()
            }
        }
    }

    fun fetchMentalHealthQuestions(id: String, type: String)
    {
        viewModelScope.launch (Dispatchers.IO) {
            mentalHealthQuestions.postLoading()
            try {
                val questions = medicalReviewRepo.getMHQuestionsByType(type = type)
                mentalHealthQuestions.postSuccess(LocalSpinnerResponse(tag = id, response = questions))
            }
            catch (e: Exception)
            {
                mentalHealthQuestions.postError()
            }
        }
    }

    fun createMentalHealth(request: HashMap<String, Any>)
    {
        viewModelScope.launch (Dispatchers.IO) {
            mentalHealthCreateResponse.postLoading()
            try {
                val response = medicalReviewRepo.createMentalHealth(request)
                if(response.isSuccessful)
                    mentalHealthCreateResponse.postSuccess(response.body())
                else
                    mentalHealthCreateResponse.postError()
            }
            catch (e: Exception)
            {
                mentalHealthCreateResponse.postValue(Resource(ResourceState.ERROR))
            }
        }
    }

    fun searchLabTest(searchValue: String) {
        try {
            val request = SearchModel(
                searchValue = searchValue, country = SecuredPreference.getString(
                    SecuredPreference.EnvironmentKey.COUNTRY_ID.name
                )
            )

            viewModelScope.launch(Dispatchers.IO) {
                searchResponse.postLoading()
                val response = medicalReviewRepo.searchLabTest(request)
                if (response.isSuccessful) {
                    searchResponse.postSuccess(data = response.body())
                } else
                    searchResponse.postError()
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun searchMedication(requestModel: MedicationSearchReqModel) {
        try {
            viewModelScope.launch(Dispatchers.IO) {
                medicationSearchResponse.postLoading()
                val response = medicalReviewRepo.searchMedication(requestModel)
                if (response.isSuccessful) {
                    medicationSearchResponse.postSuccess(data = response.body())
                } else
                    medicationSearchResponse.postError()
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }


    fun createPregnancy(request: HashMap<String, Any>) {
        viewModelScope.launch (Dispatchers.IO) {
            pregnancyCreateResponse.postLoading()
            try {
                val gson = Gson()
                val json = gson.toJson(request)
                val type: Type = object : TypeToken<PregnancyCreateRequest>() {}.type
                val pregnancyCreateRequest = gson.fromJson<PregnancyCreateRequest>(json, type)
                val response = medicalReviewRepo.createPregnancy(pregnancyCreateRequest)
                if(response.isSuccessful)
                    pregnancyCreateResponse.postSuccess(response.body())
                else
                    pregnancyCreateResponse.postError()
            }
            catch (e: Exception) {
                e.printStackTrace()
                pregnancyCreateResponse.postValue(Resource(ResourceState.ERROR))
            }
        }
    }

    fun confirmDiagnosis(request: ConfirmDiagnosesRequest) {
        confirmDiagnosisRequest.postLoading()
        viewModelScope.launch(Dispatchers.IO) {
            val response = medicalReviewRepo.confirmDiagnosis(request)
            if (response.isSuccessful) {
                confirmDiagnosisRequest.postSuccess(response.body())
            } else {
                confirmDiagnosisRequest.postError()
            }
        }
    }

}