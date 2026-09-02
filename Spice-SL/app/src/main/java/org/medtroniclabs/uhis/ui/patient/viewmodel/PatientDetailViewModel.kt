package org.medtroniclabs.uhis.ui.patient.viewmodel

import android.content.Context
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.appextensions.postError
import org.medtroniclabs.uhis.appextensions.postLoading
import org.medtroniclabs.uhis.appextensions.postSuccess
import org.medtroniclabs.uhis.appextensions.setError
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.APIResponse
import org.medtroniclabs.uhis.data.model.MedicalReviewBaseRequest
import org.medtroniclabs.uhis.data.ncd.NCDDiagnosisRequestResponse
import org.medtroniclabs.uhis.data.registration.ConfirmDiagnosesRequest
import org.medtroniclabs.uhis.data.registration.MedicationSearchReqModel
import org.medtroniclabs.uhis.data.registration.PatientDetailsModel
import org.medtroniclabs.uhis.data.registration.PrescriptionModel
import org.medtroniclabs.uhis.data.registration.RequestPatientDetail
import org.medtroniclabs.uhis.data.registration.ResponsePatientDetail
import org.medtroniclabs.uhis.data.registration.SummaryResponse
import org.medtroniclabs.uhis.db.entity.DiagnosisEntity
import org.medtroniclabs.uhis.db.entity.SiteEntity
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.formgeneration.model.FormLayout
import org.medtroniclabs.uhis.model.PatientDetailRequest
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.utils.ConnectivityManager
import org.medtroniclabs.uhis.repo.MedicalReviewRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject

@HiltViewModel
class PatientDetailViewModel @Inject constructor(
    private val medicalReviewRepo: MedicalReviewRepository,
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
) : BaseViewModel(dispatcherIO) {
    val patientDetailsResponse = MutableLiveData<Resource<PatientDetailsModel>>()

    var patientId: Long? = null
    var patientVisitId: Long? = null
    var origin: String? = null
    val medicationSearchResponse = MutableLiveData<Resource<ArrayList<PrescriptionModel>>>()
    val medicalReviewSummaryResponse = MutableLiveData<Resource<SummaryResponse>>()
    var patientTrackId: Long = -1

    val confirmDiagnosisRequestData = ConfirmDiagnosesRequest()
    val confirmDiagnosisRequest = MutableLiveData<Resource<HashMap<String, Any>>>()
    val screeningDetailResponse = MutableLiveData<Resource<ResponsePatientDetail>>()
    var screeningId: Long? = null
    var patientDetails: PatientDetailsModel? = null
    var height: FormLayout? = null
    var weight: FormLayout? = null
    var bpLog: FormLayout? = null
    val resultHashMap = HashMap<String, Any>()
    var diagnosisList = ArrayList<DiagnosisEntity>()
    val siteEntity = MutableLiveData<SiteEntity>()
    val recommendationResponse = MutableLiveData<Resource<ArrayList<PrescriptionModel>>>()

    @Inject
    lateinit var connectivityManager: ConnectivityManager

    fun getPatientDetails(
        context: Context,
        isAssessmentDataRequired: Boolean,
        isPrescriberRequired: Boolean = false,
        isLifestyleRequired: Boolean = false,
        showLoader: Boolean = true,
    ) {
        patientId?.let {
            val request =
                PatientDetailsModel(
                    it,
                    isAssessmentDataRequired = isAssessmentDataRequired,
                    isPrescriberRequired = isPrescriberRequired,
                    isLifestyleRequired = isLifestyleRequired,
                    sessionRequired = false,
                )
            if (connectivityManager.isNetworkAvailable()) {
                fetchPatientDetails(request, showLoader)
            } else if (showLoader) {
                patientDetailsResponse.setError(context.getString(R.string.no_internet_error))
            }
            ""
        }
    }

    private fun fetchPatientDetails(
        request: PatientDetailsModel,
        showLoader: Boolean,
    ) {
        viewModelScope.launch(dispatcherIO) {
            if (showLoader) {
                patientDetailsResponse.postLoading()
            }
            try {
                request.apply {
                    tenantId = SecuredPreference.getTenantId()
                }
                val response = medicalReviewRepo.getPatientDetails(PatientDetailRequest(patientId = null))
                handleResponseState(response, showLoader)
            } catch (_: Exception) {
                if (showLoader) {
                    patientDetailsResponse.postError()
                }
            }
        }
    }

    private fun handleResponseState(
        response: Response<APIResponse<PatientDetailsModel>>,
        showLoader: Boolean,
    ) {
        if (response.isSuccessful) {
            val entity = response.body()?.entity
            if (entity == null) {
                patientDetailsResponse.postError()
            } else {
                screeningId = entity.screeningLogId
                patientDetailsResponse.postSuccess(data = entity)
            }
        } else if (showLoader) {
            patientDetailsResponse.postError()
        }
    }

    fun searchMedication(
        context: Context,
        requestModel: MedicationSearchReqModel,
    ) {
        if (connectivityManager.isNetworkAvailable()) {
            viewModelScope.launch(dispatcherIO) {
                medicationSearchResponse.postLoading()
                try {
                    val response = medicalReviewRepo.searchMedication(requestModel)

                    if (response.isSuccessful) {
                        val res = response.body()
                        if (res?.status == true) {
                            medicationSearchResponse.postSuccess(res.entityList ?: ArrayList())
                        } else {
                            medicationSearchResponse.postError()
                        }
                    } else {
                        medicationSearchResponse.postError()
                    }
                } catch (_: Exception) {
                    medicationSearchResponse.postError()
                }
            }
        } else {
            medicationSearchResponse.setError(context.getString(R.string.no_internet_error))
        }
    }

    /**
     * Confirm-diagnosis update for the nurse flow. Routes to the existing
     * /medical-review/confirm-diagnosis/update endpoint (via [NCDDiagnosisRequestResponse]) and
     * reuses [confirmDiagnosisRequest] so the dialog's success/error handling stays unchanged.
     */
    fun updateConfirmDiagnosis(
        context: Context,
        request: NCDDiagnosisRequestResponse,
    ) {
        try {
            viewModelScope.launch(dispatcherIO) {
                try {
                    if (connectivityManager.isNetworkAvailable()) {
                        confirmDiagnosisRequest.postLoading()
                        val response = medicalReviewRepo.updateConfirmDiagnosis(request)
                        if (response.isSuccessful) {
                            val res = response.body()
                            if (res?.status == true) {
                                confirmDiagnosisRequest.postSuccess(res.entity)
                            } else {
                                confirmDiagnosisRequest.postError()
                            }
                        } else {
                            confirmDiagnosisRequest.postError()
                        }
                    } else {
                        confirmDiagnosisRequest.postError(context.getString(R.string.no_internet_error))
                    }
                } catch (_: Exception) {
                    confirmDiagnosisRequest.postError()
                }
            }
        } catch (_: Exception) {
            confirmDiagnosisRequest.postError()
        }
    }

    fun getPatientMedicalReviewSummary(
        context: Context,
        request: MedicalReviewBaseRequest,
        refreshPatientDetails: Boolean = false,
    ) {
        if (connectivityManager.isNetworkAvailable()) {
            viewModelScope.launch(dispatcherIO) {
                try {
                    medicalReviewSummaryResponse.postLoading()
                    val response = medicalReviewRepo.getPatientMedicalReviewSummary(request)
                    if (response.isSuccessful) {
                        val res = response.body()?.entity
                        res?.refreshPatientDetails = refreshPatientDetails
                        medicalReviewSummaryResponse.postSuccess(res)
                    } else {
                        medicalReviewSummaryResponse.postError()
                    }
                } catch (_: Exception) {
                    medicalReviewSummaryResponse.postError()
                }
            }
        } else {
            medicalReviewSummaryResponse.setError(context.getString(R.string.no_internet_error))
        }
    }

    fun getScreeningDetails(request: RequestPatientDetail) {
        if (connectivityManager.isNetworkAvailable()) {
            viewModelScope.launch(dispatcherIO) {
                try {
                    screeningDetailResponse.postLoading()
                    val response = medicalReviewRepo.getScreeningDetails(request)
                    if (response.isSuccessful) {
                        val res = response.body()
                        if (res?.status == true) {
                            screeningDetailResponse.postSuccess(res.entity)
                        } else {
                            screeningDetailResponse.postError()
                        }
                    } else {
                        screeningDetailResponse.postError()
                    }
                } catch (_: IOException) {
                    screeningDetailResponse.postError()
                }
            }
        } else {
            screeningDetailResponse.postError()
        }
    }

    fun getCountySubCountyIds() {
        try {
            viewModelScope.launch(dispatcherIO) {
                (medicalReviewRepo.getUpazilaList() as? List<*>?)?.let { list ->
                    if (list.isNotEmpty()) {
                        (list[0] as? SiteEntity?)?.let { site ->
                            siteEntity.postValue(site)
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Exception - Catch block
        }
    }

    fun getSubCountyById() {
        viewModelScope.launch(dispatcherIO) {
            siteEntity.value?.subCountyId?.let {
                // autoPopulateSubCounty.postValue(medicalReviewRepo.getSubCountyById(it).name)
            }
        }
    }

    fun getDiagnosisList() {
        try {
            viewModelScope.launch(dispatcherIO) {
                val res = medicalReviewRepo.getDiagnosisList()
                if (res.isNotEmpty()) {
                    diagnosisList = ArrayList(res)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getRecommendation(
        context: Context,
        requestModel: MedicationSearchReqModel,
    ) {
        if (connectivityManager.isNetworkAvailable()) {
            viewModelScope.launch(dispatcherIO) {
                recommendationResponse.postLoading()
                try {
                    val response = medicalReviewRepo.medicationList(requestModel)
                    if (response.isSuccessful) {
                        val res = response.body()
                        if (res?.status == true) {
                            recommendationResponse.postSuccess(res.entityList ?: ArrayList())
                        } else {
                            recommendationResponse.postError()
                        }
                    } else {
                        recommendationResponse.postError()
                    }
                } catch (_: Exception) {
                    recommendationResponse.postError()
                }
            }
        } else {
            recommendationResponse.setError(context.getString(R.string.no_internet_error))
        }
    }
}
