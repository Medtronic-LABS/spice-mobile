package org.medtroniclabs.uhis.ui.assessment.viewmodel

import android.content.Context
import android.location.Location
import android.text.SpannableStringBuilder
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.text.color
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.appextensions.postLoading
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DateUtils
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.common.SpiceLocationManager
import org.medtroniclabs.uhis.common.StringConverter
import org.medtroniclabs.uhis.data.model.RecommendedDosageListModel
import org.medtroniclabs.uhis.data.model.SymptomModel
import org.medtroniclabs.uhis.db.entity.AssessmentEntity
import org.medtroniclabs.uhis.db.entity.ChildVisitDetail
import org.medtroniclabs.uhis.db.entity.MemberAssessmentHistoryEntity
import org.medtroniclabs.uhis.db.entity.MemberClinicalEntity
import org.medtroniclabs.uhis.db.entity.PregnancyDetail
import org.medtroniclabs.uhis.db.entity.RiskClassificationModel
import org.medtroniclabs.uhis.db.entity.SignsAndSymptomsEntity
import org.medtroniclabs.uhis.db.local.PregnancyDetailRebuilder
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.formgeneration.FormGenerator
import org.medtroniclabs.uhis.formgeneration.config.ViewType
import org.medtroniclabs.uhis.formgeneration.model.BPModel
import org.medtroniclabs.uhis.formgeneration.model.FormLayout
import org.medtroniclabs.uhis.formgeneration.model.FormResponse
import org.medtroniclabs.uhis.mappingkey.HouseHoldRegistration
import org.medtroniclabs.uhis.mappingkey.HouseHoldRegistration.SHASTHYA_KORMI_ID
import org.medtroniclabs.uhis.mappingkey.HouseHoldRegistration.SHASTHYA_SHEBIKA_ID
import org.medtroniclabs.uhis.mappingkey.MemberRegistration
import org.medtroniclabs.uhis.mappingkey.Screening
import org.medtroniclabs.uhis.mappingkey.Screening.BMI_CATEGORY
import org.medtroniclabs.uhis.model.assessment.AssessmentMemberDetails
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.repo.AssessmentRepository
import org.medtroniclabs.uhis.repo.HouseholdMemberRepository
import org.medtroniclabs.uhis.repo.MetaRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.MenuConstants.CATARACT_MENU_ID
import org.medtroniclabs.uhis.ui.MenuConstants.EYE_CARE_MENU_ID
import org.medtroniclabs.uhis.ui.MenuConstants.NCD_MENU_ID
import org.medtroniclabs.uhis.ui.MenuConstants.OTHER_SERVICES
import org.medtroniclabs.uhis.ui.MenuConstants.PNC_MOTHER
import org.medtroniclabs.uhis.ui.MenuConstants.PREGNANCY_OUTCOME
import org.medtroniclabs.uhis.ui.MenuConstants.PREGNANT_WOMEN_PROFILE
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.BIO_METRICS
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.BP_LOG
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.BP_LOG_DETAILS
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.EYE_CARE
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.EYE_DISEASE
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.EYE_DISEASE_
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.EYE_TEST_OUTCOME
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.EYE_TEST_OUTCOMES
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.FamilyPlanning
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.FamilyPlanningDetails
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.GLUCOSE_LOG
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.HISTORY_OF_OTHER_DISEASES_
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.IS_BEFORE_DIABETES_DIAGNOSIS
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.IS_BEFORE_HTN_DIAGNOSIS
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.IsClinicTaken
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.OPERATION_NAME_
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.REASON_
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.REFERRAL_FACILITY_TYPE
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.REFERRED_SITE
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.ncd
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.signsAndSymptoms
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.symptoms
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.symptomsDTO
import org.medtroniclabs.uhis.ui.assessment.OtherServices
import org.medtroniclabs.uhis.ui.assessment.referrallogic.ReferralResultGenerator
import org.medtroniclabs.uhis.ui.assessment.referrallogic.utils.ReferralReasons
import org.medtroniclabs.uhis.ui.assessment.referrallogic.utils.ReferralStatus
import org.medtroniclabs.uhis.ui.assessment.rmnch.PregnancyCohortRules
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH.ANC
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH.PNC
import org.medtroniclabs.uhis.ui.assessment.statuslogic.AssessmentStatusGenerator
import org.medtroniclabs.uhis.ui.assessment.utils.AssessmentObservationUtils
import org.medtroniclabs.uhis.ui.assessment.utils.AssessmentUtil
import java.lang.reflect.Type
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

@HiltViewModel
class AssessmentViewModel @Inject constructor(
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
    private var memberRegistrationRepository: HouseholdMemberRepository,
    private var assessmentRepository: AssessmentRepository,
    private val metaRepository: MetaRepository,
    private val isNonProd: Boolean,
) : BaseViewModel(dispatcherIO) {
    var selectedHouseholdMemberId = -1L
    var memberFhirId: String? = null
    var selectedHouseholdId = -1L
    var entryPoint: String? = null
    var followUpId: Long? = null
    val assessmentSaveLiveData = MutableLiveData<Resource<Pair<List<FormLayout>?, AssessmentEntity>>>()
    private val assessmentSaveStarted = AtomicBoolean(false)
    val assessmentHistoryResultLiveData = MutableLiveData<Resource<MemberAssessmentHistoryEntity>>()
    val assessmentStringLiveData = MutableLiveData<String?>()
    val assessmentUpdateLiveData = MutableLiveData<Resource<String>>()
    val memberDetailsLiveData = MutableLiveData<Resource<AssessmentMemberDetails>>()
    var menuId: String? = null
    var workflowName: String? = null
    var symptomTypeListResponse = MutableLiveData<List<SignsAndSymptomsEntity>>()
    var symptomListResponse = MutableLiveData<List<SignsAndSymptomsEntity>>()
    var otherAssessmentDetails = HashMap<String, Any>()
    val formLayoutsLiveData = MutableLiveData<Resource<FormResponse>>()
    val summaryFormLayoutsLiveData = MutableLiveData<Resource<FormResponse>>()
    val nearestFacilityLiveData = MutableLiveData<Resource<ArrayList<Map<String, Any>>>>()
    var referralStatus: String? = null
    var isFollowupVisit: Boolean = false
    var lastLocation: Location? = null
    val memberClinicalLiveData = MutableLiveData<MemberClinicalEntity?>()
    var dosageListModel: ArrayList<RecommendedDosageListModel>? = null
    var instructionId: String? = null
    val treatmentDays = HashMap<String, Int>()
    var referralReason: ArrayList<String>? = null

    /**
     * SS id to stamp on the assessment/history being saved.
     *
     * For FO/PO, this is read in [getAssessmentDetails] from the submitted form's
     * `generalInformation`. For SK, the form never shows SK/SS fields at all, so [saveAssessment]
     * overrides this with the member's own resolved SS id instead
     * (`AssessmentMemberDetails.shasthyaShebikaId`). CHCP has no SS concept, so it stays null there.
     */
    var shasthyaShebikaId: String? = null
    var selectedMemberDob: String? = null
    var selectedSymptoms = MutableLiveData<List<SymptomModel>>()
    var ageInMonth = MutableLiveData<String>()
    var formRenderedLiveData = MutableLiveData<Boolean>()

    /**
     * Flag related to whether given lmp date
     * during pregnancy registration is too early to access
     */
    var isPregnancyTooEarlyToAccess: Boolean = true

    /**
     * Live data storing pregnancy details
     */
    val pregnancyDetailLiveData = MutableLiveData<PregnancyDetail?>()

    /**
     * Live data storing childhood visit details (visit count, congenital defect flag) - split out
     * from [PregnancyDetail] since a childhood visit has no pregnancy-episode semantics of its own.
     */
    val childVisitDetailLiveData = MutableLiveData<ChildVisitDetail?>()

    /**
     * Latest assessment based on menu/workflow
     */
    var previousAssessment: MemberAssessmentHistoryEntity? = null
        private set

    /**
     * A dummy flag for non prod, to do assessment on back tracked date
     */
    private val _assessmentDaysMagnitude = MutableLiveData(0)
    val assessmentDaysMagnitudeLiveData: LiveData<Int> = _assessmentDaysMagnitude
    var assessmentDaysMagnitude: Int
        get() = _assessmentDaysMagnitude.value ?: 0
        set(value) {
            _assessmentDaysMagnitude.value = value
        }

    /**
     * Hour/minute companions to [assessmentDaysMagnitude], for finer-grained backdating of the
     * assessment's recorded time (e.g. testing the NCD 2-hour service gap). Non-prod only.
     */
    var assessmentHoursMagnitude: Int = 0
    var assessmentMinutesMagnitude: Int = 0
    var eventName: String = ""

    init {
        SecuredPreference.getFollowUpCriteria()?.let { followUpCriteria ->
            treatmentDays[ReferralReasons.Pneumonia.name] = followUpCriteria.pneumonia
            treatmentDays[ReferralReasons.Diarrhoea.name] = followUpCriteria.diarrhea
            treatmentDays[ReferralReasons.MUAC.name] = followUpCriteria.muac
            treatmentDays[ReferralReasons.Malaria.name] = followUpCriteria.malaria
        }
    }

    fun getMemberDetailsById() {
        if (selectedHouseholdMemberId == -1L) {
            return
        }
        viewModelScope.launch(dispatcherIO) {
            metaRepository.ensureWorkflowRegistry()
            memberDetailsLiveData.postLoading()
            memberDetailsLiveData.postValue(
                memberRegistrationRepository.getAssessmentMemberDetails(
                    selectedHouseholdMemberId,
                ),
            )
        }
    }

    fun saveAssessment(
        serverData: List<FormLayout>?,
        assessmentMap: HashMap<String, Any>,
        referralResult: Pair<String?, ArrayList<String>>?,
        menuId: String?,
    ) {
        // Claim the form save before launching work so rapid Submit callbacks share one attempt.
        if (!assessmentSaveStarted.compareAndSet(false, true)) {
            return
        }

        // Save the displayed version even if a config refresh has replaced the cached form.
        val displayedFormVersion = formLayoutsLiveData.value?.data?.version

        viewModelScope.launch(dispatcherIO) {
            var assessmentPersisted = false
            try {
                metaRepository.ensureWorkflowRegistry()
                val memberDetails = memberDetailsLiveData.value?.data
                if (memberDetails == null) {
                    assessmentSaveStarted.set(false)
                    assessmentSaveLiveData.postValue(Resource(state = ResourceState.ERROR))
                    return@launch
                }

                if (menuId == PNC_MOTHER) {
                    // Update Mother member details to NotSynced for PNC Flow
                    memberRegistrationRepository.changeMemberDetailsToNotSynced(memberDetails.id)
                    updatePregnantStatus(memberDetails.id, false)
                }

                referralStatus = referralResult?.first
                val status = AssessmentStatusGenerator.evaluateStatus(assessmentMap, memberDetails, referralResult)
                val assessmentDetail =
                    getAssessmentDetails(serverData, assessmentMap as HashMap<Any, Any>)
                assessmentStringLiveData.postValue(assessmentDetail.first)
                referralReason = referralResult?.second
                val otherDetails = calculateOtherDetails(assessmentMap, referralStatus, menuId)
                // For SK, since we are not showing SS selection during assessment,
                // taking the latest ss based on households sub-village else members sub-village.
                if (CommonUtils.isSk()) {
                    shasthyaShebikaId = memberDetails.shasthyaShebikaId
                }
                val assessmentResult = assessmentRepository.saveAssessment(
                    assessmentDetail.second,
                    memberDetails,
                    menuId,
                    referralResult,
                    otherDetails,
                    followUpId = followUpId,
                    status = status,
                    assessmentDaysMagnitude,
                    assessmentHoursMagnitude,
                    assessmentMinutesMagnitude,
                    shasthyaShebikaId = shasthyaShebikaId,
                    version = displayedFormVersion,
                )
                // Once the row exists, a later history or side-effect error must not allow a second insert.
                assessmentPersisted = assessmentResult.isSuccess()

                if (menuId == PREGNANCY_OUTCOME &&
                    assessmentResult.isSuccess()
                ) {
                    handlePregnancyOutcomeSideEffects(memberDetails, assessmentMap)
                }

                assessmentResult.data?.let {
                    val serviceProvider = getServiceProviderInfo()
                    val resolvedPregnancyEpisodeId = resolvePregnancyEpisodeId(menuId, memberDetails.id, assessmentMap)
                    val history = MemberAssessmentHistoryEntity(
                        memberFhirId = memberDetails.memberId,
                        memberId = memberDetails.id,
                        visitDate = DateUtils.formatDate(
                            it.createdAt,
                        ),
                        serviceProvided = menuId?.uppercase(Locale.ENGLISH),
                        customStatus = status,
                        latestVisit = true,
                        referralStatus = referralStatus,
                        referralFacilityType = resolveReferralFacilityType(referralStatus, assessmentMap, menuId),
                        referralReason = referralReason?.joinToString(),
                        nextFollowUpDate = getNextFollowUpDate(otherDetails),
                        serviceProvidedByName = serviceProvider.first,
                        serviceProvidedByRole = serviceProvider.second,
                        practitionerId = SecuredPreference.getUserFhirId(),
                        observations = AssessmentObservationUtils.buildMemberAssessmentObservations(assessmentMap, menuId, resolvedPregnancyEpisodeId),
                        shasthyaShebikaId = shasthyaShebikaId,
                        localAssessmentId = it.id,
                    )
                    assessmentHistoryResultLiveData.postValue(assessmentRepository.saveAssessmentHistory(history))
                }

                assessmentSaveLiveData.postValue(
                    when (assessmentResult.state) {
                        ResourceState.ERROR -> Resource(state = ResourceState.ERROR)
                        ResourceState.LOADING -> Resource(state = ResourceState.LOADING)
                        ResourceState.SUCCESS -> Resource(state = assessmentResult.state, data = Pair(serverData, assessmentResult.data!!))
                    },
                )
                if (!assessmentPersisted) {
                    assessmentSaveStarted.set(false)
                }
            } catch (e: Exception) {
                if (!assessmentPersisted) {
                    assessmentSaveStarted.set(false)
                }
                assessmentSaveLiveData.postValue(Resource(state = ResourceState.ERROR))
            }
        }
    }

    private fun getNextFollowUpDate(otherDetail: HashMap<String, Any>?): String? {
        if (otherDetail != null && otherDetail.containsKey(AssessmentDefinedParams.NextFollowupDate)) {
            return otherDetail[AssessmentDefinedParams.NextFollowupDate] as String
        }
        return null
    }

    /**
     * Handles the non-PregnancyDetail side effects of a pregnancy outcome assessment: marking the
     * mother deceased when a maternal death was recorded, and creating household members for live
     * newborns. `PregnancyDetail` itself is no longer written here - it's rebuilt automatically
     * from `MemberAssessmentHistoryEntity` once this assessment's history row is saved (see
     * `docs/pregnancyinfo-local-rebuild-approach.md`).
     */
    suspend fun handlePregnancyOutcomeSideEffects(
        details: AssessmentMemberDetails,
        assessmentMap: HashMap<String, Any>,
    ) {
        val pregnancyOutcomeMap = assessmentMap[PREGNANCY_OUTCOME] as? Map<String, Any?>
            ?: return

        // Check if timeOfDeath has any value and update member status
        val maternalDeath = pregnancyOutcomeMap[AssessmentDefinedParams.MATERNAL_DEATH] as? Map<String, Any?>
        val timeOfDeath = maternalDeath?.get(AssessmentDefinedParams.TIME_OF_DEATH)
        val hasTimeOfDeath = when (timeOfDeath) {
            is String -> {
                timeOfDeath.isNotBlank() && timeOfDeath != DefinedParams.DEFAULT_ID
            }

            is Map<*, *> -> {
                val timeOfDeathId = timeOfDeath[DefinedParams.ID]?.toString()
                !timeOfDeathId.isNullOrBlank() && timeOfDeathId != DefinedParams.DEFAULT_ID
            }

            else -> {
                false
            }
        }

        // Update member status to inactive if timeOfDeath exists
        if (hasTimeOfDeath) {
            memberRegistrationRepository.updateMemberDeceasedStatus(details.id, false)
        }

        // Create household members for live babies
        val deliveryOutcomes = pregnancyOutcomeMap[AssessmentDefinedParams.ID_DELIVERY_OUTCOMES] as? Map<String, Any?>
        val dateOfDelivery = deliveryOutcomes?.get("dateOfDelivery") as? String
        val newbornDetailsList = AssessmentUtil.findNewbornDetailsFromMap(pregnancyOutcomeMap)
        val motherMember = memberRegistrationRepository.getMemberDetails(details.id)
        val isExternalMother = details.householdLocalId <= 0L

        if (newbornDetailsList != null && !dateOfDelivery.isNullOrBlank()) {
            newbornDetailsList.forEach { babyData ->
                if (babyData is Map<*, *>) {
                    val isBabyAlive = babyData[AssessmentDefinedParams.IS_BABY_ALIVE]?.toString()
                    // Only create members for live babies
                    if (isBabyAlive.equals(DefinedParams.YES_SMALL, ignoreCase = true)) {
                        val babyMap = HashMap<String, Any>()
                        // The fragment has already validated and stored the editable name in newbornDetails.
                        babyMap[MemberRegistration.NAME] =
                            babyData[AssessmentDefinedParams.BABY_NAME]?.toString()?.trim().orEmpty()
                        babyMap[MemberRegistration.DATE_OF_BIRTH] = dateOfDelivery
                        babyMap[MemberRegistration.GENDER] = babyData["sex"]?.toString() ?: ""
                        babyMap[MemberRegistration.IS_HOUSEHOLD_HEAD] = false
                        babyMap[MemberRegistration.ID_GUARDIAN] = details.id

                        // For external mothers, carry location from mother member itself.
                        if (isExternalMother) {
                            motherMember.villageId?.let { babyMap[HouseHoldRegistration.VILLAGE_ID] = it }
                            motherMember.shasthyaShebikaId?.let { babyMap[HouseHoldRegistration.SHASTHYA_SHEBIKA_ID] = it }
                            motherMember.subVillageId?.let { babyMap[HouseHoldRegistration.SUB_VILLAGE_ID] = it }
                        }

                        memberRegistrationRepository.registerMember(
                            map = babyMap,
                            householdId = if (isExternalMother) null else details.householdLocalId,
                            parentReferenceId = details.id,
                            location = lastLocation,
                        )
                    }
                }
            }
        }
    }

    private fun calculateOtherDetails(
        assessmentMap: HashMap<String, Any>,
        referralStatus: String?,
        menuId: String?,
    ): HashMap<String, Any>? {
        val otherDetails = HashMap<String, Any>()

        if (referralStatus != null && referralStatus == ReferralStatus.Referred.name) {
            // Add referralFacilityType to otherDetails if it does NOT exist in otherAssessmentDetails
            if (!otherAssessmentDetails.containsKey(REFERRAL_FACILITY_TYPE)) {
                otherDetails[REFERRAL_FACILITY_TYPE] =
                    SecuredPreference.getString(SecuredPreference.EnvironmentKey.DEFAULT_SITE_ID.name)
                        ?: "-1"
            }
            // Remove referredSiteId from otherDetails
            otherDetails.remove(AssessmentDefinedParams.ReferredPHUSiteID)
        } else if (referralStatus != null && referralStatus == ReferralStatus.OnTreatment.name) {
            otherDetails[AssessmentDefinedParams.NextFollowupDate] =
                DateUtils.convertDateTimeToDate(
                    DateUtils.getDateAfterDays(
                        referralReason
                            ?.mapNotNull { treatmentDays[it] }
                            ?.minOrNull() ?: 3,
                    ),
                    DateUtils.DATE_ddMMyyyy,
                    DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                    inUTC = true,
                )
            // Add referralFacilityType to otherDetails if it does NOT exist in otherAssessmentDetails
            if (!otherAssessmentDetails.containsKey(REFERRAL_FACILITY_TYPE)) {
                otherDetails[REFERRAL_FACILITY_TYPE] =
                    otherDetails[AssessmentDefinedParams.ReferredPHUSiteID]
                        ?: "-1"
            }
            // Remove referredSiteId from otherDetails
            otherDetails.remove(AssessmentDefinedParams.ReferredPHUSiteID)
        }

        if (menuId == MenuConstants.NCD_MENU_ID && otherDetails.isNotEmpty()) {
            if (referralStatus == ReferralStatus.Referred.name) {
                val ncdAsst = assessmentMap[ncd] as HashMap<String, Any>
                val facilityType = ncdAsst[REFERRAL_FACILITY_TYPE] as String
                otherDetails[REFERRAL_FACILITY_TYPE] = facilityType

                otherDetails[AssessmentDefinedParams.NextFollowupDate] =
                    DateUtils.convertDateTimeToDate(
                        DateUtils.getDateAfterDays(5),
                        DateUtils.DATE_ddMMyyyy,
                        DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                        inUTC = true,
                    )
            }
        }

        if (menuId == MenuConstants.CATARACT_MENU_ID && otherDetails.isNotEmpty()) {
            if (referralStatus == ReferralStatus.Referred.name) {
                val catAsst = assessmentMap[CATARACT_MENU_ID] as HashMap<String, Any>

                val ncdAsst = catAsst[ncd] as HashMap<String, Any>
                val facilityType = ncdAsst[REFERRAL_FACILITY_TYPE] as String
                otherDetails[REFERRAL_FACILITY_TYPE] = facilityType

                otherDetails[AssessmentDefinedParams.NextFollowupDate] =
                    DateUtils.convertDateTimeToDate(
                        DateUtils.getDateAfterDays(5),
                        DateUtils.DATE_ddMMyyyy,
                        DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                        inUTC = true,
                    )
            }
        }

        if (menuId == EYE_CARE_MENU_ID) {
            otherDetails[REFERRED_SITE] = SecuredPreference.getOrganizationFhirId()
        }

        if (menuId == RMNCH.CHILD_MENU.uppercase(Locale.getDefault())) {
            memberDetailsLiveData.value?.data?.dateOfBirth?.let {
                DateUtils.calculateAgeInMonths(it)?.let { pair ->
                    RMNCH
                        .calculateNextChildHoodVisitDate(
                            age = pair.first,
                            birthDate = pair.second,
                        )?.let { visitDate ->
                            otherDetails[AssessmentDefinedParams.NextFollowupDate] =
                                DateUtils.convertDateTimeToDate(
                                    DateUtils.getDateStringFromDate(
                                        visitDate,
                                        DateUtils.DATE_ddMMyyyy,
                                    ),
                                    DateUtils.DATE_ddMMyyyy,
                                    DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                                )
                        }
                }
            }
        }
        return if (otherDetails.isEmpty()) null else otherDetails
    }

    private fun getAssessmentDetails(
        serverData: List<FormLayout>?,
        map: HashMap<Any, Any>,
    ): Pair<String, String> {
        val assessmentDetail = StringConverter.convertGivenMapToString(map) ?: ""
        modifyDialogCheckboxValues(map, serverData)

        // Request modification for syncing NCD Symptoms to Backend
        if (map.containsKey(ncd)) {
            val ncdMap = map[ncd] as HashMap<Any, Any>
            (ncdMap[AssessmentDefinedParams.GENERAL_INFORMATION] as? HashMap<Any, Any>)?.let { generalInformation ->
                shasthyaShebikaId = generalInformation[SHASTHYA_SHEBIKA_ID]?.toString()
            }

            if (ncdMap.containsKey(signsAndSymptoms)) {
                val signsAndSymptom = ncdMap[signsAndSymptoms] as HashMap<Any, Any>
                signsAndSymptom[symptomsDTO]?.let {
                    signsAndSymptom[symptoms] = it
                }
                signsAndSymptom.remove(symptomsDTO)
            }

            if (ncdMap.containsKey(BMI_CATEGORY)) {
                ncdMap.remove(BMI_CATEGORY)
            }

            if (ncdMap.containsKey(BP_LOG)) {
                updateBPLogs(ncdMap[BP_LOG] as HashMap<Any, Any>)
            }
            // Request modification for syncing EyeCare Symptoms to Backend
            if (ncdMap.containsKey(EYE_CARE)) {
                val eyeCareMap = ncdMap[EYE_CARE] as HashMap<Any, Any>
                if (eyeCareMap.containsKey(EYE_TEST_OUTCOME)) {
                    val eyeTestOutCome = eyeCareMap[EYE_TEST_OUTCOME] as String
                    eyeCareMap[EYE_TEST_OUTCOMES] = listOf(eyeTestOutCome)
                    eyeCareMap.remove(EYE_TEST_OUTCOME)
                }
            }
        }

        // Eye care: transform eyeTestOutcome only; keep generalInformation (camp_type) under eye_care.
        if (map.containsKey(EYE_CARE_MENU_ID)) {
            val eyeCareMainMap = map[EYE_CARE_MENU_ID] as HashMap<Any, Any>
            (eyeCareMainMap[AssessmentDefinedParams.GENERAL_INFORMATION] as? HashMap<Any, Any>)?.let { generalInformation ->
                shasthyaShebikaId = generalInformation[SHASTHYA_SHEBIKA_ID]?.toString()
            }

            val eyeCareMap = eyeCareMainMap[EYE_CARE] as? HashMap<Any, Any>
            if (eyeCareMap != null && eyeCareMap.containsKey(EYE_TEST_OUTCOME)) {
                val eyeTestOutCome = eyeCareMap[EYE_TEST_OUTCOME] as String
                eyeCareMap[EYE_TEST_OUTCOMES] = listOf(eyeTestOutCome)
                eyeCareMap.remove(EYE_TEST_OUTCOME)
            }
        }

        // Request modification for Family Planning
        if (map.containsKey(MenuConstants.FP_MENU_ID.lowercase())) {
            val familyPlanning = (map[MenuConstants.FP_MENU_ID] as? Map<String, Any>)
            if (familyPlanning != null && familyPlanning.containsKey(FamilyPlanningDetails)) {
                val result = familyPlanning[FamilyPlanningDetails] as? HashMap<String, Any>
                result?.let {
                    map.remove(MenuConstants.FP_MENU_ID)
                    map[FamilyPlanning] = it
                }
            }
        }

        if (map.containsKey(CATARACT_MENU_ID)) {
            val cataract = map[CATARACT_MENU_ID] as HashMap<Any, Any>

            (cataract[AssessmentDefinedParams.GENERAL_INFORMATION] as? HashMap<Any, Any>)?.let { generalInformation ->
                shasthyaShebikaId = generalInformation[SHASTHYA_SHEBIKA_ID]?.toString()
            }

            cataract.remove(HISTORY_OF_OTHER_DISEASES_)
            cataract.remove(OPERATION_NAME_)
            cataract.remove(EYE_DISEASE_)
            cataract.remove(REASON_)

            if (cataract.containsKey(CATARACT_MENU_ID)) {
                val subCataract = cataract[CATARACT_MENU_ID] as HashMap<Any, Any>
                val eyeDiseases = subCataract[EYE_DISEASE] as Any
                subCataract[EYE_TEST_OUTCOMES] = eyeDiseases

                subCataract.remove(EYE_DISEASE)
            }

            val bioMetrics = cataract[BIO_METRICS] as? HashMap<*, *>
            val bmiCategory = cataract[BMI_CATEGORY] as? String
            val glucoseLog = cataract[GLUCOSE_LOG] as? HashMap<Any, Any>
            val bpLog = cataract[BP_LOG] as? HashMap<Any, Any>
            val referralFacilityType = cataract[REFERRAL_FACILITY_TYPE] as? String

            val cvdScore = cataract[DefinedParams.CVD_RISK_SCORE] as? Int
            val cvdLevel = cataract[DefinedParams.CVD_RISK_LEVEL] as? String
            val cvdScoreDisplay = cataract[DefinedParams.CVD_RISK_SCORE_DISPLAY] as? String

            if (bioMetrics != null ||
                bmiCategory != null ||
                glucoseLog != null ||
                bpLog != null ||
                referralFacilityType != null ||
                cvdScore != null ||
                cvdLevel != null ||
                cvdScoreDisplay != null
            ) {
                val ncdMap = mutableMapOf<String, Any>()

                bioMetrics?.let {
                    ncdMap[BIO_METRICS] = it
                }

                bmiCategory?.let {
                    ncdMap[BMI_CATEGORY] = it
                }

                glucoseLog?.let { bg ->
                    (bg[IS_BEFORE_DIABETES_DIAGNOSIS] as? String)?.let {
                        bg[IS_BEFORE_DIABETES_DIAGNOSIS] = getFlagTypeValue(it)
                    }

                    ncdMap[GLUCOSE_LOG] = bg
                }

                bpLog?.let { bp ->
                    updateBPLogs(bp)

                    (bp[IS_BEFORE_HTN_DIAGNOSIS] as? String)?.let {
                        bp[IS_BEFORE_HTN_DIAGNOSIS] = getFlagTypeValue(it)
                    }

                    ncdMap[BP_LOG] = bp
                }

                referralFacilityType?.let {
                    ncdMap[REFERRAL_FACILITY_TYPE] = it
                }

                cvdScore?.let {
                    ncdMap[DefinedParams.CVD_RISK_SCORE] = it
                }

                cvdLevel?.let {
                    ncdMap[DefinedParams.CVD_RISK_LEVEL] = it
                }

                cvdScoreDisplay?.let {
                    ncdMap[DefinedParams.CVD_RISK_SCORE_DISPLAY] = it
                }

                cataract[NCD_MENU_ID] = ncdMap
            }
            cataract.remove(BIO_METRICS)
            cataract.remove(BMI_CATEGORY)
            cataract.remove(GLUCOSE_LOG)
            cataract.remove(BP_LOG)
            cataract.remove(REFERRAL_FACILITY_TYPE)
            cataract.remove(DefinedParams.CVD_RISK_SCORE)
            cataract.remove(DefinedParams.CVD_RISK_LEVEL)
            cataract.remove(DefinedParams.CVD_RISK_SCORE_DISPLAY)
        }

        val assessmentDetailBE = StringConverter.convertGivenMapToString(map) ?: ""
        return Pair(assessmentDetail, assessmentDetailBE)
    }

    private fun getFlagTypeValue(value: Any): Boolean =
        when (value) {
            is String -> value == DefinedParams.YES
            is Boolean -> value
            else -> false
        }

    fun updateOtherAssessmentDetails() {
        viewModelScope.launch(dispatcherIO) {
            if (otherAssessmentDetails.containsKey(IsClinicTaken)) {
                val isTakenToClinical = otherAssessmentDetails[IsClinicTaken] as String
                otherAssessmentDetails[IsClinicTaken] = (isTakenToClinical == "Yes")
            }
            if (!otherAssessmentDetails.containsKey(REFERRAL_FACILITY_TYPE)) {
                otherAssessmentDetails[REFERRAL_FACILITY_TYPE] =
                    otherAssessmentDetails[AssessmentDefinedParams.ReferredPHUSiteID]
                        ?: "-1"
                otherAssessmentDetails.remove(AssessmentDefinedParams.ReferredPHUSiteID)
            }

            assessmentUpdateLiveData.postValue(
                assessmentRepository.updateOtherAssessmentDetails(
                    assessmentSaveLiveData.value?.data?.second,
                    otherAssessmentDetails,
                    lastLocation,
                ),
            )
            (otherAssessmentDetails[AssessmentDefinedParams.NextFollowupDate] as? String)?.let {
                assessmentRepository.updateAssessmentHistory(
                    assessmentHistoryResultLiveData.value?.data,
                    it,
                )
            }
        }
    }

    /**
     * Local id of the assessment currently held in [assessmentSaveLiveData], if any.
     */
    private fun currentAssessmentId(): Long? =
        assessmentSaveLiveData.value
            ?.data
            ?.second
            ?.id

    /**
     * Promotes the just-saved assessment out of the Draft sync status. Called when the user
     * abandons the "other details" step via back/home navigation instead of submitting it.
     */
    fun markCurrentAssessmentReadyToSync() {
        viewModelScope.launch(dispatcherIO) {
            assessmentRepository.markAssessmentReadyToSync(currentAssessmentId())
        }
    }

    private fun updateBPLogs(bpLogMap: HashMap<Any, Any>) {
        val filtered = (bpLogMap[BP_LOG_DETAILS] as? List<*>)
            ?.filterIsInstance<BPModel>()
            ?.filter { it.systolic != null && it.diastolic != null }
            ?: return

        bpLogMap[BP_LOG_DETAILS] = filtered
    }

    fun updateOtherServicesAssessmentDetails() {
        viewModelScope.launch(dispatcherIO) {
            val selectedFacility =
                otherAssessmentDetails[OtherServices.SELECTED_FACILITY_TYPE] as? String
            val assessmentDetailsToUpdate =
                HashMap(otherAssessmentDetails).apply {
                    remove(OtherServices.FACILITY_OPTIONS)
                    remove(OtherServices.MATCHED_LOGIC_IDS)
                    remove(OtherServices.SERVICE_HISTORY_REASON)
                    remove(OtherServices.SK_FACING_MESSAGE)
                    remove(OtherServices.SELECTED_FACILITY_TYPE)
                }
            assessmentUpdateLiveData.postValue(
                assessmentRepository.updateOtherAssessmentDetails(
                    assessmentSaveLiveData.value?.data?.second,
                    assessmentDetailsToUpdate,
                    lastLocation,
                ),
            )
            assessmentRepository.updateOtherServicesHistoryReferral(
                assessmentHistoryResultLiveData.value?.data,
                selectedFacility,
            )
        }
    }

    /**
     * Trigger this method when there is no other assessment details
     */
    fun updateSummaryNoOtherDetails() {
        markCurrentAssessmentReadyToSync()
        // Nothing to update, just update the state to success
        assessmentUpdateLiveData.value = Resource(state = ResourceState.SUCCESS)
    }

    fun getSymptomListByType(
        type: String,
        inputData: List<SignsAndSymptomsEntity>? = null,
    ) {
        viewModelScope.launch(dispatcherIO) {
            if (!inputData.isNullOrEmpty()) {
                symptomTypeListResponse.postValue(inputData)
            } else {
                symptomTypeListResponse.postValue(assessmentRepository.getSymptomListByType(type))
            }
        }
    }

    fun getFormData(
        formType: String,
        tbType: String? = null,
    ) {
        // After Submit, keep the forms the visit was filled with, even if the screen is recreated.
        if (assessmentSaveStarted.get()) {
            return
        }

        viewModelScope.launch(dispatcherIO) {
            metaRepository.ensureWorkflowRegistry()
            formLayoutsLiveData.postLoading()
            // The counselling form is loaded here too, so the summary screen does not read a newer one.
            val (formData, summaryData) = assessmentRepository.getFormWithSummary(formType, tbType)
            applyBdCampFieldVisibility(formData, formType)
            summaryFormLayoutsLiveData.postValue(summaryData)
            formLayoutsLiveData.postValue(formData)
        }
    }

    /**
     * Bangladesh FO/PO flows: show camp date (cataract) or camp type (eye care / NCD),
     * plus the SK/SS selection fields, from assets JSON where those rows default to [gone].
     */
    private fun applyBdCampFieldVisibility(
        formResponse: Resource<FormResponse>,
        formType: String,
    ) {
        if (formResponse.state != ResourceState.SUCCESS) return
        val layout = formResponse.data?.formLayout ?: return
        when (formType) {
            CATARACT_MENU_ID -> {
                if (!CommonUtils.isFoOrPo()) return
                revealBdCampFields(layout, showCampDate = true, showCampType = false)
            }

            EYE_CARE_MENU_ID -> {
                if (!CommonUtils.isFoOrPo()) return
                revealBdCampFields(layout, showCampDate = false, showCampType = true)
            }

            NCD_MENU_ID -> {
                if (!CommonUtils.isFoOrPo()) return
                revealBdCampFields(layout, showCampDate = false, showCampType = true)
            }

            else -> {
                return
            }
        }
    }

    private fun revealBdCampFields(
        layout: List<FormLayout>,
        showCampDate: Boolean,
        showCampType: Boolean,
    ) {
        val showGeneralCard = showCampDate || showCampType
        layout.forEach { field ->
            when (field.id) {
                AssessmentDefinedParams.GENERAL_INFORMATION -> {
                    if (showGeneralCard) {
                        field.visibility = "visible"
                    }
                }

                AssessmentDefinedParams.CAMP_DATE -> {
                    if (showCampDate) {
                        field.visibility = "visible"
                    }
                }

                AssessmentDefinedParams.CAMP_TYPE -> {
                    if (showCampType) {
                        field.visibility = "visible"
                    }
                }

                SHASTHYA_KORMI_ID, SHASTHYA_SHEBIKA_ID -> {
                    field.visibility = "visible"
                }
            }
        }
    }

    fun getNearestHealthFacility() {
        viewModelScope.launch(dispatcherIO) {
            nearestFacilityLiveData.postValue(assessmentRepository.getNearestHealthFacility())
        }
    }

    fun setCurrentLocation(location: Location) {
        this.lastLocation = location
    }

    fun getCurrentLocation(): Location? = this.lastLocation

    fun getPatientVisitCountByType(
        type: String,
        hhmLocalId: Long,
    ) {
        viewModelScope.launch(dispatcherIO) {
            metaRepository.ensureWorkflowRegistry()
            memberClinicalLiveData.postValue(
                memberRegistrationRepository.getPatientVisitCountByType(
                    type,
                    hhmLocalId,
                ),
            )
        }
    }

    fun getPregnancyDetailInformation() {
        viewModelScope.launch(dispatcherIO) {
            metaRepository.ensureWorkflowRegistry()
            memberDetailsLiveData.value?.data?.let { detail ->
                pregnancyDetailLiveData.postValue(
                    memberRegistrationRepository.getPregnancyDetailByPatientId(detail.id),
                )
            }
        }
    }

    fun getChildVisitDetailInformation() {
        viewModelScope.launch(dispatcherIO) {
            metaRepository.ensureWorkflowRegistry()
            memberDetailsLiveData.value?.data?.let { detail ->
                childVisitDetailLiveData.postValue(
                    memberRegistrationRepository.getChildVisitDetailByPatientId(detail.id),
                )
            }
        }
    }

    /**
     * Resolves the `pregnancyEpisodeId` to stamp onto this visit's observations, so
     * `PregnancyDetail`'s rebuild can group visits into episodes. PW Profile always starts a new
     * episode; ANC/PNC continue the member's most recently seen mother-side episode; Pregnancy
     * Outcome has its own reuse-vs-new-episode check (see [resolvePregnancyOutcomeEpisodeId]);
     * Child Visit gets its own independent per-child episode id. Resolved from
     * `MemberAssessmentHistoryEntity` (not `PregnancyDetail`) wherever possible, so this write path
     * doesn't depend on the thing `PregnancyDetail` is rebuilt from.
     */
    private suspend fun resolvePregnancyEpisodeId(
        menuId: String?,
        memberLocalId: Long,
        assessmentMap: HashMap<String, Any>,
    ): String? {
        val service = menuId ?: return null
        return when {
            service.equals(PREGNANT_WOMEN_PROFILE, ignoreCase = true) -> {
                UUID.randomUUID().toString()
            }

            service.equals(PREGNANCY_OUTCOME, ignoreCase = true) -> {
                resolvePregnancyOutcomeEpisodeId(memberLocalId, assessmentMap)
            }

            service.equals(RMNCH.CHILD_MENU, ignoreCase = true) -> {
                resolveContinuingEpisodeId(memberLocalId, listOf(RMNCH.CHILD_MENU))
            }

            service.equals(ANC, ignoreCase = true) ||
                service.equals(RMNCH.PNC_MOTHER_MENU, ignoreCase = true)
            -> {
                resolveContinuingEpisodeId(memberLocalId, PregnancyDetailRebuilder.MOTHER_SERVICE_TYPES.toList())
            }

            else -> {
                null
            }
        }
    }

    private suspend fun resolveContinuingEpisodeId(
        memberLocalId: Long,
        serviceTypes: List<String>,
    ): String {
        val latest = assessmentRepository.getLatestMemberAssessmentHistoryByTypes(memberLocalId, serviceTypes)
        return latest?.observations?.pregnancyEpisodeId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
    }

    /**
     * Pregnancy Outcome only reuses the member's current episode if it hasn't already recorded an
     * outcome, and the submitted delivery date plausibly belongs to it - otherwise a fresh episode
     * id is generated. This is the same reuse-vs-new-episode decision
     * `savePregnancyOutcomeDetails()` used to make directly on `PregnancyDetail` (UHIS-2182),
     * carried over here since the write path no longer mutates that entity itself. Reads the
     * already-rebuilt `PregnancyDetail` (not raw history) since that decision needs the *episode's*
     * LMP/EDD/recorded-outcome state, which the rebuild has already folded together.
     */
    private suspend fun resolvePregnancyOutcomeEpisodeId(
        memberLocalId: Long,
        assessmentMap: HashMap<String, Any>,
    ): String {
        val existing = memberRegistrationRepository.getPregnancyDetailByPatientId(memberLocalId)
        val alreadyRecorded = existing != null &&
            (!existing.dateOfDelivery.isNullOrBlank() || !existing.typeOfAbortion.isNullOrBlank())

        val pregnancyOutcomeMap = assessmentMap[PREGNANCY_OUTCOME] as? Map<*, *>
        val deliveryOutcomes = pregnancyOutcomeMap?.get(AssessmentDefinedParams.ID_DELIVERY_OUTCOMES) as? Map<*, *>
        val submittedDateOfDelivery = deliveryOutcomes?.get("dateOfDelivery") as? String

        return if (existing != null &&
            !alreadyRecorded &&
            isSubmittedOutcomeForSamePregnancy(existing, submittedDateOfDelivery)
        ) {
            existing.pregnancyEpisodeId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        } else {
            UUID.randomUUID().toString()
        }
    }

    /**
     * Decides whether a submitted delivery date plausibly belongs to [existingPregnancyDetail],
     * instead of relying on "is this pregnancy still active/postnatal as of today" - date of
     * delivery can be backdated, so a late-but-correct recording must not be mistaken for a new
     * pregnancy just because today is past the usual grace window.
     *
     * Falls back to [PregnancyCohortRules.isRelevantForRmnchMenus] (the "as of today" check) when
     * no delivery date was submitted, e.g. an abortion-only outcome.
     */
    private fun isSubmittedOutcomeForSamePregnancy(
        existingPregnancyDetail: PregnancyDetail,
        submittedDateOfDelivery: String?,
    ): Boolean {
        val delivery = metaRepository.parseToDate(submittedDateOfDelivery)
            ?: return PregnancyCohortRules.isRelevantForRmnchMenus(existingPregnancyDetail)

        val lmp = metaRepository.parseToDate(existingPregnancyDetail.lastMenstrualPeriod)
        if (lmp != null && delivery.before(lmp)) return false

        val edd = metaRepository.parseToDate(existingPregnancyDetail.estimatedDeliveryDate) ?: return true
        if (!delivery.after(edd)) return true
        return DateUtils.daysBetweenDates(edd, delivery) <= PregnancyCohortRules.OVERDUE_GRACE_DAYS
    }

    fun getSymptomList() {
        viewModelScope.launch(dispatcherIO) {
            symptomListResponse.postValue(assessmentRepository.getSymptomList())
        }
    }

    private fun resolveReferralFacilityType(
        status: String?,
        assessmentMap: HashMap<String, Any>,
        menuId: String? = null,
    ): String? {
        if (status != ReferralStatus.Referred.name) return null

        if (menuId == OTHER_SERVICES) {
            return otherAssessmentDetails[OtherServices.SELECTED_FACILITY_TYPE] as? String
        }

        if (assessmentMap.containsKey(NCD_MENU_ID)) {
            return (assessmentMap[NCD_MENU_ID] as? Map<*, *>)
                ?.get(REFERRAL_FACILITY_TYPE) as? String
        }

        if (assessmentMap.containsKey(CATARACT_MENU_ID)) {
            val catMap = assessmentMap[CATARACT_MENU_ID] as? HashMap<*, *> ?: return null
            return (catMap[NCD_MENU_ID] as? Map<*, *>)
                ?.get(REFERRAL_FACILITY_TYPE) as? String
                ?: catMap[REFERRAL_FACILITY_TYPE] as? String
        }

        return null
    }

    fun fetchCurrentLocation(context: Context) {
        val locationManager = SpiceLocationManager(context)
        locationManager.getCurrentLocation {
            setCurrentLocation(it)
        }
    }

    fun renderBMIValue(
        context: Context,
        formGenerator: FormGenerator,
        resultHashMap: HashMap<String, Any>,
    ) {
        val bmiView = formGenerator.getViewByTag(Screening.BMI) as? AppCompatTextView
        bmiView?.let { view ->
            if (!resultHashMap.containsKey(Screening.Weight) || !resultHashMap.containsKey(Screening.Height)) {
                view.text = context.getString(R.string.hyphen_symbol)
                formGenerator.removeIfContains(Screening.BMI)
            } else {
                if (resultHashMap.containsKey(Screening.Weight) &&
                    resultHashMap.containsKey(
                        Screening.Height,
                    )
                ) {
                    val weight = resultHashMap[Screening.Weight] as? Double
                    val height = resultHashMap[Screening.Height] as? Double

                    if (weight == null || height == null) {
                        view.text = context.getString(R.string.hyphen_symbol)
                    } else {
                        val bmi = CommonUtils.getBMIForNcd(height, weight)
                        CommonUtils
                            .getBMIInformation(context, bmi?.toDoubleOrNull())
                            ?.let { info ->
                                bmi?.toDoubleOrNull()?.let {
                                    resultHashMap[Screening.BMI] = it
                                }
                                resultHashMap[Screening.BMI_CATEGORY] = info.first

                                val bmiWithInfoSpannableStringBuilder = if (bmi == null) {
                                    context.getString(R.string.hyphen_symbol)
                                } else {
                                    SpannableStringBuilder()
                                        .append(bmi)
                                        .color(context.getColor(info.second)) {
                                            append(" (${info.first})")
                                        }
                                }
                                view.text = bmiWithInfoSpannableStringBuilder
                            }
                    }
                }
            }
        }
    }

    fun updatePregnantStatus(
        memberId: Long,
        isPregnant: Boolean,
    ) {
        viewModelScope.launch(dispatcherIO) {
            memberRegistrationRepository.updatePregnantStatus(memberId, isPregnant)
        }
    }

    /**
     * Identifies fields of type DialogCheckbox from the server data and initiates the transformation
     * of their values in the assessment map from a list of maps to a list of strings.
     *
     * @param map The assessment data map to be modified.
     * @param serverData The list of FormLayout defining the field types.
     */
    private fun modifyDialogCheckboxValues(
        map: MutableMap<Any, Any>,
        serverData: List<FormLayout>?,
    ) {
        serverData?.let { layouts ->
            val dialogCheckboxIds =
                layouts.filter { it.viewType == ViewType.VIEW_TYPE_DIALOG_CHECKBOX }.map { it.id }.toSet()
            if (dialogCheckboxIds.isNotEmpty()) {
                processMapForDialogCheckbox(map, dialogCheckboxIds)
            }
        }
    }

    /**
     * Recursively traverses the assessment map to find and transform values for keys that match
     * DialogCheckbox IDs. It converts a List<Map<*, *>> into a List<String> by extracting the "value" field.
     *
     * @param map The map (or nested map) to process.
     * @param dialogCheckboxIds The set of IDs identified as DialogCheckbox fields.
     */
    private fun processMapForDialogCheckbox(
        map: MutableMap<Any, Any>,
        dialogCheckboxIds: Set<String>,
    ) {
        val keys = map.keys.toList()
        keys.forEach { key ->
            val value = map[key]
            if (key is String && dialogCheckboxIds.contains(key)) {
                if (value is List<*>) {
                    val stringList = mutableListOf<String>()
                    value.forEach { item ->
                        if (item is Map<*, *>) {
                            (item[DefinedParams.Value] as? String)?.let { stringList.add(it) }
                        }
                    }
                    map[key] = stringList
                }
            } else if (value is MutableMap<*, *>) {
                processMapForDialogCheckbox(value as MutableMap<Any, Any>, dialogCheckboxIds)
            }
        }
    }

    suspend fun loadRiskClassificationModels(): ArrayList<RiskClassificationModel> {
        val resultOne = metaRepository.riskFactorListing()
        if (resultOne.isEmpty()) return arrayListOf()
        val baseType: Type = object : TypeToken<ArrayList<RiskClassificationModel>>() {}.type
        return Gson().fromJson<ArrayList<RiskClassificationModel>>(
            resultOne[0].nonLabEntity,
            baseType,
        ) ?: arrayListOf()
    }

    fun isNCD360Facility(): Boolean = metaRepository.isNCD360Enabled()

    private suspend fun getServiceProviderInfo(): Pair<String?, String?> {
        val providerName = AssessmentUtil.getLocalServiceProvidedByName()
        val providerRole = metaRepository
            .getUserProfile()
            .data
            ?.roles
            ?.firstOrNull()
            ?.displayName
            ?.takeIf { it.isNotBlank() }
            ?: AssessmentUtil.getLocalServiceProvidedByRole()
        return providerName to providerRole
    }

    suspend fun getLastServiceHistory(type: String): MemberAssessmentHistoryEntity? =
        assessmentRepository.getLastServiceHistory(
            selectedHouseholdMemberId,
            type.lowercase(),
        )

    suspend fun getLatestHeightWeightFromServiceHistory(): Pair<String?, String?>? {
        val histories = listOfNotNull(
            getLastServiceHistory(MenuConstants.NCD_MENU_ID),
            getLastServiceHistory(MenuConstants.CATARACT_MENU_ID),
        )
        return AssessmentUtil.getLatestHeightWeightFromHistories(histories)
    }

    /**
     * Fetches latest assessment based on menu/workflow
     */
    fun fetchLatestAssessment(type: String) {
        launch(dispatcherIO) {
            previousAssessment = when (type.lowercase()) {
                ANC.lowercase() -> {
                    assessmentRepository.getLatestMemberServiceBAfterServiceA(
                        selectedHouseholdMemberId,
                        PREGNANT_WOMEN_PROFILE.uppercase(),
                        ANC.uppercase(),
                    )
                }

                PNC.lowercase() -> {
                    assessmentRepository.getLatestMemberServiceBAfterServiceA(
                        selectedHouseholdMemberId,
                        PREGNANCY_OUTCOME.uppercase(),
                        PNC_MOTHER.uppercase(),
                    )
                }

                else -> {
                    null
                }
            }
        }
    }

    fun isNonProdEnv() = isNonProd
}
