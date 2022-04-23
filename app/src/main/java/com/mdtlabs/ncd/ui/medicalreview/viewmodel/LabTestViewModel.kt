package com.mdtlabs.ncd.ui.medicalreview.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.common.StringConverter
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.*
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.ui.medicalreview.repo.MedicalReviewRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LabTestViewModel @Inject constructor(private val medicalReviewRepo: MedicalReviewRepository) :
    ViewModel() {
    var editModel: LabTestModel? = null
    val labTestResultResponse = MutableLiveData<Resource<ArrayList<HashMap<String, Any>>>>()
    val searchResponse = MutableLiveData<Resource<ArrayList<LabTestSearchResponse>?>>()
    val labTestListResponse = MutableLiveData<Resource<LabTestListResponse>>()
    val referLabTestResponse = MutableLiveData<Resource<HashMap<String, Any>>>()
    val createResultResponse = MutableLiveData<Resource<HashMap<String, Any>>>()
    val resultDetailsResponse = MutableLiveData<Resource<HashMap<String, Any>>>()
    val removeLabTestResponse = MutableLiveData<Resource<HashMap<String, Any>>>()
    val reviewResultResponse = MutableLiveData<Resource<HashMap<String, Any>>>()
    var selectedLabTest: LabTestSearchResponse? = null
    var patientTrackId: String = ""
    var patientVisitId: String = ""
    val isToRefer = MutableLiveData(false)
    var labTestLists = ArrayList<LabTestModel>()
    var labTestUnitList = ArrayList<UnitMetricEntity>()

    init {
        getLabTestUnitList()
    }

    fun searchLabTest(searchValue: String) {
        viewModelScope.launch(Dispatchers.IO) {
            searchResponse.postLoading()
            try {
                val request = SearchModel(
                    searchValue = searchValue, country = SecuredPreference.getString(
                        SecuredPreference.EnvironmentKey.COUNTRY_ID.name
                    )
                )
                val response = medicalReviewRepo.searchLabTest(request)
                if (response.isSuccessful) {
                    searchResponse.postSuccess(data = response.body())
                } else
                    searchResponse.postError()
            } catch (e: Exception) {
                searchResponse.postError()
            }
        }
    }

    fun getLabTestResults(labTestId: String, labtestName: String?) {
        val request = HashMap<String, String>()
        request[DefinedParams.Labtest_Id] = labTestId
        SecuredPreference.getSelectedSiteEntity()?.tenantId?.let {
            request[DefinedParams.TenantId] = it
        }
        viewModelScope.launch(Dispatchers.IO) {
            labTestResultResponse.postLoading()
            try {
                val response = medicalReviewRepo.getLabTestResult(request)
                if (response.isSuccessful) {
                    response.body().let { list ->
                        val resultList = ArrayList<HashMap<String, Any>>()
                        if(list.isNullOrEmpty())
                        {
                            val resultMap = HashMap<String, Any>()
                            resultMap[DefinedParams.NAME] = labtestName ?: ""
                            resultMap[DefinedParams.Display_Order] = 1
                            resultList.add(resultMap)
                            editModel?.patient_labtest_results = resultList
                            labTestResultResponse.postSuccess(resultList)
                        }
                        else
                        {
                            list.sortBy { if (it.containsKey(DefinedParams.Display_Order)) (it[DefinedParams.Display_Order] as Number).toInt() else null }
                            editModel?.patient_labtest_results = list
                            labTestResultResponse.postSuccess(list)
                        }
                    }
                } else
                    labTestResultResponse.postError()
            } catch (e: Exception) {
                labTestResultResponse.postError()
            }
        }
    }

    fun getLabTestList(isFromTechnicianLogin: Boolean = false) {
        val request = HashMap<String, Any?>()
        request[DefinedParams.Patient_Track_Id] = patientTrackId
        SecuredPreference.getSelectedSiteEntity()?.let {
            request[DefinedParams.TenantId] = it.tenantId
            if (isFromTechnicianLogin) {
                request[DefinedParams.role_name] = it.role
                request[DefinedParams.is_latest_required] = false
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            labTestListResponse.postLoading()
            try {
                val response = medicalReviewRepo.getPatientLabTests(request)
                if (response.isSuccessful) {
                    response.body().let { list ->
                        labTestListResponse.postSuccess(list)
                    }
                } else
                    labTestListResponse.postError()
            } catch (e: Exception) {
                e.printStackTrace()
                labTestListResponse.postError()
            }
        }
    }

    fun referLabTest(labTestList: ArrayList<LabTestModel>) {
        val request = HashMap<String, Any>()
        request[DefinedParams.Lab_Test] = labTestList
        request[DefinedParams.Patient_Track_Id] = patientTrackId
        request[DefinedParams.Patient_Visit_Id] = patientVisitId
        SecuredPreference.getSelectedSiteEntity()?.tenantId?.let {
            request[DefinedParams.TenantId] = it
        }
        viewModelScope.launch(Dispatchers.IO) {
            labTestListResponse.postLoading()
            try {
                val response = medicalReviewRepo.referLabTest(request)
                if (response.isSuccessful) {
                    response.body().let { list ->
                        referLabTestResponse.postSuccess(list)
                    }
                } else
                    referLabTestResponse.postError(StringConverter.getErrorMessage(response.errorBody()))
            } catch (e: Exception) {
                e.printStackTrace()
                referLabTestResponse.postError()
            }
        }
    }

    fun createLabTestResult(request: HashMap<String, Any>) {

        viewModelScope.launch(Dispatchers.IO) {
            createResultResponse.postLoading()
            try {
                val response = medicalReviewRepo.createLabTestResult(request)
                if (response.isSuccessful) {
                    response.body().let { list ->
                        createResultResponse.postSuccess(list)
                    }
                } else
                    createResultResponse.postError()
            } catch (e: Exception) {
                e.printStackTrace()
                createResultResponse.postError()
            }
        }
    }

    fun getResultDetails(labTestId: String) {
        val request = HashMap<String, Any>()
        SecuredPreference.getSelectedSiteEntity()?.tenantId?.let {
            request[DefinedParams.TenantId] = it
        }
        request[DefinedParams.Patient_LabTest_Id] = labTestId
        viewModelScope.launch(Dispatchers.IO) {
            resultDetailsResponse.postLoading()
            try {
                val response = medicalReviewRepo.getLabTestResultDetails(request)
                if (response.isSuccessful) {
                    response.body().let { list ->
                        resultDetailsResponse.postSuccess(list)
                    }
                } else
                    resultDetailsResponse.postError()
            } catch (e: Exception) {
                e.printStackTrace()
                resultDetailsResponse.postError()
            }
        }
    }

    private fun getLabTestUnitList() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val list = medicalReviewRepo.getUnitList(DefinedParams.LABTEST)
                list.let {
                    if(it.isNotEmpty())
                        labTestUnitList.addAll(it)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun removeLabTest(request: HashMap<String, Any>, model: LabTestModel) {

        viewModelScope.launch(Dispatchers.IO) {
            removeLabTestResponse.postLoading()
            try {
                val response = medicalReviewRepo.removeLabTest(request)
                if (response.isSuccessful) {
                    response.body().let { list ->
                        list?.set(DefinedParams.Other, model)
                        removeLabTestResponse.postSuccess(list)
                    }
                } else
                    removeLabTestResponse.postError()
            } catch (e: Exception) {
                e.printStackTrace()
                removeLabTestResponse.postError()
            }
        }
    }

    fun reviewLabTestResult(request: HashMap<String, Any>) {

        viewModelScope.launch(Dispatchers.IO) {
            reviewResultResponse.postLoading()
            try {
                val response = medicalReviewRepo.reviewLabTestResult(request)
                if (response.isSuccessful) {
                    response.body().let { list ->
                        reviewResultResponse.postSuccess(list)
                    }
                } else
                    reviewResultResponse.postError()
            } catch (e: Exception) {
                e.printStackTrace()
                reviewResultResponse.postError()
            }
        }
    }
}