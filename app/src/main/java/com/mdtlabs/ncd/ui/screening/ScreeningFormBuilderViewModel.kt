package com.mdtlabs.ncd.ui.screening

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.common.AppConstants.TEMP_ERROR_MESSAGE
import com.mdtlabs.ncd.data.model.RiskClassificationModel
import com.mdtlabs.ncd.db.tables.ScreeningEntity
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.formgeneration.model.FormResponseRootModel
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.ui.screening.repo.ScreeningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.lang.reflect.Type
import javax.inject.Inject

@HiltViewModel
class ScreeningFormBuilderViewModel @Inject constructor(private val screeningRepository: ScreeningRepository) :
    ViewModel() {

    var formResponseLiveData = MutableLiveData<Resource<FormResponseRootModel>>()
    var screeningLiveDate = MutableLiveData<Boolean>()
    var list = ArrayList<RiskClassificationModel>()
    fun fetchWorkFlow(workFlow: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                formResponseLiveData.postLoading()
                val response = screeningRepository.getDynamicFormsRemote(workFlow)
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        formResponseLiveData.postSuccess(body)
                    } else {
                        formResponseLiveData.postError(TEMP_ERROR_MESSAGE)
                    }
                } else {
                    formResponseLiveData.postError(TEMP_ERROR_MESSAGE)
                }
            } catch (e: Exception) {
                formResponseLiveData.postError(e.message)
            }
        }
    }

    fun savePatientScreeningInformation(screeningEntity: ScreeningEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                screeningRepository.savePatientScreeningInformation(screeningEntity)
                screeningLiveDate.postValue(true)
            } catch (e: Exception) {
                e.printStackTrace()
                screeningLiveDate.postValue(false)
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
            fetchWorkFlow(DefinedParams.Screening)
        }
    }


}