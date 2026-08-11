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
import org.medtroniclabs.uhis.appextensions.convertToUtcDateTime
import org.medtroniclabs.uhis.appextensions.postError
import org.medtroniclabs.uhis.appextensions.postLoading
import org.medtroniclabs.uhis.appextensions.postSuccess
import org.medtroniclabs.uhis.appextensions.setError
import org.medtroniclabs.uhis.common.CVDRiskCalculator
import org.medtroniclabs.uhis.common.DateUtils
import org.medtroniclabs.uhis.common.PatientStatusEvaluator
import org.medtroniclabs.uhis.common.StringConverter
import org.medtroniclabs.uhis.data.offlinesync.model.ProvenanceDto
import org.medtroniclabs.uhis.data.registration.GlucoseLog
import org.medtroniclabs.uhis.data.registration.NurseCreateResponse
import org.medtroniclabs.uhis.data.registration.NurseMrRequestModel
import org.medtroniclabs.uhis.data.registration.PatientDetailsModel
import org.medtroniclabs.uhis.data.registration.UnselectedDiagnosis
import org.medtroniclabs.uhis.db.entity.HealthFacilityEntity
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
import java.util.concurrent.TimeUnit
import javax.inject.Inject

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
    var ouSitesLiveData = MutableLiveData<Resource<ArrayList<HealthFacilityEntity>>>()
    var selectedSymptomsAndAdherenceLiveData = MutableLiveData<String>()
    var glucoseLog: GlucoseLog? = null
    var glucoseLogList: ArrayList<GlucoseLog>? = null
    var executionCount = 0
    var isConfirmDiagnosis = false
    val patientDetailsDiagnosisResponse = MutableLiveData<Resource<PatientDetailsModel>>()

    // Prior-visit BP/BG (last month) for submit-time Controlled/Uncontrolled and on-device CVD.
    // Status is not recomputed during the visit — only once in [applyPatientStatusForSubmit].
    private var historyBpReadings: List<PatientStatusEvaluator.BpReading> = emptyList()
    private var historyGlucose: List<PatientStatusEvaluator.GlucoseReading> = emptyList()
    private var clinicalHistoryLoaded = false
    val clinicalBpHistory = MutableLiveData<List<BPLogList>>()
    val clinicalGlucoseHistory = MutableLiveData<List<GlucoseLogList>>()

    /**
     * A flag to mutate the medical review date based on given magnitude
     */
    var medicalReviewDaysMagnitude = 0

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
     * Loads prior-visit BP/BG (last month) once for CVD risk and submit-time status.
     * Safe to call repeatedly; the network fetch only runs the first time.
     */
    fun loadClinicalHistoryIfNeeded(memberId: String?) {
        if (clinicalHistoryLoaded || memberId.isNullOrBlank()) return
        clinicalHistoryLoaded = true
        viewModelScope.launch(dispatcherIO) {
            try {
                coroutineScope {
                    val bpDeferred = async { fetchHistoryBp(memberId) }
                    val bgDeferred = async { fetchHistoryGlucose(memberId) }
                    historyBpReadings = bpDeferred.await()
                    historyGlucose = bgDeferred.await()
                }
            } catch (_: Exception) {
                clinicalHistoryLoaded = false
            }
        }
    }

    /**
     * Computes Controlled / Uncontrolled once at create submit, stamps the create payload, and
     * updates in-memory [PatientDetailsModel.ncdStatus] so Summary can reuse the same value.
     */
    fun applyPatientStatusForSubmit() {
        val ncdStatus = when (evaluateControlStatus()) {
            PatientStatusEvaluator.ControlStatus.CONTROLLED -> DefinedParams.CONTROLLED
            PatientStatusEvaluator.ControlStatus.UNCONTROLLED -> DefinedParams.UN_CONTROLLED
        }
        nurseMrRequestModel.patientStatus = ncdStatus
        patientDetailsValue?.ncdStatus = ncdStatus
    }

    private fun evaluateControlStatus(): PatientStatusEvaluator.ControlStatus {
        val nowMillis = System.currentTimeMillis()
        val visitBp = nurseMrRequestModel.bpLog?.let {
            PatientStatusEvaluator.BpReading(
                systolic = it.avgSystolic,
                diastolic = it.avgDiastolic,
                takenOnMillis = parseToMillisOrNow(it.bpTakenOn, nowMillis),
            )
        }
        val bpReadings = PatientStatusEvaluator.dedupeBp(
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
        val glucoseReadings = PatientStatusEvaluator.dedupeGlucose(visitGlucose + historyGlucose)

        val existingSymptoms = patientDetailsValue
            ?.symptoms
            ?.filter { it.isNotBlank() }
            ?.toSet()
            .orEmpty()
        // Null means the symptoms step was not captured this visit (skip).
        val visitSymptoms = nurseMrRequestModel.symptomsLog
            ?.symptoms
            ?.mapNotNull { it.name?.takeIf(String::isNotBlank) }

        return PatientStatusEvaluator.evaluate(
            bpReadings = bpReadings,
            glucoseReadings = glucoseReadings,
            existingSymptoms = existingSymptoms,
            visitSymptoms = visitSymptoms,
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
                    attachCvdRiskForNewReading(nurseMrRequestModel)
                    if (isNonProdEnv()) {
                        nurseMrRequestModel.provenance = ProvenanceDto(
                            modifiedDate = (System.currentTimeMillis() + TimeUnit.DAYS.toMillis(medicalReviewDaysMagnitude.toLong())).convertToUtcDateTime(),
                        )
                    }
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

    /**
     * Computes the CVD risk from the new BP reading entered this visit averaged together with
     * prior-visit readings (same averaging approach as [NurseBioDataViewModel.computeCvdRiskIfNeeded]),
     * and stamps it onto [NurseMrRequestModel] so the create payload carries an up-to-date score.
     */
    private suspend fun attachCvdRiskForNewReading(request: NurseMrRequestModel) {
        val newSystolic = request.bpLog?.avgSystolic
        val systolicReadings = buildList {
            if (newSystolic != null) add(newSystolic)
            addAll(historyBpReadings.mapNotNull { it.systolic })
        }
        if (systolicReadings.isEmpty()) return
        val avgSystolic = systolicReadings.average().toInt()
        val riskList = medicalReviewRepo.loadRiskClassificationModels()
        if (riskList.isEmpty()) return
        CVDRiskCalculator
            .calculateCVDRiskScore(
                list = riskList,
                age = patientDetailsValue?.age,
                gender = patientDetailsValue?.gender,
                bmiValue = patientDetailsValue?.bmi,
                avgSystolic = avgSystolic,
                isSmoker = patientDetailsValue?.isRegularSmoker == true,
            )?.let { result ->
                request.cvdRiskLevel = result.level
                request.cvdRiskScore = result.score
            }
    }

    fun fetchOUSiteList() {
        viewModelScope.launch(dispatcherIO) {
            ouSitesLiveData.postLoading()
            try {
                val villageId = patientDetailsValue?.villageId
                val communityClinics = medicalReviewRepo
                    .getCommunityClinicFacilities()
                    .filter { facility ->
                        villageId != null && facility.linkedVillageIds?.contains(villageId) == true
                    }
                val siteList = Resource(ResourceState.SUCCESS, ArrayList(communityClinics))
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
