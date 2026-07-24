package org.medtroniclabs.uhis.ui.patient.viewmodel

import android.content.Context
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.appextensions.postError
import org.medtroniclabs.uhis.appextensions.postLoading
import org.medtroniclabs.uhis.appextensions.postSuccess
import org.medtroniclabs.uhis.appextensions.setError
import org.medtroniclabs.uhis.common.DateUtils
import org.medtroniclabs.uhis.common.PatientStatusEvaluator
import org.medtroniclabs.uhis.common.StringConverter
import org.medtroniclabs.uhis.data.PrescriptionListRequest
import org.medtroniclabs.uhis.data.registration.GlucoseLog
import org.medtroniclabs.uhis.data.registration.NurseCreateResponse
import org.medtroniclabs.uhis.data.registration.NurseMrRequestModel
import org.medtroniclabs.uhis.data.registration.PatientDetailsModel
import org.medtroniclabs.uhis.data.registration.PrescriptionItem
import org.medtroniclabs.uhis.data.registration.UnselectedDiagnosis
import org.medtroniclabs.uhis.db.entity.SiteEntity
import org.medtroniclabs.uhis.db.entity.SymptomEntity
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.formgeneration.config.DefinedParams
import org.medtroniclabs.uhis.model.PatientDetailRequest
import org.medtroniclabs.uhis.ncd.data.BPBGListModel
import org.medtroniclabs.uhis.ncd.data.BPLogList
import org.medtroniclabs.uhis.ncd.data.GlucoseLogList
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.network.utils.ConnectivityManager
import org.medtroniclabs.uhis.repo.MedicalReviewRepository
import org.medtroniclabs.uhis.repo.OnBoardingRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import org.medtroniclabs.uhis.data.Prescription as FhirPrescription

@HiltViewModel
class NurseMedicalReviewViewModel @Inject constructor(
    private val medicalReviewRepo: MedicalReviewRepository,
    private val onBoardingRepo: OnBoardingRepository,
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
    private val isNonProd: Boolean,
) : BaseViewModel(dispatcherIO) {
    @Inject
    lateinit var connectivityManager: ConnectivityManager
    val patientDetailsResponse = MutableLiveData<Resource<PatientDetailsModel>>()
    val latestConfirmDiagnosesList = MutableLiveData<Resource<PatientDetailsModel>>()
    var patientId: Long? = null
    var patientVisitId: Long? = null
    var patientIdString: String? = null
    var patientDetailsValue: PatientDetailsModel? = null
    val worseningSymptomsSelections = HashMap<String, Any>()
    var selectedSymptomsAndAdherence: String? = null
    var systolic: String? = null
    var diastolic: String? = null
    var initialReview: Boolean = false
    var symptomTypeListResponse = MutableLiveData<List<SymptomEntity>>()
    var nurseMrRequestModel: NurseMrRequestModel = NurseMrRequestModel()
    var unselectedDiagnosis: ArrayList<UnselectedDiagnosis>? = null
    var patientTrackId: Long? = null
    var instrctionEntered: String? = null
    var labTestId: Long? = null
    var nurseCreateResponse = MutableLiveData<Resource<NurseCreateResponse>>()
    var newPatientId: Long? = null
    var glucoseType = HashMap<String, Any>()
    var ouSitesLiveData = MutableLiveData<Resource<ArrayList<SiteEntity>>>()
    var selectedSymptomsAndAdherenceLiveData = MutableLiveData<String>()
    var glucoseLog: GlucoseLog? = null
    var glucoseLogList: ArrayList<GlucoseLog>? = null
    var executionCount = 0
    var isConfirmDiagnosis = false
    val patientDetailsDiagnosisResponse = MutableLiveData<Resource<PatientDetailsModel>>()

    // Single source of truth for the Controlled / Uncontrolled status. Both the bio-data display
    // and the value stamped onto the submit request read from here, so the two can never diverge.
    val patientControlStatus = MutableLiveData<PatientStatusEvaluator.ControlStatus?>()
    var currentControlStatus: PatientStatusEvaluator.ControlStatus? = null
        private set

    // Prior-visit clinical signals don't change during a review, so they are fetched once and
    // cached; status is then recomputed synchronously against this visit's data whenever it changes.
    private var historyBpReadings: List<PatientStatusEvaluator.BpReading> = emptyList()
    private var historyGlucose: List<PatientStatusEvaluator.GlucoseReading> = emptyList()
    private var historyPrescriptions: List<PatientStatusEvaluator.PrescriptionHistoryEntry>? = null
    private var clinicalHistoryLoaded = false
    val clinicalBpHistory = MutableLiveData<List<BPLogList>>()
    val clinicalGlucoseHistory = MutableLiveData<List<GlucoseLogList>>()

    fun getPatientDetails(
        context: Context,
        patientId: String,
    ) {
        if (connectivityManager.isNetworkAvailable()) {
            viewModelScope.launch(dispatcherIO) {
                patientDetailsResponse.postLoading()
                try {
                    val response = medicalReviewRepo.getPatientDetails(PatientDetailRequest(patientId = patientId))
                    if (response.isSuccessful) {
                        val res = response.body()
                        if (res?.status == true) {
                            patientDetailsResponse.postSuccess(res.entity)
                            patientDetailsDiagnosisResponse.postSuccess(res.entity)
                        } else {
                            patientDetailsResponse.postError()
                        }
                    } else {
                        patientDetailsResponse.postError()
                    }
                } catch (e: Exception) {
                    patientDetailsResponse.postError()
                }
            }
        } else {
            patientDetailsResponse.setError(context.getString(R.string.no_internet_error))
        }
    }

    fun getLatestDiagnoses(
        context: Context,
        request: PatientDetailsModel,
    ) {
        if (connectivityManager.isNetworkAvailable()) {
            viewModelScope.launch(dispatcherIO) {
                latestConfirmDiagnosesList.postLoading()
                try {
                    val response = medicalReviewRepo.getPatientDetails(PatientDetailRequest(patientId = patientIdString))
                    if (response.isSuccessful) {
                        val res = response.body()
                        if (res?.status == true) {
                            // Keep in-memory patient details in sync so bio-data and the
                            // edit-diagnosis dialog both see the latest confirmations.
                            patientDetailsValue = res.entity
                            patientDetailsDiagnosisResponse.postSuccess(res.entity)
                            latestConfirmDiagnosesList.postSuccess(res.entity)
                        } else {
                            latestConfirmDiagnosesList.postError()
                        }
                    } else {
                        latestConfirmDiagnosesList.postError()
                    }
                } catch (e: Exception) {
                    latestConfirmDiagnosesList.postError()
                }
            }
        } else {
            latestConfirmDiagnosesList.setError(context.getString(R.string.no_internet_error))
        }
    }

    fun applyLocalConfirmDiagnosis(
        confirmedDiagnoses: ArrayList<String>,
        diagnosisNotes: String?,
    ) {
        val current = patientDetailsValue ?: return
        val updatedUnselected = current.unselectedDiagnosis
            ?.filterNot { unselected ->
                confirmedDiagnoses.any { confirmed ->
                    confirmed.equals(unselected.name, ignoreCase = true) ||
                        confirmed.equals(unselected.cultureValue, ignoreCase = true)
                }
            }?.let { ArrayList(it) }
        val updatedDetails = current.copy(
            patientConfirmDiagnosis = confirmedDiagnoses,
            confirmDiagnosis = confirmedDiagnoses,
            diagnosisComments = diagnosisNotes,
            unselectedDiagnosis = updatedUnselected,
        )
        patientDetailsValue = updatedDetails
        unselectedDiagnosis = updatedUnselected
        latestConfirmDiagnosesList.postSuccess(updatedDetails)
    }

    /**
     * Loads prior-visit BP/BG (last month) and prescription list once, then recomputes status.
     * Safe to call repeatedly; the network fetch only runs the first time. When [memberId] is
     * missing it still recomputes against this visit's data alone.
     */
    fun loadClinicalHistoryIfNeeded(memberId: String?) {
        if (clinicalHistoryLoaded) {
            recomputePatientStatus()
            return
        }
        if (memberId.isNullOrBlank() && nurseMrRequestModel.patientReference.isNullOrBlank()) {
            recomputePatientStatus()
            return
        }
        clinicalHistoryLoaded = true
        viewModelScope.launch(dispatcherIO) {
            try {
                coroutineScope {
                    val bpDeferred = async {
                        if (!memberId.isNullOrBlank()) fetchHistoryBp(memberId) else emptyList()
                    }
                    val bgDeferred = async {
                        if (!memberId.isNullOrBlank()) fetchHistoryGlucose(memberId) else emptyList()
                    }
                    val rxDeferred = async { fetchPrescriptionHistory() }
                    historyBpReadings = bpDeferred.await()
                    historyGlucose = bgDeferred.await()
                    historyPrescriptions = rxDeferred.await()
                }
            } catch (_: Exception) {
                clinicalHistoryLoaded = false
            }
            recomputePatientStatus()
        }
    }

    /**
     * Recomputes Controlled / Uncontrolled using the same rules as spice-service NcdAlgorithm.
     * Shared by bio-data display and the submit payload.
     */
    fun recomputePatientStatus() {
        val status = evaluateControlStatus()
        currentControlStatus = status
        patientControlStatus.postValue(status)
    }

    /**
     * Refreshes the shared status and stamps it onto the request so the value sent to the backend
     * matches bio-data.
     */
    fun applyPatientStatusForSubmit() {
        recomputePatientStatus()
        nurseMrRequestModel.patientStatus = when (currentControlStatus) {
            PatientStatusEvaluator.ControlStatus.CONTROLLED -> DefinedParams.CONTROLLED
            PatientStatusEvaluator.ControlStatus.UNCONTROLLED -> DefinedParams.UN_CONTROLLED
            null -> null
        }
    }

    private fun evaluateControlStatus(): PatientStatusEvaluator.ControlStatus {
        // Match spice-service: merge visit + last-month history, sort taken-on DESC, keep latest 2.
        val nowMillis = System.currentTimeMillis()
        val visitBp = nurseMrRequestModel.bpLog?.let {
            PatientStatusEvaluator.BpReading(
                systolic = it.avgSystolic,
                diastolic = it.avgDiastolic,
                takenOnMillis = parseToMillisOrNow(it.bpTakenOn, nowMillis),
            )
        }
        val bpReadings = PatientStatusEvaluator.selectLatestBp(
            buildList {
                if (visitBp != null) add(visitBp)
                addAll(historyBpReadings)
            },
        )

        val visitGlucose = nurseMrRequestModel.glucoseLog
            ?.map {
                PatientStatusEvaluator.GlucoseReading(
                    type = it.glucoseType,
                    value = it.glucoseValue,
                    takenOnMillis = parseToMillisOrNow(it.glucoseDate, nowMillis),
                )
            }.orEmpty()
        val glucoseReadings = PatientStatusEvaluator.selectLatestGlucose(visitGlucose + historyGlucose)

        val symptomsLog = nurseMrRequestModel.symptomsLog
        val existingSymptoms = patientDetailsValue
            ?.symptoms
            ?.filter { it.isNotBlank() }
            ?.toSet()
            .orEmpty()
        // Null means the symptoms step was not captured this visit (skip name-diff, like backend).
        val visitSymptoms = symptomsLog?.symptoms?.mapNotNull { it.name?.takeIf(String::isNotBlank) }
        val compliance = symptomsLog?.compliance ?: patientDetailsValue?.compliance

        val visitPrescriptions = nurseMrRequestModel.prescription
            ?.prescriptionList
            ?.map { it.toHistoryEntry() }
            .orEmpty()
        val prescriptions = when {
            historyPrescriptions == null && visitPrescriptions.isEmpty() -> null
            else -> (visitPrescriptions + (historyPrescriptions ?: emptyList()))
        }

        return PatientStatusEvaluator.evaluate(
            bpReadings = bpReadings,
            glucoseReadings = glucoseReadings,
            existingSymptoms = existingSymptoms,
            visitSymptoms = visitSymptoms,
            complianceName = compliance,
            prescriptions = prescriptions,
        )
    }

    private suspend fun fetchHistoryBp(memberId: String): List<PatientStatusEvaluator.BpReading> {
        val response = medicalReviewRepo.bpLogList(
            BPBGListModel(memberId = memberId, sortOrder = -1, total = null, limit = HISTORY_PAGE_LIMIT),
        )
        if (!response.isSuccessful) return emptyList()
        val body = response.body()
        if (body?.status != true) return emptyList()
        val bpHistory = body.entity?.bpLogList ?: emptyList()
        clinicalBpHistory.postValue(bpHistory)
        val lastMonthStart = lastMonthStartMillis()
        return bpHistory
            .map {
                PatientStatusEvaluator.BpReading(
                    systolic = it.avgSystolic?.toDouble(),
                    diastolic = it.avgDiastolic?.toDouble(),
                    takenOnMillis = parseToMillis(it.bpTakenOn).takeUnless { ms -> ms == Long.MIN_VALUE },
                )
            }.filter { (it.takenOnMillis ?: Long.MIN_VALUE) >= lastMonthStart }
    }

    private suspend fun fetchHistoryGlucose(memberId: String): List<PatientStatusEvaluator.GlucoseReading> {
        val response = medicalReviewRepo.glucoseLogList(
            BPBGListModel(memberId = memberId, sortOrder = -1, total = null, limit = HISTORY_PAGE_LIMIT),
        )
        if (!response.isSuccessful) return emptyList()
        val body = response.body()
        if (body?.status != true) return emptyList()
        val glucoseHistory = body.entity?.glucoseLogList ?: emptyList()
        clinicalGlucoseHistory.postValue(glucoseHistory)
        val lastMonthStart = lastMonthStartMillis()
        return glucoseHistory
            .map {
                PatientStatusEvaluator.GlucoseReading(
                    type = it.glucoseType,
                    value = it.glucoseValue?.toDouble(),
                    takenOnMillis = parseToMillis(it.glucoseDateTime).takeUnless { ms -> ms == Long.MIN_VALUE },
                )
            }.filter { (it.takenOnMillis ?: Long.MIN_VALUE) >= lastMonthStart }
    }

    /**
     * Loads active + discontinued prescriptions from the same list API the MR prescription page uses.
     * Returns an empty list when the patient has none (uncontrolled); null only when reference is missing.
     */
    private suspend fun fetchPrescriptionHistory(): List<PatientStatusEvaluator.PrescriptionHistoryEntry>? {
        val patientReference = nurseMrRequestModel.patientReference?.takeIf { it.isNotBlank() }
            ?: patientTrackId?.toString()
            ?: return null
        return try {
            coroutineScope {
                val activeDeferred = async {
                    fetchPrescriptionList(patientReference, isActive = true)
                }
                val inactiveDeferred = async {
                    fetchPrescriptionList(patientReference, isActive = false)
                }
                (activeDeferred.await() + inactiveDeferred.await())
                    .map { it.toHistoryEntry() }
            }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun fetchPrescriptionList(
        patientReference: String,
        isActive: Boolean,
    ): List<FhirPrescription> {
        val response = medicalReviewRepo.getPrescriptionList(
            PrescriptionListRequest(
                patientReference = patientReference,
                isActive = isActive,
            ),
        )
        if (!response.isSuccessful || response.body()?.status != true) return emptyList()
        return response.body()?.entity.orEmpty()
    }

    private fun FhirPrescription.toHistoryEntry() =
        PatientStatusEvaluator.PrescriptionHistoryEntry(
            prescriptionId = prescriptionId,
            createdAtMillis = parseToMillis(prescribedSince),
            endDateMillis = parseToMillis(endDate),
            dosageFormName = dosageFormName,
            dosageFrequencyName = dosageFrequencyName ?: frequencyName,
            dosageUnitName = dosageUnitName,
            dosageUnitValue = dosageUnitValue,
        )

    private fun PrescriptionItem.toHistoryEntry() =
        PatientStatusEvaluator.PrescriptionHistoryEntry(
            prescriptionId = id?.toString() ?: medicationId?.toString(),
            createdAtMillis = parseToMillis(prescribedSince),
            endDateMillis = parseToMillis(endDate),
            dosageFormName = dosageFormName,
            dosageFrequencyName = dosageFrequencyName,
            dosageUnitName = dosageUnitName,
            dosageUnitValue = dosageUnitValue,
        )

    private fun lastMonthStartMillis(): Long {
        val calendar = java.util.Calendar.getInstance()
        calendar.add(java.util.Calendar.MONTH, -1)
        return calendar.timeInMillis
    }

    /** Unparsed / blank visit timestamps are treated as "now" so mid-flow status uses the current entry. */
    private fun parseToMillisOrNow(
        dateTime: String?,
        nowMillis: Long,
    ): Long {
        val parsed = parseToMillis(dateTime)
        return if (parsed == Long.MIN_VALUE) nowMillis else parsed
    }

    private fun parseToMillis(dateTime: String?): Long {
        if (dateTime.isNullOrBlank()) return Long.MIN_VALUE
        val trimmed = dateTime.trim()
        try {
            return OffsetDateTime.parse(trimmed).toInstant().toEpochMilli()
        } catch (_: Exception) {
        }
        try {
            return Instant.parse(trimmed).toEpochMilli()
        } catch (_: Exception) {
        }
        val patterns = listOf(
            DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
            DateUtils.DATE_FORMAT_yyyyMMddHHmmss,
            DateUtils.DATE_FORMAT_yyyyMMdd_HHmmss,
            DateUtils.DATE_FORMAT_yyyyMMdd,
            DateUtils.DATE_TIME_YYYYMMDDTHHmmssSSSZ,
        )
        for (pattern in patterns) {
            try {
                val formatter = DateTimeFormatter.ofPattern(pattern)
                return if (pattern == DateUtils.DATE_FORMAT_yyyyMMdd) {
                    LocalDate
                        .parse(trimmed, formatter)
                        .atStartOfDay(ZoneId.systemDefault())
                        .toInstant()
                        .toEpochMilli()
                } else {
                    java.time.LocalDateTime
                        .parse(trimmed, formatter)
                        .atZone(ZoneId.systemDefault())
                        .toInstant()
                        .toEpochMilli()
                }
            } catch (_: Exception) {
            }
        }
        return Long.MIN_VALUE
    }

    companion object {
        private const val HISTORY_PAGE_LIMIT = 10
    }

    fun getSymptomListByType(type: String) {
        viewModelScope.launch(dispatcherIO) {
            try {
                symptomTypeListResponse.postValue(onBoardingRepo.getSymptomListByType(type))
            } catch (_: Exception) {
                // Exception - Catch block
            }
        }
    }

    fun createNurseMedicalReview(
        context: Context,
        nurseMrRequestModel: NurseMrRequestModel,
    ) {
        if (connectivityManager.isNetworkAvailable()) {
            viewModelScope.launch(dispatcherIO) {
                nurseCreateResponse.postLoading()
                try {
                    // Confirm diagnosis is persisted separately via the confirm-diagnosis
                    // endpoint, so it is sent as null here for the backend to skip it.
                    nurseMrRequestModel.confirmDiagnosis = null
                    val response = medicalReviewRepo.createNurseMedicalReview(nurseMrRequestModel)

                    if (response.isSuccessful) {
                        val res = response.body()
                        if (res?.status == true) {
                            nurseCreateResponse.postSuccess(res.entity)
                        } else {
                            nurseCreateResponse.postError(
                                StringConverter.getErrorMessage(
                                    response.errorBody(),
                                ),
                            )
                        }
                    } else {
                        nurseCreateResponse.postError(
                            StringConverter.getErrorMessage(
                                response.errorBody(),
                            ),
                        )
                    }
                } catch (e: Exception) {
                    nurseCreateResponse.postError()
                }
            }
        } else {
            nurseCreateResponse.setError(context.getString(R.string.no_internet_error))
        }
    }

    fun fetchOUSiteList() {
        viewModelScope.launch(dispatcherIO) {
            ouSitesLiveData.postLoading()
            try {
                val ouSiteList = medicalReviewRepo.getOperatingUnitSites()
                val siteList = Resource(ResourceState.SUCCESS, ArrayList(ouSiteList))
                ouSitesLiveData.postValue(siteList)
            } catch (e: Exception) {
                ouSitesLiveData.postValue(Resource(ResourceState.ERROR))
            }
        }
    }

    fun getPatientDetailsDiagnosis(
        context: Context,
        request: PatientDetailsModel,
    ) {
        if (connectivityManager.isNetworkAvailable()) {
            viewModelScope.launch(dispatcherIO) {
                patientDetailsDiagnosisResponse.postLoading()
                try {
                    val response = medicalReviewRepo.getPatientDetails(PatientDetailRequest(patientId = patientIdString))
                    if (response.isSuccessful) {
                        val res = response.body()
                        if (res?.status == true) {
                            patientDetailsDiagnosisResponse.postSuccess(res.entity)
                        } else {
                            patientDetailsDiagnosisResponse.postError()
                        }
                    } else {
                        patientDetailsDiagnosisResponse.postError()
                    }
                } catch (e: Exception) {
                    patientDetailsDiagnosisResponse.postError()
                }
            }
        } else {
            patientDetailsDiagnosisResponse.setError(context.getString(R.string.no_internet_error))
        }
    }

    fun isNonProdEnv() = isNonProd
}
