package com.mdtlabs.ncd.ui.medicalreview.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.LabTestModel
import com.mdtlabs.ncd.data.model.LabTestSearchResponse
import com.mdtlabs.ncd.data.model.SearchModel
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
    var selectedLabTest: LabTestSearchResponse? = null
    var patientTrackId: String = ""

    fun searchLabTest(searchValue: String) {
        try {
            val request = SearchModel(
                searchValue = searchValue, country = SecuredPreference.getString(
                    SecuredPreference.EnvironmentKey.COUNTRY_ID.name
                )
            )

            viewModelScope.launch(Dispatchers.IO) {
                searchResponse.postLoading()
                val response = medicalReviewRepo.searchLabTest(request)
                if (response.isSuccessful) {
                    searchResponse.postSuccess(data = response.body())
                } else
                    searchResponse.postError()
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getLabTestResults(labTestId: String) {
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
                        list?.sortBy { if (it.containsKey(DefinedParams.Display_Order)) (it[DefinedParams.Display_Order] as Number).toInt() else null }
                        editModel?.patient_labtest_results = list
                        labTestResultResponse.postSuccess(list)
                    }
                } else
                    labTestResultResponse.postError()
            } catch (e: Exception) {
                e.printStackTrace()
                labTestResultResponse.postError()
            }
        }
    }

}