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
import com.mdtlabs.ncd.data.model.LocalSpinnerResponse
import com.mdtlabs.ncd.data.model.RiskClassificationModel
import com.mdtlabs.ncd.data.screening.SiteDetails
import com.mdtlabs.ncd.db.tables.ScreeningEntity
import com.mdtlabs.ncd.db.tables.SiteEntity
import com.mdtlabs.ncd.formgeneration.model.FormResponseRootModel
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.boarding.repo.OnBoardingRepository
import com.mdtlabs.ncd.ui.screening.repo.ScreeningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.lang.reflect.Type
import javax.inject.Inject

@HiltViewModel
class ScreeningFormBuilderViewModel @Inject constructor(
    private val screeningRepository: ScreeningRepository,
    private val onBoardingRepository: OnBoardingRepository
) :
    ViewModel() {

    var formResponseLiveData = MutableLiveData<Resource<FormResponseRootModel>>()
    var screeningLiveDate = MutableLiveData<Resource<Boolean>>()
    var screeningSaveResponse = MutableLiveData<Resource<Long>>()
    var screeningEntity = MutableLiveData<Resource<ScreeningEntity>>()
    var list = ArrayList<RiskClassificationModel>()
    var siteDetail: SiteDetails? = null
    var screeningEntityRowId: Long? = null
    var foregroundOnlyLocationServiceBound = false
    var accountSiteListLiveData = MutableLiveData<Resource<ArrayList<SiteEntity>>>()
    var mentalHealthQuestions = MutableLiveData<Resource<LocalSpinnerResponse>>()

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
                e.printStackTrace()
            }
        }
    }


    fun savePatientScreeningInformation(
        screeningEntityRawString: String,
        generalDetail: String,
        isReferred: Boolean
    ) {

        viewModelScope.launch(Dispatchers.IO)
        {
            screeningSaveResponse.postLoading()
            try {
                val screeningEntity = ScreeningEntity(
                    screeningDetails = screeningEntityRawString,
                    generalDetails = generalDetail,
                    userId = SecuredPreference.getUserId(),
                    isReferred = isReferred
                )
                val rowId = screeningRepository.savePatientScreeningInformation(screeningEntity)
                screeningEntityRowId = rowId
                screeningSaveResponse.postSuccess(rowId)
            } catch (e: Exception) {
                e.printStackTrace()
                screeningSaveResponse.postError()
            }
        }
    }

    fun updatePatientScreeningInformation(id: Long, generalDetail: String) {
        viewModelScope.launch(Dispatchers.IO) {
            screeningLiveDate.postLoading()
            try {
                screeningRepository.updateGeneralDetailsById(id, generalDetail)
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
        }
    }

    fun getSavedSiteDetail(): String? {
        return try {
            Gson().toJson(siteDetail)
        } catch (e: Exception) {
            null
        }
    }

    fun getScreeningEntity(rowId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                screeningEntity.postLoading()
                val entity = screeningRepository.getScreeningRecordById(rowId)
                screeningEntity.postSuccess(entity)
            } catch (e: Exception) {
                e.printStackTrace()
                screeningEntity.postError()
            }
        }
    }

    fun fetchAccountSiteList() {
        viewModelScope.launch(Dispatchers.IO) {
            accountSiteListLiveData.postLoading()
            try {
                val accountSiteList =
                    screeningRepository.getAccountSiteList(SecuredPreference.getUserId())
                val siteList = Resource(ResourceState.SUCCESS, ArrayList(accountSiteList))
                accountSiteListLiveData.postValue(siteList)
            } catch (e: Exception) {
                accountSiteListLiveData.postValue(Resource(ResourceState.ERROR))
            }
        }
    }

    fun fetchMentalHealthQuestions(id: String, type: String) {
        viewModelScope.launch(Dispatchers.IO) {
            mentalHealthQuestions.postLoading()
            try {
                val questions = onBoardingRepository.getMHQuestionsByType(type = type)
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