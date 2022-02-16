package com.mdtlabs.ncd.ui.assessment

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.common.StringConverter
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.assesssment.SearchRequest
import com.mdtlabs.ncd.data.model.ScreeningDetailsModel
import com.mdtlabs.ncd.data.model.ScreeningRequestModel
import com.mdtlabs.ncd.data.ui.BPModel
import com.mdtlabs.ncd.formgeneration.model.FormResponseRootModel
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.ui.boarding.repo.OnBoardingRepository
import com.mdtlabs.ncd.ui.screening.repo.ScreeningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AssessmentViewModel @Inject constructor(
    private val screeningRepository: ScreeningRepository,
    private val onBoardingRepo: OnBoardingRepository
) :
    ViewModel() {
    var list: ArrayList<BPModel>? = null
    var nationalId = MutableLiveData<String?>()
    var nationalIdDetails = MutableLiveData<Resource<ScreeningDetailsModel>>()
    var patientIdDetails = MutableLiveData<Resource<ScreeningDetailsModel>>()

    fun getDetailsBasedOnNationalId(nationalId: String) {
        val request = ScreeningRequestModel(national_id = nationalId)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                nationalIdDetails.postLoading()
                val response = onBoardingRepo.getNationalIdDetails(request)
                if (response.isSuccessful) {
                    response.body()?.let {
                        nationalIdDetails.postSuccess(it)
                    }
                } else
                    nationalIdDetails.postError(StringConverter.getErrorMessage(response.errorBody()))
            } catch (e: Exception) {
                e.printStackTrace()
                nationalIdDetails.postError()
            }
        }
    }

    var formResponseLiveData = MutableLiveData<Resource<FormResponseRootModel>>()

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

    fun searchPatient(searchKey: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                patientIdDetails.postLoading()
                val response = onBoardingRepo.searchPatient(searchRequest = SearchRequest(searchKey))
                if (response.isSuccessful) {
                    response.body()?.let {
                        patientIdDetails.postSuccess(it)
                    }
                } else
                    patientIdDetails.postError(StringConverter.getErrorMessage(response.errorBody()))
            } catch (e: Exception) {
                e.printStackTrace()
                patientIdDetails.postError()
            }
        }
    }
}
