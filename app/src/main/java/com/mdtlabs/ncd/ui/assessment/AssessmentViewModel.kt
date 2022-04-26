package com.mdtlabs.ncd.ui.assessment

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.common.StringConverter
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.assesssment.AssessmentPatientResponse
import com.mdtlabs.ncd.data.assesssment.SearchRequest
import com.mdtlabs.ncd.data.model.LocalSpinnerResponse
import com.mdtlabs.ncd.data.model.PatientDetailsModel
import com.mdtlabs.ncd.data.model.RiskClassificationModel
import com.mdtlabs.ncd.data.ui.SymptomModel
import com.mdtlabs.ncd.db.tables.MedicalComplianceEntity
import com.mdtlabs.ncd.db.tables.SymptomEntity
import com.mdtlabs.ncd.formgeneration.model.FormResponseRootModel
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.assessment.repo.AssessmentRepository
import com.mdtlabs.ncd.ui.boarding.repo.OnBoardingRepository
import com.mdtlabs.ncd.ui.screening.repo.ScreeningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.lang.reflect.Type
import javax.inject.Inject

@HiltViewModel
class AssessmentViewModel @Inject constructor(
    private val screeningRepository: ScreeningRepository,
    private val onBoardingRepo: OnBoardingRepository,
    private val assessmentRepository: AssessmentRepository
) : ViewModel() {
    var list = ArrayList<RiskClassificationModel>()
    var nationalId = MutableLiveData<String?>()
    var patientIdDetails = MutableLiveData<Resource<PatientDetailsModel>>()
    var bioDataMap: HashMap<String, Any>? = null
    val assessmentResponse = MutableLiveData<Resource<AssessmentPatientResponse>>()
    var mentalHealthQuestions = MutableLiveData<Resource<LocalSpinnerResponse>>()
    var formResponseLiveData = MutableLiveData<Resource<FormResponseRootModel>>()
    var medicationParentComplianceResponse = MutableLiveData<List<MedicalComplianceEntity>>()
    var medicationChildComplianceResponse = MutableLiveData<List<MedicalComplianceEntity>>()
    var symptomListResponse = MutableLiveData<List<SymptomEntity>>()
    var complianceMap: ArrayList<HashMap<String, Any>>? = null
    var selectedSymptoms = MutableLiveData<List<SymptomModel>>()
    var selectedMedication = MutableLiveData<MedicalComplianceEntity?>()
    var isMyPatientMedicalReview = false

    fun fetchWorkFlow(formType: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                formResponseLiveData.postLoading()
                val response =
                    screeningRepository.getFormBasedOnType(formType, SecuredPreference.getUserId())
                val formModel =
                    Gson().fromJson(response.formString, FormResponseRootModel::class.java)
                formResponseLiveData.postSuccess(formModel)
            } catch (e: Exception) {
                formResponseLiveData.postError(e.message)
            }
        }
    }

    fun searchPatient(searchKey: String, is_search_user_org_patient: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                patientIdDetails.postLoading()
                val response =
                    onBoardingRepo.searchPatient(
                        searchRequest = SearchRequest(
                            searchKey,
                            is_search_user_org_patient
                        )
                    )
                if (response.isSuccessful) {
                    response.body()?.let {
                        patientIdDetails.postSuccess(it)
                    }
                } else
                    patientIdDetails.postError(StringConverter.getErrorMessage(response.errorBody()))
            } catch (e: Exception) {
                patientIdDetails.postError()
            }
        }
    }

    fun getRiskEntityList() {
        viewModelScope.launch {
            val resultOne = withContext(Dispatchers.IO) { screeningRepository.riskFactorListing() }
            val baseType: Type = object : TypeToken<ArrayList<RiskClassificationModel>>() {}.type
            if (resultOne.isNotEmpty()) {
                val resultList = Gson().fromJson<ArrayList<RiskClassificationModel>>(
                    resultOne[0].nonLabEntity,
                    baseType
                )
                list.clear()
                list.addAll(resultList)
            }
        }
    }

    fun createPatientAssessment(createRequest: JsonObject) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                assessmentResponse.postLoading()
                val response = assessmentRepository.createPatientAssessment(createRequest)
                if (response.isSuccessful) {
                    assessmentResponse.postSuccess(response.body())
                } else {
                    assessmentResponse.postError()
                }
            } catch (e: Exception) {
                assessmentResponse.postError()
            }
        }
    }

    fun getMedicationParentComplianceList() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                medicationParentComplianceResponse.postValue(onBoardingRepo.getMedicationParentComplianceList())
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun getSymptomList() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                symptomListResponse.postValue(onBoardingRepo.getSymptomList())
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun getMedicationChildComplianceList(parentId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                medicationChildComplianceResponse.postValue(
                    onBoardingRepo.getMedicationChildComplianceList(
                        parentId
                    )
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }


    fun fetchMentalHealthQuestions(id: String, type: String) {
        viewModelScope.launch(Dispatchers.IO) {
            mentalHealthQuestions.postLoading()
            try {
                val questions = onBoardingRepo.getMHQuestionsByType(type = type)
                mentalHealthQuestions.postValue(
                    Resource(
                        ResourceState.SUCCESS,
                        LocalSpinnerResponse(tag = id, response = questions)
                    )
                )
            } catch (e: Exception) {
                mentalHealthQuestions.postValue(Resource(ResourceState.ERROR))
            }
        }
    }
}
