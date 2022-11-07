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
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.enrollment.LIST_LIMIT
import com.medtroniclabs.spice.data.enrollment.PatientListDataSource
import com.medtroniclabs.spice.data.model.AdvancedSearchModel
import com.medtroniclabs.spice.data.model.FilterModel
import com.medtroniclabs.spice.data.model.MedicalReviewBaseRequest
import com.medtroniclabs.spice.data.model.PatientDetails
import com.medtroniclabs.spice.di.IoDispatcher
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.network.ApiHelper
import com.medtroniclabs.spice.network.resource.Resource
import com.medtroniclabs.spice.network.utils.ConnectivityManager
import com.medtroniclabs.spice.ui.AdvancedSearchListener
import com.medtroniclabs.spice.ui.PatientSearchDataSource
import com.medtroniclabs.spice.ui.UIConstants
import com.medtroniclabs.spice.ui.medicalreview.GetPatientsCount
import com.medtroniclabs.spice.ui.medicalreview.repo.MedicalReviewRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PatientListViewModel @Inject constructor(
    private val apiHelper: ApiHelper,
    private val medicalReviewRepo: MedicalReviewRepository,
    @IoDispatcher private val dispatcherIO: CoroutineDispatcher
) : ViewModel(),
    GetPatientsCount,
    AdvancedSearchListener {

    val filterReset = MutableLiveData(false)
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
    var isSiteBasedSearch = true
    var isFromEnrollment = false
    var isRedRiskPatient: Int? = null
    var operating_unit: String? = null

    @Inject
    lateinit var connectivityManager: ConnectivityManager

    val patients = Pager(config = PagingConfig(pageSize = LIST_LIMIT), pagingSourceFactory = {
        PatientListDataSource(
            apiHelper,
            this,
            operating_unit,
            filters = getFilters(),
            sort = getSortBy(),
            isLabtestReferred(),
            isMedicationPrescribed()
        )
    }).flow

    private fun getSortBy(): HashMap<String, Any> {
        val sortListObject = Filters.sort ?: HashMap()
        //Only for default sort
        if (sortListObject.isEmpty()) {
            if (origin == DefinedParams.Patients) {
                isRedRiskPatient?.let {
                    sortListObject.put(FilterEnum.IS_RED_RISK_PATIENT.title, it)
                }
            } else {
                sortListObject[FilterEnum.CVD_RISK_SCORE.title] = cvd_risk_score
            }
        }

        return sortListObject
    }

    private fun getFilters(): FilterModel? {
        val model = if (isFromEnrollment)
            FilterModel(patientStatus = FilterEnum.NOT_ENROLLED.toString())
        else
            Filters.getFilters()?.apply {
                screeningReferral = isPatientListRequired()
            }
        if(origin == DefinedParams.PatientEdit)
            model?.patientStatus = FilterEnum.ENROLLED.title

        return model
    }

    override fun patientsCount(count: String) {
        totalPatientCount.postValue(count)
    }

    val patientSearch = Pager(config = PagingConfig(pageSize = LIST_LIMIT), pagingSourceFactory = {
        PatientSearchDataSource(
            isSiteBasedSearch,
            apiHelper,
            searchPatientId,
            AdvancedSearchModel(
                SecuredPreference.getSelectedSiteEntity()?.tenantId ?: "",
                firstName,
                lastName,
                mobileNumber
            ),
            this,
            operating_unit,
            filters = getFilters(),
            sort = getSortBy(),
            isLabtestReferred(),
            isMedicationPrescribed()
        )
    }).flow

    fun createPatientVisit(
        request: MedicalReviewBaseRequest,
        isInitialReview: Boolean,
        patientID: String
    ) {
        if (connectivityManager.isNetworkAvailable()) {
            patientVisitResponse.postLoading()
            viewModelScope.launch(dispatcherIO) {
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

    fun isPatientListRequired(): Boolean {
        return when (origin) {
            DefinedParams.Patients, DefinedParams.PatientEdit, DefinedParams.Refill, UIConstants.investigation, DefinedParams.LifeStyle -> true
            else -> false
        }
    }

    private fun isLabtestReferred(): Boolean {
        return when (origin) {
            UIConstants.investigation -> true
            else -> false
        }
    }

    private fun isMedicationPrescribed(): Boolean {
        return when (origin) {
            DefinedParams.Refill -> true
            else -> false
        }
    }
}