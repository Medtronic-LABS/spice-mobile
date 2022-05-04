package com.medtroniclabs.spice.ui.medicalreview.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken
import com.medtroniclabs.spice.appextensions.postError
import com.medtroniclabs.spice.appextensions.postLoading
import com.medtroniclabs.spice.appextensions.postSuccess
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.assesssment.BPLogModel
import com.medtroniclabs.spice.data.model.RiskClassificationModel
import com.medtroniclabs.spice.formgeneration.model.FormResponseRootModel
import com.medtroniclabs.spice.network.resource.Resource
import com.medtroniclabs.spice.ui.medicalreview.repo.MedicalReviewRepository
import com.medtroniclabs.spice.ui.screening.repo.ScreeningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.lang.reflect.Type
import javax.inject.Inject

@HiltViewModel
class AssessmentReadingViewModel @Inject constructor(
    private val screeningRepository: ScreeningRepository,
    private val medicalReviewRepo : MedicalReviewRepository
) : ViewModel() {

    var formResponseLiveData = MutableLiveData<Resource<FormResponseRootModel>>()
    var list = ArrayList<RiskClassificationModel>()
    val BPLogResponseLiveData = MutableLiveData<Resource<BPLogModel>>()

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

    fun createNewBPLogForPatient(createBPLog: JsonObject) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                BPLogResponseLiveData.postLoading()
                val response = medicalReviewRepo.createPatientBPLog(createBPLog)
                if (response.isSuccessful) {
                    BPLogResponseLiveData.postSuccess(response.body())
                } else {
                    BPLogResponseLiveData.postError()
                }
            } catch (e: Exception) {
                BPLogResponseLiveData.postError()
            }
        }
    }

    fun createNewBloodGlucoseForPatient(createBPLog: JsonObject) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                BPLogResponseLiveData.postLoading()
                val response = medicalReviewRepo.createBloodGlucoseBPLog(createBPLog)
                if (response.isSuccessful) {
                    BPLogResponseLiveData.postSuccess(response.body())
                } else {
                    BPLogResponseLiveData.postError()
                }
            } catch (e: Exception) {
                BPLogResponseLiveData.postError()
            }
        }
    }
}