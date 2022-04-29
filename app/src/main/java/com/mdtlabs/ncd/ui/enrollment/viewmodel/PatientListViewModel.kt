package com.mdtlabs.ncd.ui.enrollment.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.cachedIn
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.enrollment.LIST_LIMIT
import com.mdtlabs.ncd.data.enrollment.PatientListDataSource
import com.mdtlabs.ncd.data.model.AdvancedSearchModel
import com.mdtlabs.ncd.data.model.MedicalReviewBaseRequest
import com.mdtlabs.ncd.data.model.PatientDetails
import com.mdtlabs.ncd.data.model.PatientListReqModel
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.network.ApiHelper
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.ui.AdvancedSearchListener
import com.mdtlabs.ncd.ui.PatientSearchDataSource
import com.mdtlabs.ncd.ui.medicalreview.GetPatientsCount
import com.mdtlabs.ncd.ui.medicalreview.repo.MedicalReviewRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PatientListViewModel @Inject constructor(
    private val apiHelper: ApiHelper,
    private val medicalReviewRepo: MedicalReviewRepository
) : ViewModel(),
    GetPatientsCount,
    AdvancedSearchListener {

    var spanCount: Int = DefinedParams.span_count_1
    var totalPatientCount = MutableLiveData<String>()
    var advancedPatientsCount = MutableLiveData<String>()
    val patientVisitResponse = MutableLiveData<Resource<PatientDetails>>()

    var searchPatientId = ""
    var menuInfo: String = ""
    var firstName = ""
    var lastName = ""
    var mobileNumber = ""
    var cvd_risk_score = -1
    var last_review_date = ""

    var origin = ""
    var isPatientsListFetched = false
    var isSiteBasedSearch = true
    var isMyPatients = false
    var isFromEnrollment = false

    val patients = Pager(config = PagingConfig(pageSize = LIST_LIMIT), pagingSourceFactory = {
        PatientListDataSource(apiHelper, this, isMyPatients, isFromEnrollment)
    }).flow.cachedIn(viewModelScope)

    override fun patientsCount(count: String) {
        totalPatientCount.postValue(count)
    }

    val patientSearch = Pager(config = PagingConfig(pageSize = LIST_LIMIT), pagingSourceFactory = {
        PatientSearchDataSource(
            isMyPatients,
            isFromEnrollment,
            isSiteBasedSearch,
            apiHelper, searchPatientId, AdvancedSearchModel(
                SecuredPreference.getSelectedSiteEntity()?.tenantId ?: "",
                firstName,
                lastName,
                mobileNumber,
                sort = if (last_review_date.isEmpty()) null else PatientListReqModel.Sort(
                    cvd_risk_score,
                    last_review_date
                )
            ), this
        )
    }).flow.cachedIn(viewModelScope)

    fun createPatientVisit(
        request: MedicalReviewBaseRequest,
        isInitialReview: Boolean,
        patientID: String
    ) {
        patientVisitResponse.postLoading()
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = medicalReviewRepo.createPatientVisit(request)
                if (response.isSuccessful) {
                    response.body()?.let {
                        patientVisitResponse.postSuccess(
                            PatientDetails(
                                it._id,
                                isInitialReview,
                                patientID
                            )
                        )
                    }
                } else {
                    patientVisitResponse.postError()
                }
            } catch (e: Exception) {
                patientVisitResponse.postError()
            }
        }
    }

    override fun advancedPatientsCount(count: String) {
        advancedPatientsCount.postValue(count)
    }
}