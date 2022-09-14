package com.medtroniclabs.spice.ui.boarding.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.medtroniclabs.spice.appextensions.postError
import com.medtroniclabs.spice.appextensions.postLoading
import com.medtroniclabs.spice.appextensions.postSuccess
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.MedicalReviewStaticResponse
import com.medtroniclabs.spice.data.model.RiskClassificationModel
import com.medtroniclabs.spice.db.tables.*
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.network.NetworkConstants
import com.medtroniclabs.spice.network.resource.Resource
import com.medtroniclabs.spice.network.utils.ConnectivityManager
import com.medtroniclabs.spice.ui.boarding.repo.OnBoardingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.lang.reflect.Type
import javax.inject.Inject


@HiltViewModel
class ResourceLoadingViewModel @Inject constructor(
    private val onBoardingRepo: OnBoardingRepository,
    private val connectivityManager: ConnectivityManager
) :
    ViewModel() {

    private val translationComplete = MutableLiveData<Boolean>()

    val metaDataComplete = MutableLiveData<Resource<Boolean>>()
    val medicalReviewStaticDataResponse = MutableLiveData<Resource<MedicalReviewStaticResponse>>()
    val siteListLiveData = MutableLiveData<Resource<List<SiteEntity>>>()
    val siteStoredLiveData = MutableLiveData<Boolean>()

    init {
        getMetaDataInformation()
    }

    fun getMetaDataInformation() {
        viewModelScope.launch(Dispatchers.IO) {
            when {
                connectivityManager.isNetworkAvailable() -> {
                    metaDataComplete.postLoading()
                    try {
                        val response = onBoardingRepo.getMetaDataResponse()
                        if (response.isSuccessful) {
                            val responseBody = response.body()
                            onBoardingRepo.deleteConsentEntity()
                            onBoardingRepo.deleteFormEntity()
                            responseBody?.dosage_frequency?.let { frequency ->
                                onBoardingRepo.deleteFrequency()
                                onBoardingRepo.saveFrequency(frequency)
                            }
                            responseBody?.screening?.let { screening ->
                                screening.consent_form.let { consentHTMLRawString ->
                                    val consentEntity = ConsentEntity(
                                        formType = DefinedParams.Screening,
                                        consentHtmlRaw = consentHTMLRawString,
                                        userId = SecuredPreference.getUserId()
                                    )
                                    onBoardingRepo.saveConsentEntity(consentEntity)
                                }
                                screening.input_form.let { screeningForm ->
                                    onBoardingRepo.saveFormEntity(
                                        FormEntity(
                                            formType = DefinedParams.Screening,
                                            formString = screeningForm,
                                            userId = SecuredPreference.getUserId()
                                        )
                                    )
                                }
                            }
                            responseBody?.enrollment?.let { enrollment ->
                                onBoardingRepo.saveConsentEntity(
                                    ConsentEntity(
                                        formType = DefinedParams.Enrolment,
                                        consentHtmlRaw = enrollment.consent_form,
                                        userId = SecuredPreference.getUserId()
                                    )
                                )
                                onBoardingRepo.saveFormEntity(
                                    FormEntity(
                                        formType = DefinedParams.Enrolment,
                                        formString = enrollment.input_form,
                                        userId = SecuredPreference.getUserId()
                                    )
                                )
                            }
                            responseBody?.assessment?.let { assessment ->
                                onBoardingRepo.saveConsentEntity(
                                    ConsentEntity(
                                        formType = DefinedParams.Assessment,
                                        consentHtmlRaw = assessment.consent_form,
                                        userId = SecuredPreference.getUserId()
                                    )
                                )
                                onBoardingRepo.saveFormEntity(
                                    FormEntity(
                                        formType = DefinedParams.Assessment,
                                        formString = assessment.input_form,
                                        userId = SecuredPreference.getUserId()
                                    )
                                )
                            }
                            onBoardingRepo.deleteRiskFactor()
                            responseBody?.cvd_risk_algorithm?.let { cvdRiskAlgorithm ->
                                cvdRiskAlgorithm.non_lab?.let {
                                    val baseType: Type =
                                        object :
                                            TypeToken<ArrayList<RiskClassificationModel>>() {}.type
                                    val resultString = Gson().toJson(
                                        it,
                                        baseType
                                    )
                                    onBoardingRepo.insertRiskFactor(
                                        RiskFactorEntity(
                                            nonLabEntity = resultString,
                                            id = 1
                                        )
                                    )
                                }
                            }
                            onBoardingRepo.deleteSiteCache()
                            val accountSiteList = ArrayList<SiteEntity>()
                            responseBody?.operating_sites?.forEach { accountSiteResponse ->
                                accountSiteResponse.name?.let {
                                    accountSiteList.add(
                                        SiteEntity(
                                            id = accountSiteResponse._id,
                                            name = it,
                                            userSite = false,
                                            userId = SecuredPreference.getUserId(),
                                            tenantId = accountSiteResponse.tenant_id
                                        )
                                    )
                                }
                            }
                            onBoardingRepo.saveSiteEntities(accountSiteList)
                            val list = ArrayList<SiteEntity>()
                            responseBody?.sites?.forEach { siteResponse ->
                                siteResponse.name?.let {
                                    list.add(
                                        SiteEntity(
                                            id = siteResponse._id,
                                            name = it,
                                            userSite = true,
                                            role = siteResponse.role_name,
                                            roleName = siteResponse.role_display_name,
                                            userId = SecuredPreference.getUserId(),
                                            tenantId = siteResponse.tenant_id,
                                            isDefault = siteResponse._id == responseBody.default_site._id
                                        )
                                    )
                                }
                            }
                            onBoardingRepo.saveSiteEntities(list)
                            onBoardingRepo.deleteAllMenu()
                            val menuList: ArrayList<MenuEntity> = ArrayList()
                            responseBody?.menus?.forEach { menuObject ->
                                menuObject.menus.keys.forEach { key ->
                                    val menuTitle = menuObject.menus[key]
                                    menuTitle?.let {
                                        menuList.add(
                                            MenuEntity(
                                                id = 0,
                                                name = menuTitle,
                                                role = menuObject.role_name,
                                                userId = SecuredPreference.getUserId(),
                                                menuId = key
                                            )
                                        )
                                    }
                                }
                            }
                            onBoardingRepo.saveMenuList(menuList)
                            responseBody?.countries?.let {
                                onBoardingRepo.deleteCountryList()
                                onBoardingRepo.saveCountryList(it)
                            }
                            responseBody?.counties?.let {
                                onBoardingRepo.deleteCountyList()
                                onBoardingRepo.saveCountyList(it)
                            }
                            responseBody?.sub_counties?.let {
                                onBoardingRepo.deleteSubCountyList()
                                onBoardingRepo.saveSubCountyList(it)
                            }
                            responseBody?.symptoms?.let {
                                onBoardingRepo.deleteSymptoms()
                                onBoardingRepo.saveSymptoms(it)
                            }
                            responseBody?.medical_compliances?.let {
                                onBoardingRepo.deleteMedicalCompliance()
                                onBoardingRepo.saveMedicalCompliance(it)
                            }
                            responseBody?.mental_health?.let {
                                val mentalHealthList = ArrayList<MentalHealthEntity>()
                                it.forEach { listItem ->
                                    mentalHealthList.add(
                                        MentalHealthEntity(
                                            formType = listItem.type,
                                            formString = listItem.questions,
                                            userId = SecuredPreference.getUserId()
                                        )
                                    )
                                }
                                if (mentalHealthList.size > 0) {
                                    onBoardingRepo.deleteMHList()
                                    onBoardingRepo.insertMHList(list = mentalHealthList)
                                } else {
                                    onBoardingRepo.deleteMHList()
                                }
                            } ?: kotlin.run {
                                onBoardingRepo.deleteMHList()
                            }
                            responseBody?.programs?.let {
                                onBoardingRepo.deleteProgramList()
                                onBoardingRepo.saveProgramList(it)
                            }
                            onBoardingRepo.deleteDiagnosis()
                            responseBody?.diagnosis?.let {
                                onBoardingRepo.saveDiagnosis(it)
                            }
                            onBoardingRepo.deleteShortageReason()
                            responseBody?.reason?.let {
                                onBoardingRepo.saveShortageReason(it)
                            }
                            onBoardingRepo.deleteUnitList()
                            responseBody?.units?.let {
                                onBoardingRepo.saveUnitList(it)
                            }
                            SecuredPreference.saveClinicalWorkflow(responseBody?.clinical_workflow)
                            responseBody?.countries?.let { countriesList ->
                                if (countriesList.size > 0) {
                                    var measurementType = DefinedParams.Unit_Measurement_Metric_Type
                                    countriesList[0].unit_measurement?.let {
                                        measurementType = it
                                    }
                                    SecuredPreference.putString(
                                        SecuredPreference.EnvironmentKey.MEASUREMENT_TYPE_KEY.name,
                                        measurementType
                                    )
                                }
                            }
                            responseBody?.account?.let { account ->
                                SecuredPreference.putString(SecuredPreference.EnvironmentKey.ACCOUNT.name,account)
                            }
                            responseBody?.operating_unit?.let { operating_unit ->
                                SecuredPreference.putString(SecuredPreference.EnvironmentKey.OPERATING_UNIT.name,operating_unit)
                            }
                            responseBody?.nutrition_lifestyle?.let { nutritionList ->
                                onBoardingRepo.saveNutritionLifeStyle(nutritionList)
                            }
                            responseBody?.customized_workflows?.let { customized_workflows ->
                               val moduleString = Gson().toJson(customized_workflows)
                                onBoardingRepo.saveFormEntity(
                                    FormEntity(
                                    formType = DefinedParams.Workflow,
                                    formString = moduleString,
                                    userId = SecuredPreference.getUserId()
                                ))
                            }
                            metaDataComplete.postSuccess()
                        } else {
                            metaDataComplete.postError()
                        }
                    } catch (e: Exception) {
                        metaDataComplete.postError()
                    }
                }
                SecuredPreference.getBoolean(SecuredPreference.EnvironmentKey.ISOFFLINELOGIN.name) -> {
                    metaDataComplete.postSuccess()
                }
                else -> {
                    metaDataComplete.postError(NetworkConstants.NETWORK_ERROR)
                }
            }
        }
    }

    fun getSiteList(userSite: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                siteListLiveData.postLoading()
                val siteList = onBoardingRepo.getSiteList(userSite, SecuredPreference.getUserId())
                siteListLiveData.postSuccess(siteList)
            } catch (e: Exception) {
                siteListLiveData.postError()
            }
        }
    }

    private fun fetchLabRiskFactor() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = onBoardingRepo.getLabRiskFactor()
                if (response.isSuccessful) {
                    val body = response.body()?.non_lab
                    if (body != null) {
                        val baseType: Type =
                            object : TypeToken<ArrayList<RiskClassificationModel>>() {}.type
                        val resultString = Gson().toJson(
                            body,
                            baseType
                        )
                        onBoardingRepo.insertRiskFactor(RiskFactorEntity(nonLabEntity = resultString))
                        translationComplete.postValue(true)
                    } else {
                        translationComplete.postValue(false)
                    }
                } else {
                    translationComplete.postValue(false)
                }
            } catch (e: Exception) {
                translationComplete.postValue(false)
            }

        }
    }

    fun storeSelectedEntity(siteEntity: SiteEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                onBoardingRepo.storeSelectedSiteEntity(siteEntity)
                siteStoredLiveData.postValue(true)
            } catch (e: Exception) {
                siteStoredLiveData.postValue(false)
            }
        }
    }

    fun getMedicalReviewStaticData() {
        viewModelScope.launch(Dispatchers.IO) {
            when {
                connectivityManager.isNetworkAvailable() -> {
                    try {
                        val response = onBoardingRepo.getMedicalReviewStaticData()
                        if (response.isSuccessful) {
                            val data = response.body()
                            data?.let { medicalReviewStaticData ->
                                onBoardingRepo.deleteComorbidity()
                                onBoardingRepo.saveComorbidity(medicalReviewStaticData.comorbidity)
                                onBoardingRepo.deleteCurrentMedication()
                                onBoardingRepo.saveCurrentMedication(medicalReviewStaticData.current_medication)
                                onBoardingRepo.deleteComplication()
                                onBoardingRepo.saveComplication(medicalReviewStaticData.complication)
                                onBoardingRepo.deletePhysicalExamination()
                                onBoardingRepo.savePhysicalExamination(medicalReviewStaticData.physical_examination)
                                onBoardingRepo.deleteCompliants()
                                onBoardingRepo.saveCompliants(medicalReviewStaticData.complaints)
                                onBoardingRepo.deleteLifeStyle()
                                onBoardingRepo.saveLifeStyle(medicalReviewStaticData.lifestyle)
                                onBoardingRepo.deleteTreatmentPlanData()
                                medicalReviewStaticData.treatment_plan_form_data?.let { list ->
                                    list.forms?.forEach { model ->
                                        if (list.options != null) {
                                            list.frequency_key = model.frequency_key
                                            list.label_name = model.label_name
                                            val gson = Gson()
                                            val jsonString = gson.toJson(list)
                                            onBoardingRepo.saveTreatmentPlan(
                                                TreatmentPlanEntity(
                                                    frequencyKey = model.frequency_key!!,
                                                    value = jsonString,
                                                    userId = SecuredPreference.getUserId()
                                                )
                                            )
                                        }
                                    }
                                }
                                medicalReviewStaticDataResponse.postSuccess(response.body())
                            } ?: kotlin.run {
                                medicalReviewStaticDataResponse.postSuccess(response.body())
                            }
                        } else {
                            medicalReviewStaticDataResponse.postError()
                        }
                    } catch (e: Exception) {
                        medicalReviewStaticDataResponse.postError()
                    }
                }
                SecuredPreference.getBoolean(SecuredPreference.EnvironmentKey.ISOFFLINELOGIN.name) -> {
                    medicalReviewStaticDataResponse.postSuccess()
                }
                else -> {
                    medicalReviewStaticDataResponse.postError(NetworkConstants.NETWORK_ERROR)
                }
            }
        }
    }

}