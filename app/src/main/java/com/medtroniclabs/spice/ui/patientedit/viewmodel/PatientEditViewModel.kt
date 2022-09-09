package com.medtroniclabs.spice.ui.patientedit.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.medtroniclabs.spice.appextensions.postError
import com.medtroniclabs.spice.appextensions.postLoading
import com.medtroniclabs.spice.appextensions.postSuccess
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.ui.PatientBasicRequest
import com.medtroniclabs.spice.formgeneration.model.FormResponseRootModel
import com.medtroniclabs.spice.network.resource.Resource
import com.medtroniclabs.spice.ui.boarding.repo.OnBoardingRepository
import com.medtroniclabs.spice.ui.screening.repo.ScreeningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PatientEditViewModel @Inject constructor(
    private val screeningRepository: ScreeningRepository) : ViewModel() {

    var formResponseLiveData = MutableLiveData<Resource<FormResponseRootModel>>()
    var patientDetailMap = MutableLiveData<Resource<HashMap<String,Any>>>()
    var patientID:String ?= null
    var currentFragment = 1

    fun fetchWorkFlow(formType: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                formResponseLiveData.postLoading()
                val response =
                    screeningRepository.getFormBasedOnType(formType, SecuredPreference.getUserId())
                val formModel = Gson().fromJson(response.formString, FormResponseRootModel::class.java)
                formResponseLiveData.postSuccess(formModel)
            } catch (e: Exception) {
                formResponseLiveData.postError(e.message)
            }
        }
    }

    fun getPatientBasicDetail(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                patientDetailMap.postLoading()
                val response = screeningRepository.getPatientBasicDetail(PatientBasicRequest(id))
                patientDetailMap.postSuccess(response.body())
            }catch (e: Exception){
                patientDetailMap.postError()
            }
        }
    }
}