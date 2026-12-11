package org.medtroniclabs.uhis.ui.patient.viewmodel

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.appextensions.convertToUtcDateTime
import org.medtroniclabs.uhis.appextensions.postError
import org.medtroniclabs.uhis.appextensions.postLoading
import org.medtroniclabs.uhis.appextensions.postSuccess
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.FilterEnum
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.model.FilterModel
import org.medtroniclabs.uhis.data.model.PatientDataModel
import org.medtroniclabs.uhis.data.model.PatientDetails
import org.medtroniclabs.uhis.data.model.PatientDetailsFollowUp
import org.medtroniclabs.uhis.data.model.PatientFilterByDivisionDistrictUpazila
import org.medtroniclabs.uhis.data.model.PatientListResModel
import org.medtroniclabs.uhis.data.model.RegisterCallRequest
import org.medtroniclabs.uhis.data.model.RegisterCallResponse
import org.medtroniclabs.uhis.data.model.SortModel
import org.medtroniclabs.uhis.data.model.UpdatePatientCallRegister
import org.medtroniclabs.uhis.data.ncd.PatientVisitRequest
import org.medtroniclabs.uhis.data.offlinesync.model.ProvenanceDto
import org.medtroniclabs.uhis.data.servicerecipient.PatientHistoryData
import org.medtroniclabs.uhis.data.telesupport.TCPatientDetailsResponse
import org.medtroniclabs.uhis.db.entity.ChiefDomEntity
import org.medtroniclabs.uhis.db.entity.DistrictEntity
import org.medtroniclabs.uhis.db.entity.DivisionEntity
import org.medtroniclabs.uhis.db.entity.SubVillageEntity
import org.medtroniclabs.uhis.db.entity.VillageEntity
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.formgeneration.config.DefinedParams
import org.medtroniclabs.uhis.network.ApiHelper
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.network.utils.ConnectivityManager
import org.medtroniclabs.uhis.repo.MedicalReviewRepository
import org.medtroniclabs.uhis.repo.OnBoardingRepository
import org.medtroniclabs.uhis.repo.TeleSupportCallRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import org.medtroniclabs.uhis.ui.patient.GetPatientsCount
import org.medtroniclabs.uhis.ui.patient.LIST_LIMIT
import org.medtroniclabs.uhis.ui.patient.PatientsDataSource
import org.medtroniclabs.uhis.ui.patient.UIConstants
import timber.log.Timber
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * Orders the upazilas of the Nurse's district for the "Searching in" selector: the Nurse's
 * own upazila first, then the rest of its district by name. Empty when the own upazila is unknown.
 */
internal fun orderDistrictUpazilas(
    upazilas: List<ChiefDomEntity>,
    ownUpazilaId: Long,
): List<ChiefDomEntity> {
    val own = upazilas.firstOrNull { it.id == ownUpazilaId } ?: return emptyList()
    val others = upazilas
        .filter { it.districtId == own.districtId && it.id != own.id }
        .distinctBy { it.id }
        .sortedBy { it.name }
    return listOf(own) + others
}

@HiltViewModel
class PatientListViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val apiHelper: ApiHelper,
    private val medicalReviewRepo: MedicalReviewRepository,
    private val onBoardingRepo: OnBoardingRepository,
    private val teleSupportCallRepo: TeleSupportCallRepository,
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
    private val isNonProd: Boolean,
) : BaseViewModel(dispatcherIO), GetPatientsCount {
    // Origin
    var origin = ""

    // Patient list - Grid count
    var spanCount: Int = DefinedParams.SPAN_COUNT_1

    // Total patient count
    var totalPatientCount = MutableLiveData<String>()

    // Create visit response
    val patientVisitResponse = MutableLiveData<Resource<PatientDetails>>()

    // Search keys
    var searchQRValue: String? = null
    var searchPatientId = ""

    // Patient List (or) Search
    var isBangladesh = true
    val isOfflineEnabled = false

    // Sort and Filter
    var sort: SortModel? = null
    var filter: FilterModel? = null

    /**
     * Location picked before opening Tele Support (Health Educator: upazila,
     * Tele-counselor: division + district + upazila). It is mandatory, applies to every tab and
     * is what the filter dialog's Reset goes back to. Null when the role has no mandatory location.
     */
    var teleSupportLocation: PatientFilterByDivisionDistrictUpazila? = null

    var isQRSearch = false

    var registerCallResponse = MutableLiveData<Resource<RegisterCallResponse>>()
    var getPatientRegisterResponse = MutableLiveData<Resource<RegisterCallResponse>>()
    var statusUpdateResponse = MutableLiveData<Resource<UpdatePatientCallRegister>>()
    var unionListResponse = MutableLiveData<Resource<List<VillageEntity>>>()
    var villageListResponse = MutableLiveData<Resource<List<SubVillageEntity>>>()
    var userUnionListResponse = MutableLiveData<List<Long>>()

    val divisionListLiveData = MutableLiveData<List<DivisionEntity>>()
    val districtListLiveData = MutableLiveData<List<DistrictEntity>>()
    val upazilaListLiveData = MutableLiveData<List<ChiefDomEntity>>()

    val tcPatientDetailLiveData = MutableLiveData<Resource<List<PatientHistoryData>>>()

    var name: String? = null
    var age: Long? = null
    var gender: String? = null
    var mobile: String? = null
    var callType: String? = null
    var callId: Long? = null

    /** Member of the call whose result is being submitted, from the call-register response. */
    var callPatientTrackId: Long? = null

    /**
     * Encounter of the call whose result is being submitted, from the call-register response.
     */
    var callEncounterId: String? = null

    var followUpType: String = ""

    var isCallRegistered = MutableLiveData(false)

    // Add variables for call result dialog state
    var callResultStatus: String = ""
    var reason: String? = null
    var otherReason: String? = null
    var isWillingToVisit: Boolean? = null
    var isCalled: Boolean? = null

    var selectedNavTab: String? = null
    var callStartTime: Long? = null
    var eventName: String = ""

    /** Tele Support: skip refetch on revisit after a successful load. Per-tab (fragment) VM only. */
    var hasLoadedList = false

    /**
     * Activity [listCacheVersion] this tab loaded under (per-tab VM). Stamp on each reload;
     * resume reuses the list only when this equals [listCacheVersion] and [hasLoadedList].
     */
    var loadedListVersion = -1

    /**
     * Shared Tele Support cache generation. Use only on the Activity-scoped VM (`activityVm`);
     * bump via [invalidateAllTabs] for shared changes (filter, Screened patientType clear,
     * Call Results submit). Search/sort clear only this tab's [hasLoadedList].
     */
    var listCacheVersion = 0
        private set

    /**
     * Marks every Tele Support tab's cached list stale. Call on the Activity-scoped VM only.
     */
    fun invalidateAllTabs() {
        listCacheVersion++
    }

    @Inject
    lateinit var connectivityManager: ConnectivityManager

    private val refreshTrigger = MutableSharedFlow<Int>(replay = 1)
    private var triggerCount = 0

    private var allUpazila = listOf<ChiefDomEntity>()
    private var allDistricts = listOf<DistrictEntity>()

    /**
     * Upazilas of the Nurse's district for the My Patients "Searching in" selector,
     * the Nurse's own upazila first.
     */
    val districtUpazilasLiveData = MutableLiveData<List<ChiefDomEntity>>()

    /**
     * A flag to mutate the patient visit create date based on given magnitude
     */
    var patientVisitCreateDaysMagnitude = 0

    /**
     * A dummy flag for non prod, to do call on back tracked date
     */
    var callDateDaysMagnitude = 0

    @OptIn(ExperimentalCoroutinesApi::class)
    val patientsDataSource: Flow<PagingData<PatientListResModel>> = refreshTrigger.flatMapLatest {
        Pager(
            config = PagingConfig(pageSize = LIST_LIMIT, enablePlaceholders = false),
            initialKey = null,
            pagingSourceFactory = {
                PatientsDataSource(
                    isSiteBasedSearch = isSiteBasedSearch(),
                    searchModel = PatientDataModel(
                        searchText = searchPatientId,
                        isLabtestReferred = isLabTestReferred(),
                        isMedicationPrescribed = isMedicationPrescribed(),
                        patientSort = getSortBy(),
                        patientFilter = getFilterBy(),
                        searchQRValue = searchQRValue,
                        unionId = if (origin == UIConstants.FOLLOW_UP && followUpType == DefinedParams.SCREENED) userUnionListResponse.value else null,
                    ),
                    apiHelper = apiHelper,
                    getPatientsCount = this,
                    origin = origin,
                    followUpType = if (origin == UIConstants.FOLLOW_UP) followUpType else null,
                    allUpazila = allUpazila,
                    allDistricts = allDistricts,
                    teleSupportCallRepo = teleSupportCallRepo,
                )
            },
        ).flow.cachedIn(viewModelScope)
    }

    fun refreshPatients() {
        triggerCount++
        refreshTrigger.tryEmit(triggerCount)
    }

    override fun patientsCount(count: String) {
        totalPatientCount.postValue(count)
        if (origin == UIConstants.FOLLOW_UP) {
            hasLoadedList = true
        }
    }

    private fun isSiteBasedSearch(): Boolean = origin != UIConstants.ENROLLMENT_UNIQUE_ID

    private fun isLabTestReferred(): Boolean? =
        when (origin) {
            UIConstants.INVESTIGATION -> true
            else -> null
        }

    private fun isMedicationPrescribed(): Boolean? =
        when (origin) {
            UIConstants.PRESCRIPTION_UNIQUE_ID -> true
            else -> null
        }

    private fun getSortBy(): SortModel? {
        if (isQRSearch) {
            return null
        }
        return sort ?: SortModel().apply {
            this.isCVDRisk = true
        }
    }

    private fun getFilterBy(): FilterModel? {
        if (isQRSearch) {
            return null
        }

        return if (filter != null) {
            filter
        } else {
            FilterModel(
                isDefaultPcFilter = true,
                patientStatus = when (origin) {
                    UIConstants.DISPENSE -> FilterEnum.ENROLLED.name
                    else -> FilterEnum.NOT_ENROLLED.name
                },
            )
        }
    }

    fun isPatientListRequired(): Boolean {
        val isListRequired = when (origin) {
            UIConstants.INVESTIGATION,
            UIConstants.LIFESTYLE,
            UIConstants.PSYCHOLOGICAL,
            UIConstants.FOLLOW_UP,
            -> true

            else -> false
        }
        return isListRequired
    }

    private val _dialEvent = MutableLiveData<Event<String>>()
    val dialEvent: LiveData<Event<String>> = _dialEvent

    fun triggerDial(phoneNumber: String) {
        _dialEvent.value = Event(phoneNumber)
    }

    open class Event<out T>(private val content: T) {
        private var hasBeenHandled = false

        fun getContentIfNotHandled(): T? =
            if (hasBeenHandled) {
                null
            } else {
                hasBeenHandled = true
                content
            }

        fun peekContent(): T = content
    }

    fun sortCount(): Int {
        var isSortApplied = false
        sort?.let { sort ->
            isSortApplied = sort.isRedRisk != null ||
                sort.isLatestAssessment != null ||
                sort.isLastReviewDate != null ||
                sort.isHighLowBp != null ||
                sort.isHighLowBg != null ||
                sort.isAssessmentDueDate != null ||
                sort.isScreeningDueDate != null ||
                sort.isUpdated != null ||
                sort.isCVDRisk != null ||
                sort.isDateRange != null ||
                sort.isNextReviewDate != null
        }
        return if (isSortApplied) 1 else 0
    }

    fun filterCount(): Int {
        val count = filter?.let {
            listOf(
                it.patientStatus != null,
                it.riskStatus != null,
                it.referralReason != null,
                it.dateRange != null,
                it.registrationDate != null,
                it.customRegistrationDate != null,
                it.healthCondition != null,
                it.customOption == true,
                !it.isDefaultPcFilter,
                it.villageId != null,
                it.subVillageId != null,
                it.referredSite != null,
                it.remainingAttempts != null,
                it.callStatus != null,
                it.daysSinceLastCall != null,
                it.patientType != null,
                it.divisionId != null,
                it.districtId != null,
                !it.upazilaIds.isNullOrEmpty(),
                it.cvdRisk != null,
                it.diagnosisType != null,
            ).count { item -> item }
        } ?: 0
        return count
    }

    fun getTCPatientDetails(
        ctx: Context,
        patientTrackId: Long,
        upazilaId: Long?,
        callType: String? = null,
        encounterId: String? = null,
    ) {
        viewModelScope.launch(dispatcherIO) {
            tcPatientDetailLiveData.postLoading()
            try {
                val response = medicalReviewRepo.getTCPatientRecord(
                    PatientDetailsFollowUp(
                        patientTrackId = patientTrackId,
                        callRegisterId = null,
                        type = followUpType,
                        upazilaId = upazilaId,
                    ),
                )
                if (response.isSuccessful && response.body()?.entity != null) {
                    tcPatientDetailLiveData.postSuccess(getFormattedPatientHistory(response.body()?.entity))
                    if (callType != null) {
                        patientCallRegister(
                            ctx,
                            RegisterCallRequest(
                                patientTrackId = patientTrackId,
                                callType = callType,
                                encounterId = encounterId,
                                upazilaId = upazilaId,
                            ),
                        )
                    }
                } else {
                    tcPatientDetailLiveData.postError()
                }
            } catch (e: Exception) {
                tcPatientDetailLiveData.postError(e.localizedMessage)
            }
        }
    }

    fun fetchUnionOrAccountIdList() {
        viewModelScope.launch(dispatcherIO) {
            if (CommonUtils.isHealthEducator() || CommonUtils.isTeleCounselor()) {
                allUpazila = medicalReviewRepo.getAllChiefDoms()
                allDistricts = medicalReviewRepo.getDistrictList()
                // For HE, it is not based on villages(unions) hence setting empty list
                userUnionListResponse.postValue(emptyList())
            } else {
                val chiefDomId = SecuredPreference.getLong(SecuredPreference.EnvironmentKey.DEFAULT_CHIEFDOM_ID_FOR_NURSE.name)
                val response = onBoardingRepo.getVillageList(chiefDomId)
                userUnionListResponse.postValue(response.map { it.id })
            }
        }
    }

    fun patientCallRegister(
        context: Context,
        request: RegisterCallRequest,
    ) {
        callStartTime = System.currentTimeMillis()
        viewModelScope.launch(dispatcherIO) {
            try {
                if (connectivityManager.isNetworkAvailable()) {
                    registerCallResponse.postLoading()
                    val response =
                        medicalReviewRepo.patientCallRegister(registerCallRequest = request)
                    if (response.isSuccessful) {
                        response.body()?.entity?.let {
                            registerCallResponse.postSuccess(it)
                        }
                    } else {
                        registerCallResponse.postError()
                    }
                } else {
                    registerCallResponse.postError(context.getString(R.string.no_internet_error))
                }
            } catch (_: Exception) {
                registerCallResponse.postError()
            }
        }
    }

    fun getPatientCallRegister(
        context: Context,
        upazilaId: Long?,
    ) {
        viewModelScope.launch(dispatcherIO) {
            try {
                if (connectivityManager.isNetworkAvailable()) {
                    getPatientRegisterResponse.postLoading()
                    val response = medicalReviewRepo.getPatientCallRegister(upazilaId)
                    if (response.isSuccessful) {
                        getPatientRegisterResponse.postSuccess(response.body()?.entity)
                    } else {
                        getPatientRegisterResponse.postError()
                    }
                } else {
                    getPatientRegisterResponse.postError(context.getString(R.string.no_internet_error))
                }
            } catch (_: Exception) {
                getPatientRegisterResponse.postError()
            }
        }
    }

    fun updateCallStatus(request: UpdatePatientCallRegister) {
        viewModelScope.launch(dispatcherIO) {
            try {
                if (connectivityManager.isNetworkAvailable()) {
                    statusUpdateResponse.postLoading()
                    if (isNonProdEnv()) {
                        val callDateMillis = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(callDateDaysMagnitude.toLong())
                        request.apply {
                            callDate = callDateMillis.convertToUtcDateTime()
                        }
                    }
                    val response = medicalReviewRepo.updatePatientCallRegister(request)
                    if (response.isSuccessful) {
                        response.body()?.let {
                            recordTeleSupportCall(request, it.entity?.attempts)
                            statusUpdateResponse.postSuccess()
                        } ?: kotlin.run {
                            statusUpdateResponse.postError()
                        }
                    } else {
                        statusUpdateResponse.postError()
                    }
                }
            } catch (_: Exception) {
                statusUpdateResponse.postError()
            }
        }
    }

    /**
     * Keeps the submitted call on the device when the follow-up list v2 is on, so today's call
     * shows on the list before the v2 data catches up. A failure here never fails the submit:
     * the call is already saved on the server.
     *
     * @param attempts the member's total attempts including this call, from the PUT
     * call-register response.
     */
    private suspend fun recordTeleSupportCall(
        request: UpdatePatientCallRegister,
        attempts: Int?,
    ) {
        val patientTrackId = callPatientTrackId ?: return
        if (!CommonUtils.isTeleSupportListUser() || !CommonUtils.isFollowUpListV2Enabled()) return
        try {
            teleSupportCallRepo.recordCall(request.callType.orEmpty(), patientTrackId, callEncounterId, attempts, request)
        } catch (e: Exception) {
            Timber.e(e, "Failed to store the Tele Support call locally")
        }
    }

    fun createPatientVisit(
        context: Context,
        patientRef: Long,
        memberRef: String,
        patientId: String,
        patientReference: String,
        patientVisitMagnitude: Int,
    ) {
        if (connectivityManager.isNetworkAvailable()) {
            patientVisitResponse.postLoading()
            viewModelScope.launch(dispatcherIO) {
                try {
                    var modifiedDate = System.currentTimeMillis()
                    if (isNonProdEnv()) {
                        modifiedDate = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(patientVisitMagnitude.toLong())
                    }
                    val request = PatientVisitRequest(
                        patientReference = patientReference,
                        memberReference = memberRef,
                        provenance = ProvenanceDto(modifiedDate = modifiedDate.convertToUtcDateTime()),
                    )

                    val response = medicalReviewRepo.createPatientVisit(request)
                    if (response.isSuccessful) {
                        val res = response.body()
                        if (res?.status == true && res.entity != null) {
                            patientVisitResponse.postSuccess(
                                PatientDetails(
                                    visitID = res.entity.encounterReference?.toLongOrNull() ?: 0L,
                                    initialReview = res.entity.initialReviewed ?: false,
                                    patientID = patientRef,
                                    patientIdString = patientId,
                                    encounterReference = res.entity.encounterReference,
                                    memberReference = request.memberReference,
                                    patientReference = request.patientReference,
                                ),
                            )
                        }
                    } else {
                        patientVisitResponse.postError()
                    }
                } catch (_: Exception) {
                    patientVisitResponse.postError()
                }
            }
        } else {
            patientVisitResponse.postError(context.getString(R.string.no_internet_error))
        }
    }

    fun getDivisionList() {
        SecuredPreference.getCountryId()?.let { countryId ->
            launch(dispatcherIO) {
                divisionListLiveData.postValue(medicalReviewRepo.getDivisionList(countryId))
            }
        }
    }

    fun getDistrictList(divisionId: Long) {
        launch(dispatcherIO) {
            districtListLiveData.postValue(
                medicalReviewRepo.getDistrictList().filter { it.divisionId == divisionId },
            )
        }
    }

    fun getUpazilaList(districtId: Long) {
        launch(dispatcherIO) {
            upazilaListLiveData.postValue(medicalReviewRepo.getChiefDomsByDistrictId(districtId))
        }
    }

    fun ownUpazilaId(): Long = SecuredPreference.getLong(SecuredPreference.EnvironmentKey.DEFAULT_CHIEFDOM_ID_FOR_NURSE.name)

    /**
     * The upazila sent on the call-register requests (POST, GET and PUT): the upazilaId of the
     * card the last call was started from. Kept on the activity's view model only, so it is null
     * again after the app restarts.
     */
    var callUpazilaId: Long? = null

    /**
     * The "Searching in" upazila held in [filter], else the Nurse's own.
     * Only My Patients uses the filter's upazilaIds this way.
     */
    fun selectedUpazilaId(): Long =
        filter
            ?.upazilaIds
            ?.firstOrNull()
            ?.takeIf { origin == UIConstants.MY_PATIENTS_UNIQUE_ID }
            ?: ownUpazilaId()

    /**
     * A fresh My Patients filter holding only [upazilaId] (the Nurse's own included). Every other
     * filter is dropped on an upazila change: the Filter button is hidden until the next search,
     * so a carried-over filter would apply unseen.
     */
    fun filterForUpazila(upazilaId: Long): FilterModel = FilterModel(upazilaIds = listOf(upazilaId))

    /**
     * Loads the upazilas of the Nurse's district from the local chiefdom table.
     */
    fun loadDistrictUpazilas() {
        viewModelScope.launch(dispatcherIO) {
            districtUpazilasLiveData.postValue(orderDistrictUpazilas(medicalReviewRepo.getAllChiefDoms(), ownUpazilaId()))
        }
    }

    /**
     * Health Educators have a single district, so the district step is skipped and the upazilas
     * of their district are listed directly.
     */
    fun getHealthEducatorUpazilaList() {
        launch(dispatcherIO) {
            upazilaListLiveData.postValue(medicalReviewRepo.getAllChiefDoms())
        }
    }

    fun getAllUnionList() {
        viewModelScope.launch(dispatcherIO) {
            val response = onBoardingRepo.getVillageList(selectedUpazilaId())
            unionListResponse.postValue(
                Resource(
                    ResourceState.SUCCESS,
                    response,
                ),
            )
        }
    }

    fun fetchVillageList(unionId: Long) {
        viewModelScope.launch(dispatcherIO) {
            val villages = onBoardingRepo.getSubVillageByVillageId(unionId)
            villageListResponse.postValue(
                Resource(
                    ResourceState.SUCCESS,
                    villages,
                ),
            )
        }
    }

    private fun getFormattedPatientHistory(data: TCPatientDetailsResponse?): List<PatientHistoryData> {
        val history = mutableListOf<PatientHistoryData>()

        data?.let { res ->
            res.bioData?.let {
                val items = it.getPatientHistoryDataItems()
                history.add(PatientHistoryData(title = R.string.bio_data, items = listOf(items), isPaginationRequired = false))
            }

            if (res.lastTenClinicalInformation.isNotEmpty()) {
                val items = res.lastTenClinicalInformation.map { it.getPatientHistoryDataItems(context) }.toList()
                history.add(PatientHistoryData(title = R.string.clinical_information, items = items))
            }

            if (res.lastTenCallInformation.isNotEmpty()) {
                val items = res.lastTenCallInformation.map { it.getPatientHistoryDataItems() }.toList()
                history.add(PatientHistoryData(title = R.string.call_information, items = items))
            }
        }

        return history
    }

    fun isNonProdEnv(): Boolean = isNonProd
}
