package com.medtroniclabs.spice.ui.enrollment.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import com.medtroniclabs.spice.appextensions.postError
import com.medtroniclabs.spice.appextensions.postLoading
import com.medtroniclabs.spice.appextensions.postSuccess
import com.medtroniclabs.spice.common.FilterEnum
import com.medtroniclabs.spice.common.Filters
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.enrollment.LIST_LIMIT
import com.medtroniclabs.spice.data.enrollment.PatientListDataSource
import com.medtroniclabs.spice.data.model.AdvancedSearchModel
import com.medtroniclabs.spice.data.model.FilterModel
import com.medtroniclabs.spice.data.model.MedicalReviewBaseRequest
import com.medtroniclabs.spice.data.model.PatientDetails
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.network.ApiHelper
import com.medtroniclabs.spice.network.resource.Resource
import com.medtroniclabs.spice.network.utils.ConnectivityManager
import com.medtroniclabs.spice.ui.AdvancedSearchListener
import com.medtroniclabs.spice.ui.PatientSearchDataSource
import com.medtroniclabs.spice.ui.UIConstants
import com.medtroniclabs.spice.ui.medicalreview.GetPatientsCount
import com.medtroniclabs.spice.ui.medicalreview.repo.MedicalReviewRepository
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
    val filterData = MutableLiveData<Boolean>()

    var searchPatientId = ""
    var menuInfo: String = ""
    var firstName = ""
    var lastName = ""
    var mobileNumber = ""
    var cvd_risk_score = -1
    var last_review_date: Int? = null

    var origin = ""
    var isPatientsListFetched = false
    var isSiteBasedSearch = true
    var isMyPatients = false
    var isFromEnrollment = false
    var isRedRiskPatient: Int? = null
    var operating_unit: String? = null

    @Inject
    lateinit var connectivityManager: ConnectivityManager

    val patients = Pager(config = PagingConfig(pageSize = LIST_LIMIT), pagingSourceFactory = {
        PatientListDataSource(
            apiHelper,
            this,
            isRedRiskPatient,
            last_review_date,
            cvd_risk_score,
            operating_unit,
            filters = getFilters()
        )
    }).flow

    private fun getFilters(): FilterModel? {
        return if (isFromEnrollment)
            FilterModel(patient_status = FilterEnum.NOT_ENROLLED.toString())
        else if (isMyPatients)
            Filters.getFilters()
        else
            FilterModel(screening_referral = isMyPatients)
    }

    override fun patientsCount(count: String) {
        totalPatientCount.postValue(count)
    }

    val patientSearch = Pager(config = PagingConfig(pageSize = LIST_LIMIT), pagingSourceFactory = {
        val sortListObject = ArrayList<Pair<String, Any>>()
        if (isMyPatients) {
            isRedRiskPatient?.let {
                sortListObject.add(Pair(IntentConstants.ISREDRISKPATIENT, it))
            }
            last_review_date?.let {
                sortListObject.add(Pair(IntentConstants.IntentNextMedicalReviewDate, it))
            }
        }
        sortListObject.add(Pair(IntentConstants.CVDRISKSCORE, cvd_risk_score))
        PatientSearchDataSource(
            isSiteBasedSearch,
            apiHelper, searchPatientId, AdvancedSearchModel(
                SecuredPreference.getSelectedSiteEntity()?.tenantId ?: "",
                firstName,
                lastName,
                mobileNumber,
                sort = CommonUtils.getSortHashmap(sortListObject)
            ), this,
            operating_unit,
            filters = getFilters()
        )
    }).flow

    fun createPatientVisit(
        request: MedicalReviewBaseRequest,
        isInitialReview: Boolean,
        patientID: String
    ) {
        if (connectivityManager.isNetworkAvailable()) {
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
        } else {
            patientVisitResponse.postError(UIConstants.noInternetMessage)
        }
    }

    override fun advancedPatientsCount(count: String) {
        advancedPatientsCount.postValue(count)
    }
}