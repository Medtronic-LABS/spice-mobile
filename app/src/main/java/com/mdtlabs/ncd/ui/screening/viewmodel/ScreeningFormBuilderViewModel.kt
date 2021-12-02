package com.mdtlabs.ncd.ui.screening.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.RiskClassificationModel
import com.mdtlabs.ncd.db.tables.ScreeningEntity
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.formgeneration.model.FormResponseRootModel
import com.mdtlabs.ncd.location.ForegroundOnlyLocationService
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.screening.model.SiteDetails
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
    var screeningLiveDate = MutableLiveData<Resource<Boolean>>()
    var list = ArrayList<RiskClassificationModel>()
    var siteDetail: SiteDetails? = null

    var foregroundOnlyLocationServiceBound = false

    fun fetchWorkFlow(formType: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                formResponseLiveData.postLoading()
                val response = screeningRepository.getFormBasedOnType(formType, SecuredPreference.getUserId())
                val formModel =
                    Gson().fromJson(response.formString, FormResponseRootModel::class.java)
                formResponseLiveData.postSuccess(formModel)
            } catch (e: Exception) {
                formResponseLiveData.postError(e.message)
            }
        }
    }

    fun savePatientScreeningInformation(screeningEntityRawString: String, generalDetail: String) {
        viewModelScope.launch(Dispatchers.IO) {
            screeningLiveDate.postLoading()
            try {
                val screeningEntity = ScreeningEntity(
                    screeningDetails = screeningEntityRawString,
                    generalDetails = generalDetail,
                    userId = SecuredPreference.getUserId()
                )
                screeningRepository.savePatientScreeningInformation(screeningEntity)
                screeningLiveDate.postValue(Resource(ResourceState.SUCCESS, true))
            } catch (e: Exception) {
                e.printStackTrace()
                screeningLiveDate.postValue(Resource(ResourceState.SUCCESS, false))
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

    fun getSavedSiteDetail(): String? {
        return try {
            Gson().toJson(siteDetail)
        } catch (e: Exception) {
            null
        }
    }


}