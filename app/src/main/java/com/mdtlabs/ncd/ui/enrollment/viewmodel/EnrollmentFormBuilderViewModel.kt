package com.mdtlabs.ncd.ui.enrollment.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.common.StringConverter
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.ScreeningDetailsModel
import com.mdtlabs.ncd.data.model.ScreeningRequestModel
import com.mdtlabs.ncd.formgeneration.model.FormResponseRootModel
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.ui.boarding.repo.OnBoardingRepository
import com.mdtlabs.ncd.ui.screening.repo.ScreeningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EnrollmentFormBuilderViewModel @Inject constructor(
    private val screeningRepository: ScreeningRepository,
    private val onBoardingRepo: OnBoardingRepository
) :
    ViewModel() {

    var formResponseLiveData = MutableLiveData<Resource<FormResponseRootModel>>()
    var screeningDetailsLiveData = MutableLiveData<Resource<ScreeningDetailsModel>>()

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

    fun getScreeningDetails(request: ScreeningRequestModel) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                screeningDetailsLiveData.postLoading()
                val response = onBoardingRepo.getScreeningDetails(request)
                if (response.isSuccessful) {
                    response.body()?.let {
                        screeningDetailsLiveData.postSuccess(it)
                    }
                } else
                    screeningDetailsLiveData.postError(StringConverter.getErrorMessage(response.errorBody()))
            } catch (e: Exception) {
                e.printStackTrace()
                screeningDetailsLiveData.postError()
            }
        }
    }
}