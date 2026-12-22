package org.medtroniclabs.uhis.repo

import android.content.Context
import android.location.Location
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.medtroniclabs.uhis.app.analytics.db.AnalyticsRepository
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.common.StringConverter
import org.medtroniclabs.uhis.data.LocalSpinnerResponse
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineSyncStatus
import org.medtroniclabs.uhis.db.entity.AssessmentEntity
import org.medtroniclabs.uhis.db.entity.FormEntity
import org.medtroniclabs.uhis.db.entity.MemberAssessmentHistoryEntity
import org.medtroniclabs.uhis.db.entity.SignsAndSymptomsEntity
import org.medtroniclabs.uhis.db.local.RoomHelper
import org.medtroniclabs.uhis.formgeneration.model.FormResponse
import org.medtroniclabs.uhis.formgeneration.source.FormSourceLoader
import org.medtroniclabs.uhis.formgeneration.source.FormSourcePolicy
import org.medtroniclabs.uhis.formgeneration.source.toFormResponse
import org.medtroniclabs.uhis.model.assessment.AssessmentMemberDetails
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.TBContactTracing
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.TBScreening
import org.medtroniclabs.uhis.ui.assessment.referrallogic.utils.ReferralStatus
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class AssessmentRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private var roomHelper: RoomHelper,
    private val analyticsRepository: AnalyticsRepository,
) {
    suspend fun saveAssessment(
        resultData: String,
        memberDetails: AssessmentMemberDetails,
        menuId: String?,
        referralResult: Pair<String?, ArrayList<String>>?,
        otherDetails: HashMap<String, Any>? = null,
        followUpId: Long? = null,
        status: ArrayList<String>? = null,
        assessmentDaysMagnitude: Int,
        assessmentHoursMagnitude: Int = 0,
        assessmentMinutesMagnitude: Int = 0,
        shasthyaShebikaId: String? = null,
        version: Long? = null,
    ): Resource<AssessmentEntity> {
        val latitude = SecuredPreference.getDouble(
            SecuredPreference.EnvironmentKey.CURRENT_LATITUDE.name,
            0.0,
        )
        val longitude = SecuredPreference.getDouble(
            SecuredPreference.EnvironmentKey.CURRENT_LONGITUDE.name,
            0.0,
        )
        return try {
            var createdAt = System.currentTimeMillis()
            if (assessmentDaysMagnitude != 0 || assessmentHoursMagnitude != 0 || assessmentMinutesMagnitude != 0) {
                createdAt += TimeUnit.DAYS.toMillis(assessmentDaysMagnitude.toLong()) +
                    TimeUnit.HOURS.toMillis(assessmentHoursMagnitude.toLong()) +
                    TimeUnit.MINUTES.toMillis(assessmentMinutesMagnitude.toLong())
            }
            val assessmentEntity = menuId?.let { menu ->
                AssessmentEntity(
                    householdMemberLocalId = memberDetails.id,
                    memberId = memberDetails.memberId,
                    householdId = memberDetails.householdId,
                    patientId = memberDetails.patientId,
                    villageId = memberDetails.subVillageId,
                    assessmentType = menu.uppercase(Locale.getDefault()),
                    assessmentDetails = resultData,
                    otherDetails = if (otherDetails != null) {
                        StringConverter.convertGivenMapToString(
                            otherDetails,
                        )
                    } else {
                        null
                    },
                    isReferred = isReferred(referralResult?.first),
                    referralStatus = getReferralStatus(referralResult?.first),
                    referredReason = referralResult?.second,
                    followUpId = followUpId,
                    status = status,
                    latitude = latitude,
                    longitude = longitude,
                    txnId = UUID.randomUUID().toString(),
                    shasthyaShebikaId = shasthyaShebikaId,
                    version = version,
                ).apply {
                    this@apply.createdAt = createdAt
                    // Kept out of NotSynced/NetworkError until the whole assessment flow
                    // (including the "other details" step) finishes, so the background sync
                    // can't race in on a still-being-edited assessment and get its status/txnId
                    // clobbered by the later update.
                    this@apply.sync_status = OfflineSyncStatus.Draft
                }
            }
            assessmentEntity?.let {
                val id = roomHelper.saveAssessment(assessmentEntity)
                assessmentEntity.id = id
            }
            Resource(state = ResourceState.SUCCESS, data = assessmentEntity)
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }
    }

    private fun getReferralStatus(result: String?): ReferralStatus =
        when (result) {
            ReferralStatus.Referred.name -> {
                ReferralStatus.Referred
            }

            ReferralStatus.OnTreatment.name -> {
                ReferralStatus.OnTreatment
            }

            else -> {
                ReferralStatus.Recovered
            }
        }

    private fun isReferred(value: String?): Boolean = value == ReferralStatus.Referred.name

    suspend fun updateOtherAssessmentDetails(
        assessmentEntity: AssessmentEntity?,
        otherAssessmentDetails: HashMap<String, Any>,
        lastLocation: Location?,
    ): Resource<String> =
        withContext(Dispatchers.IO) {
            try {
                if (assessmentEntity != null) {
                    assessmentEntity.otherDetails =
                        StringConverter.convertGivenMapToString(otherAssessmentDetails)
                    lastLocation?.let {
                        assessmentEntity.latitude = it.latitude
                        assessmentEntity.longitude = it.longitude
                    }
                    assessmentEntity.txnId = UUID.randomUUID().toString()
                    // The assessment is still Draft until here (kept out of sync so the
                    // background sync can't race in mid-flow) - this "other details" save is
                    // the completion signal, so flip it to NotSynced.
                    assessmentEntity.sync_status = OfflineSyncStatus.NotSynced
                    roomHelper.updateOtherAssessmentDetails(assessmentEntity)
                }
                Resource(state = ResourceState.SUCCESS)
            } catch (_: Exception) {
                Resource(state = ResourceState.ERROR)
            }
        }

    /**
     * Moves the given assessment out of the Draft sync status so it becomes eligible for
     * background sync. Called once the assessment flow is genuinely finished,
     * or abandoned via back/home navigation.
     */
    suspend fun markAssessmentReadyToSync(assessmentId: Long?) {
        if (assessmentId == null || assessmentId <= 0L) return
        try {
            roomHelper.updateAssessmentSyncStatus(assessmentId, OfflineSyncStatus.NotSynced.name)
        } catch (_: Exception) {
        }
    }

    /**
     * Safety net for assessments left in the Draft sync status by a killed/crashed session -
     * promotes all of them to NotSynced so they aren't stuck unsynced forever.
     */
    suspend fun promoteDraftAssessmentsToNotSynced() {
        try {
            roomHelper.promoteDraftAssessmentsToNotSynced()
        } catch (_: Exception) {
        }
    }

    suspend fun getSymptomListByType(type: String): List<SignsAndSymptomsEntity> =
        try {
            roomHelper.getSymptomListByType(type)
        } catch (_: Exception) {
            listOf()
        }

    /**
     * Returns one form row: the server copy when the form is switched to the server and the copy is
     * safe, otherwise the bundled copy (UHIS-3404). Nothing changes for a form still set to the bundled copy.
     *
     * @param formType the form type in [FormSourcePolicy]
     * @param assetName the bundled asset, without `.json`
     * @return the selected definition and its row metadata
     */
    private suspend fun loadForm(
        formType: String,
        assetName: String,
    ): FormEntity = FormSourceLoader.load(formType, assetName, context.assets, roomHelper, analyticsRepository)

    suspend fun getFormData(
        formType: String,
        tbType: String? = null,
    ): Resource<FormResponse> =
        try {
            val response =
                when (formType) {
                    MenuConstants.FP_MENU_ID -> {
                        loadForm(FormSourcePolicy.FAMILY_PLANNING, AssessmentDefinedParams.FAMILY_PLANNING_FORM)
                    }

                    MenuConstants.PREGNANT_WOMEN_PROFILE -> {
                        loadForm(FormSourcePolicy.PW_PROFILE, AssessmentDefinedParams.PREGNANT_WOMEN_PROFILE_FORM)
                    }

                    RMNCH.ANC -> {
                        loadForm(FormSourcePolicy.ANC, AssessmentDefinedParams.RMNCH_ANC_FORM)
                    }

                    MenuConstants.PREGNANCY_OUTCOME -> {
                        loadForm(FormSourcePolicy.PREGNANCY_OUTCOME, AssessmentDefinedParams.PREGNANCY_OUTCOME_FORM)
                    }

                    RMNCH.PNC -> {
                        loadForm(FormSourcePolicy.PNC_MOTHER, AssessmentDefinedParams.RMNCH_PNC_FORM)
                    }

                    RMNCH.ChildHoodVisit -> {
                        loadForm(FormSourcePolicy.PNC_CHILD, AssessmentDefinedParams.RMNCH_CHILD_VISIT_FORM)
                    }

                    MenuConstants.NCD_MENU_ID -> {
                        loadForm(FormSourcePolicy.NCD, MenuConstants.NCD_MENU_ID)
                    }

                    MenuConstants.EYE_CARE_MENU_ID -> {
                        loadForm(FormSourcePolicy.EYE_CARE, AssessmentDefinedParams.EYE_CARE_FORM)
                    }

                    MenuConstants.CATARACT_MENU_ID -> {
                        loadForm(FormSourcePolicy.CATARACT, AssessmentDefinedParams.CATARACT_FORM)
                    }

                    MenuConstants.OTHER_SERVICES -> {
                        loadForm(FormSourcePolicy.OTHER_SERVICES, AssessmentDefinedParams.OTHER_SERVICES_FORM)
                    }

                    else -> {
                        roomHelper.getFormData(formType)
                    }
                }
            val formFields = response.toFormResponse()
            if (tbType != null) {
                if (tbType == TBContactTracing) {
                    val filteredList =
                        formFields.formLayout.filter {
                            it.id == TBContactTracing ||
                                it.family == TBContactTracing ||
                                it.id == TBScreening ||
                                it.family == TBScreening
                        }
                    formFields.formLayout = filteredList
                } else {
                    val filteredList =
                        formFields.formLayout.filter { it.id == tbType || it.family == tbType }
                    formFields.formLayout = filteredList
                }
                Resource(state = ResourceState.SUCCESS, data = formFields)
            } else {
                Resource(state = ResourceState.SUCCESS, data = formFields)
            }
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    /**
     * Returns a form and its counselling form from the same state of the cache.
     *
     * The two are separate rows. Reading them in one transaction means a config refresh cannot
     * replace the forms between the two reads.
     *
     * @return the form as [getFormData] gives it, then its counselling form
     */
    suspend fun getFormWithSummary(
        formType: String,
        tbType: String? = null,
    ): Pair<Resource<FormResponse>, Resource<FormResponse>> =
        roomHelper.runInTransaction {
            getFormData(formType, tbType) to getSummaryFormData(formType)
        }

    /**
     * Loads the summary-only counselling rules for this assessment.
     *
     * Same [FormResponse] shape as [getFormData]. Types with no summary file
     * return an empty form so the summary screen can always call this.
     */
    private suspend fun getSummaryFormData(formType: String): Resource<FormResponse> =
        try {
            val response =
                when (formType) {
                    RMNCH.PNC -> {
                        loadForm(FormSourcePolicy.PNC_SUMMARY, AssessmentDefinedParams.RMNCH_PNC_SUMMARY)
                    }

                    MenuConstants.NCD_MENU_ID -> {
                        loadForm(FormSourcePolicy.NCD_SUMMARY, AssessmentDefinedParams.NCD_SUMMARY)
                    }

                    RMNCH.ANC -> {
                        loadForm(FormSourcePolicy.ANC_SUMMARY, AssessmentDefinedParams.RMNCH_ANC_SUMMARY)
                    }

                    else -> {
                        null
                    }
                }
            if (response == null) {
                Resource(
                    state = ResourceState.SUCCESS,
                    data = FormResponse(formLayout = emptyList(), time = System.currentTimeMillis()),
                )
            } else {
                Resource(state = ResourceState.SUCCESS, data = response.toFormResponse())
            }
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    suspend fun getNearestHealthFacility(): Resource<ArrayList<Map<String, Any>>> {
        val healthFacilityList = roomHelper.getNearestHealthFacility()
        val dropDownList = ArrayList<Map<String, Any>>()
        for ((_, healthFacilityEntity) in healthFacilityList.withIndex()) {
            dropDownList.add(
                hashMapOf<String, Any>(
                    DefinedParams.NAME to healthFacilityEntity.name,
                    DefinedParams.ID to healthFacilityEntity.fhirId.toString(),
                    DefinedParams.IS_DEFAULT to healthFacilityEntity.isDefault,
                    DefinedParams.PHONE_NUMBER to (healthFacilityEntity.phoneNumber ?: ""),
                ),
            )
        }
        return Resource(state = ResourceState.SUCCESS, data = dropDownList)
    }

    suspend fun getNearestHealthFacility(tag: String): Resource<LocalSpinnerResponse> =
        try {
            val response = roomHelper.getNearestHealthFacility()
            Resource(state = ResourceState.SUCCESS, LocalSpinnerResponse(tag, response))
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    suspend fun getUnSyncedAssessmentCount(): Int = roomHelper.getUnSyncedAssessmentCount()

    suspend fun getSymptomList(): List<SignsAndSymptomsEntity> = roomHelper.getSymptomList()

    suspend fun saveAssessmentHistory(history: MemberAssessmentHistoryEntity): Resource<MemberAssessmentHistoryEntity> =
        try {
            history.apply {
                id = roomHelper.insertMemberAssessmentHistory(history)
            }
            Resource(state = ResourceState.SUCCESS, history)
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    suspend fun updateOtherServicesHistoryReferral(
        history: MemberAssessmentHistoryEntity?,
        referralFacilityType: String?,
    ) {
        try {
            history?.let {
                roomHelper.updateMemberAssessmentHistoryReferralFacilityType(it.id, referralFacilityType)
            }
        } catch (_: Exception) {
        }
    }

    suspend fun updateAssessmentHistory(
        history: MemberAssessmentHistoryEntity?,
        followUpDate: String,
    ) {
        try {
            history?.let {
                it.nextFollowUpDate = followUpDate
                roomHelper.updateMemberAssessmentHistoryNextFollowUpDate(it.id, followUpDate)
            }
        } catch (_: Exception) {
        }
    }

    suspend fun getLastServiceHistory(
        memberLocalId: Long,
        serviceTypeFor: String,
    ): MemberAssessmentHistoryEntity? = roomHelper.getLastServiceHistory(memberLocalId, serviceTypeFor)

    suspend fun getLatestMemberServiceBAfterServiceA(
        memberId: Long,
        serviceA: String,
        serviceB: String,
    ) = roomHelper.getLatestMemberServiceBAfterServiceA(memberId, serviceA, serviceB)

    /**
     * Latest pregnancy-related history row for [memberLocalId] across any of [serviceTypesFor] -
     * used to resolve the currently open pregnancy episode id at save time.
     */
    suspend fun getLatestMemberAssessmentHistoryByTypes(
        memberLocalId: Long,
        serviceTypesFor: List<String>,
    ): MemberAssessmentHistoryEntity? = roomHelper.getLatestMemberAssessmentHistoryByMemberLocalIdAndTypes(memberLocalId, serviceTypesFor)
}
