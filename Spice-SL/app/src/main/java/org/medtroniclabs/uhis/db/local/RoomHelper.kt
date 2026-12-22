package org.medtroniclabs.uhis.db.local

import androidx.lifecycle.LiveData
import androidx.sqlite.db.SupportSQLiteQuery
import org.medtroniclabs.uhis.data.FollowUpPatientModel
import org.medtroniclabs.uhis.data.offlinesync.model.AssessmentDetails
import org.medtroniclabs.uhis.data.offlinesync.model.HouseHold
import org.medtroniclabs.uhis.data.offlinesync.model.HouseHoldMember
import org.medtroniclabs.uhis.data.offlinesync.model.HouseholdMemberWithTb
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineSyncStatus
import org.medtroniclabs.uhis.db.dao.HouseholdSortOrder
import org.medtroniclabs.uhis.db.entity.AssessmentEntity
import org.medtroniclabs.uhis.db.entity.ChiefDomEntity
import org.medtroniclabs.uhis.db.entity.ChildVisitDetail
import org.medtroniclabs.uhis.db.entity.ClinicalWorkflowConditionEntity
import org.medtroniclabs.uhis.db.entity.ClinicalWorkflowEntity
import org.medtroniclabs.uhis.db.entity.ConsentForm
import org.medtroniclabs.uhis.db.entity.CulturesEntity
import org.medtroniclabs.uhis.db.entity.DiagnosisEntity
import org.medtroniclabs.uhis.db.entity.DistrictEntity
import org.medtroniclabs.uhis.db.entity.DivisionEntity
import org.medtroniclabs.uhis.db.entity.DosageFrequency
import org.medtroniclabs.uhis.db.entity.FollowUp
import org.medtroniclabs.uhis.db.entity.FollowUpCall
import org.medtroniclabs.uhis.db.entity.FormEntity
import org.medtroniclabs.uhis.db.entity.HealthFacilityEntity
import org.medtroniclabs.uhis.db.entity.HouseholdEntity
import org.medtroniclabs.uhis.db.entity.HouseholdMemberEntity
import org.medtroniclabs.uhis.db.entity.LinkedVillageEntity
import org.medtroniclabs.uhis.db.entity.MemberAssessmentHistoryEntity
import org.medtroniclabs.uhis.db.entity.MemberClinicalEntity
import org.medtroniclabs.uhis.db.entity.MenuEntity
import org.medtroniclabs.uhis.db.entity.NCDAssessmentClinicalWorkflow
import org.medtroniclabs.uhis.db.entity.PregnancyDetail
import org.medtroniclabs.uhis.db.entity.RiskFactorEntity
import org.medtroniclabs.uhis.db.entity.ShasthyaKormiEntity
import org.medtroniclabs.uhis.db.entity.ShasthyaKormiLinkedVillageEntity
import org.medtroniclabs.uhis.db.entity.ShasthyaShebikaEntity
import org.medtroniclabs.uhis.db.entity.ShasthyaShebikaLinkedVillageEntity
import org.medtroniclabs.uhis.db.entity.ShortageReasonEntity
import org.medtroniclabs.uhis.db.entity.SignsAndSymptomsEntity
import org.medtroniclabs.uhis.db.entity.SubVillageEntity
import org.medtroniclabs.uhis.db.entity.SymptomEntity
import org.medtroniclabs.uhis.db.entity.UnitMetricEntity
import org.medtroniclabs.uhis.db.entity.UserProfileEntity
import org.medtroniclabs.uhis.db.entity.VillageEntity
import org.medtroniclabs.uhis.db.response.DashboardCountsRow
import org.medtroniclabs.uhis.db.response.HouseHoldEntityWithLastActivity
import org.medtroniclabs.uhis.db.response.MemberAssessmentHistoryResponse
import org.medtroniclabs.uhis.model.MemberClinicalProfileModel
import org.medtroniclabs.uhis.model.assessment.AssessmentMemberDetails
import org.medtroniclabs.uhis.model.followup.FollowUpSortOrder
import org.medtroniclabs.uhis.model.services.ServiceStaticFilter

interface RoomHelper {
    /**
     * Runs [block] as one Room transaction, so several separate DAO calls made inside it commit
     * once instead of once per call. See the implementation for why that matters on real hardware.
     */
    suspend fun <T> runInTransaction(block: suspend () -> T): T

    suspend fun saveHouseHoldEntry(householdEntity: HouseholdEntity): Long

    suspend fun updateHousehold(householdEntity: HouseholdEntity)

    suspend fun getHouseHoldDetailsById(houseHoldId: Long): HouseholdEntity

    suspend fun getHouseHoldDetailsByIdWithActiveSs(houseHoldId: Long): HouseholdEntity

    suspend fun registerMember(householdMemberEntity: HouseholdMemberEntity): Long

    /**
     * Retrieves all unique National IDs from the database for the given ID type.
     *
     * @param idType The type of ID to filter by.
     * @return A list of unique National IDs.
     */
    suspend fun getAllNationalIds(idType: String): List<String>

    suspend fun getAllHouseHoldMemberList(houseHoldId: Long): ArrayList<HouseholdMemberEntity>

    suspend fun getMemberDetailsByID(memberId: Long): HouseholdMemberEntity

    suspend fun getMemberDetailsByIdWithActiveSs(memberId: Long): HouseholdMemberEntity

    suspend fun saveAssessment(assessmentEntity: AssessmentEntity): Long

    suspend fun updateOtherAssessmentDetails(assessmentEntity: AssessmentEntity)

    /**
     * Moves a single assessment out of the Draft sync status so the background sync can pick it up.
     */
    suspend fun updateAssessmentSyncStatus(
        id: Long,
        syncStatus: String,
    )

    /**
     * Promotes every assessment still left in the Draft sync status to NotSynced.
     */
    suspend fun promoteDraftAssessmentsToNotSynced()

    suspend fun getSymptomListByType(type: String): List<SignsAndSymptomsEntity>

    /**
     * Updates no of people with actual count of members for given household
     * where no of people is less than actual members
     */
    suspend fun updateHeadCountIfUnderCounted(householdId: Long)

    suspend fun updateHouseholdTxnId(
        id: Long,
        txnId: String,
    )

    suspend fun updateMemberTxnId(
        id: Long,
        txnId: String,
    )

    suspend fun updateAssessmentTxnId(
        id: Long,
        txnId: String,
    )

    suspend fun updateFollowUpTxnId(
        referenceId: Long,
        txnId: String,
    )

    suspend fun getMemberCountPerHouseHold(householdId: Long): Int

    suspend fun saveHealthFacility(healthFacilityEntityList: HealthFacilityEntity)

    suspend fun deleteAllHealthFacility()

    suspend fun saveVillage(villageEntityList: List<VillageEntity>)

    suspend fun getAllVillageEntity(): List<VillageEntity>

    suspend fun getAllLinkedVillageEntity(): List<VillageEntity>

    suspend fun insertLinkedVillages(linkedVillages: List<LinkedVillageEntity>)

    suspend fun deleteAllLinkedVillages()

    // SubVillage methods
    suspend fun saveSubVillages(subVillageEntityList: List<SubVillageEntity>)

    suspend fun deleteAllSubVillages()

    // ShasthyaShebika methods
    suspend fun getShasthyaShebikaById(id: Long): ShasthyaShebikaEntity?

    suspend fun saveShasthyaShebikas(shasthyaShebikaEntityList: List<ShasthyaShebikaEntity>)

    suspend fun deleteAllShasthyaShebikas()

    suspend fun getShasthyaShebikaByShasthyaKormiId(shasthyaKormiId: Long): List<ShasthyaShebikaEntity>

    // ShasthyaKormi methods
    suspend fun saveShasthyaKormis(shasthyaKormiEntityList: List<ShasthyaKormiEntity>)

    suspend fun deleteAllShasthyaKormis()

    suspend fun getAllShasthyaKormis(): List<ShasthyaKormiEntity>

    // ShasthyaKormiLinkedVillage methods
    suspend fun insertShasthyaKormiLinkedVillages(linkedVillages: List<ShasthyaKormiLinkedVillageEntity>)

    suspend fun deleteAllShasthyaKormiLinkedVillages()

    // ShasthyaShebikaLinkedVillage methods
    suspend fun insertShasthyaShebikaLinkedVillages(linkedVillages: List<ShasthyaShebikaLinkedVillageEntity>)

    suspend fun deleteAllShasthyaShebikaLinkedVillages()

    suspend fun getSubVillagesByShasthyaShebikaId(shasthyaShebikaId: Long): List<SubVillageEntity>

    suspend fun getSubVillagesByShasthyaShebikaIds(shasthyaShebikaIds: List<Long>): List<SubVillageEntity>

    suspend fun deleteAllVillages()

    suspend fun deleteAllHouseholds()

    suspend fun deleteAllHouseholdMembers()

    suspend fun saveMenus(menuEntity: MenuEntity)

    suspend fun deleteAllMenus()

    suspend fun replaceMenus(menus: List<MenuEntity>)

    suspend fun saveUserProfileDetails(userProfileEntity: UserProfileEntity)

    suspend fun deleteAllUserProfileDetails()

    suspend fun getMenus(): List<MenuEntity>

    suspend fun getUserProfile(): UserProfileEntity

    suspend fun saveClinicalWorkflows(clinicalWorkflows: List<ClinicalWorkflowEntity>)

    suspend fun deleteAllClinicalWorkflow()

    suspend fun saveForms(forms: List<FormEntity>)

    suspend fun deleteAllForms()

    suspend fun replaceForms(forms: List<FormEntity>)

    suspend fun replaceClinicalWorkflows(
        workflows: List<ClinicalWorkflowEntity>,
        conditions: List<ClinicalWorkflowConditionEntity>,
    )

    suspend fun getFormData(formType: String): FormEntity

    /**
     * Returns the server copy of a form, or null when none is stored.
     */
    suspend fun getFormEntityOrNull(formType: String): FormEntity?

    suspend fun insertSymptoms(symptomEntity: List<SignsAndSymptomsEntity>)

    suspend fun deleteAllSymptoms()

    suspend fun getMenuForClinicalWorkflows(): List<ClinicalWorkflowEntity>

    suspend fun deleteClinicalWorkflowConditions()

    suspend fun insertClinicalWorkflowConditions(clinicalWorkflowConditions: List<ClinicalWorkflowConditionEntity>)

    suspend fun getVillageByID(villageId: Long): VillageEntity?

    /**
     * See [MetaDataDAO.getClinicalWorkflowId][org.medtroniclabs.uhis.db.dao.MetaDataDAO.getClinicalWorkflowId]
     */
    suspend fun getClinicalWorkflowId(
        gender: String,
        age: Int,
    ): List<NCDAssessmentClinicalWorkflow>

    suspend fun getMemberClinicalProfileById(memberId: Long): MemberClinicalProfileModel

    suspend fun getAllUnSyncedHouseHolds(hhIds: List<String>): List<HouseHold>

    suspend fun getAllUnSyncedHouseHoldMembers(
        houseHoldId: Long,
        memberIds: List<Long> = listOf(),
    ): List<HouseHoldMember>

    suspend fun getOtherHouseholdMembers(memberIds: List<String>): List<HouseHoldMember>

    /**
     * Applies a confirmed backend id and sync status to one local record.
     *
     * @param tableName the entity type as the backend names it; types with no local table are
     * logged and ignored rather than attempted.
     * @return the number of rows changed - 0 means the stamp matched nothing, which callers
     * should treat as a defect worth reporting rather than success.
     */
    suspend fun updateFhirId(
        tableName: String,
        id: String,
        fhirId: String?,
        status: String,
    ): Int

    fun getFilteredHouseholdsLiveData(
        searchInput: String,
        filterByVillage: List<Long> = emptyList(),
        filterBySs: List<Long> = emptyList(),
        filterBySubVillages: List<Long> = emptyList(),
        filterByHhIds: List<Long> = emptyList(),
        sortOrder: HouseholdSortOrder = HouseholdSortOrder.DEFAULT,
    ): LiveData<List<HouseHoldEntityWithLastActivity>>

    suspend fun getNearestHealthFacility(): List<HealthFacilityEntity>

    suspend fun getUnSyncedHouseholdCount(syncStatus: List<String> = defaultUnSyncedStatuses): Int

    suspend fun getUnSyncedHouseholdMemberCount(syncStatus: List<String> = defaultUnSyncedStatuses): Int

    suspend fun getPatientVisitCountByType(
        type: String,
        hhmLocalId: Long,
    ): MemberClinicalEntity?

    suspend fun getHouseholdMemberIdByFhirId(fhirId: String?): Long?

    /** Batch form of [getHouseholdMemberIdByFhirId], keyed by fhirId. */
    suspend fun getHouseholdMemberIdsByFhirIds(fhirIds: List<String>): Map<String, Long>

    suspend fun getAssessmentMemberDetails(id: Long): AssessmentMemberDetails

    suspend fun getUnSyncedAssessmentByHHMId(hhmId: Long): List<AssessmentDetails>

    suspend fun getOtherUnSyncedAssessments(addedAssessmentIds: List<String>): List<AssessmentDetails>

    suspend fun getUnSyncedAssessmentCount(syncStatus: List<String> = defaultUnSyncedStatuses): Int

    suspend fun deleteAllAssessments()

    suspend fun deleteAllFollowUps()

    fun getFollowUpPatientListLiveData(
        type: String,
        search: String?,
        shashthyaShebikaIds: List<Long>,
        shashthyaShebikaIdsSize: Int,
        villageIds: List<Long>,
        villageIdsSize: Int,
        selectedReferralReasonTypes: List<String>,
        selectedReferralReasonTypesSize: Int,
        ncdSelectedReason: String?,
        ncdSelectedReferralTo: String?,
        fromDate: String = "",
        toDate: String = "",
        screeningRetryAttempts: Int,
        remainingAttempt: Int? = null,
        callStatus: String? = null,
        cvdRisk: String? = null,
        riskStatus: String? = null,
        daysSinceLastCall: String? = null,
        sortOrder: FollowUpSortOrder,
    ): LiveData<List<FollowUpPatientModel>>

    suspend fun getAllSubVillageIds(): List<Long>

    suspend fun deleteAllPregnancyDetails()

    /**
     * Rebuilds every `PregnancyDetail` episode row for [memberLocalId] from their mother-side
     * (PW Profile/ANC/PNC/Pregnancy Outcome) `MemberAssessmentHistoryEntity` rows. `PregnancyDetail`
     * is a locally-owned materialized view - see `docs/pregnancyinfo-local-rebuild-approach.md` - so
     * this is called from every insert/update of that history (both local saves and sync), not by
     * callers directly.
     */
    suspend fun rebuildPregnancyDetailForMember(memberLocalId: Long)

    /**
     * Batch form of [rebuildPregnancyDetailForMember] for a sync batch touching multiple members.
     */
    suspend fun rebuildPregnancyDetailForMembers(memberLocalIds: List<Long>)

    /**
     * Rebuilds every `ChildVisitDetail` episode row for [memberLocalId] from their own Child Visit
     * `MemberAssessmentHistoryEntity` rows. Same locally-owned-materialized-view treatment as
     * [rebuildPregnancyDetailForMember], just for the child side.
     */
    suspend fun rebuildChildVisitDetailForMember(memberLocalId: Long)

    /**
     * Batch form of [rebuildChildVisitDetailForMember] for a sync batch touching multiple members.
     */
    suspend fun rebuildChildVisitDetailForMembers(memberLocalIds: List<Long>)

    suspend fun addCallHistory(
        followUp: FollowUp,
        history: FollowUpCall,
    )

    /**
     * Saves [followUp] (inserted, or replaced when its referenceId is set) and then [call]
     * linked to it, in one transaction.
     */
    suspend fun saveFollowUpWithCall(
        followUp: FollowUp,
        call: FollowUpCall,
    )

    suspend fun getFollowUpsByMemberIds(
        type: String,
        memberIds: List<String>,
        allMembers: Boolean,
    ): List<FollowUp>

    suspend fun getFollowUpCallsByFollowUpIds(followUpIds: List<Long>): List<FollowUpCall>

    suspend fun deleteFollowUpsCalledBefore(
        type: String,
        calledBefore: Long,
    )

    suspend fun deleteAllFollowUpCalls()

    suspend fun getFollowUpById(id: Long): FollowUp?

    suspend fun getAllFollowUpRequests(): List<FollowUp>

    suspend fun getAllFollowUpCalls(id: Long): List<FollowUpCall>

    suspend fun getUnSyncedFollowUpCount(syncStatus: List<String> = defaultUnSyncedStatuses): Int

    fun getAllHouseHoldMembersLiveData(hhId: Long): LiveData<List<HouseholdMemberWithTb>>

    suspend fun changeHouseholdStatus(
        idList: List<String>,
        syncStatus: String,
    )

    suspend fun changeHouseholdMemberStatus(
        idList: List<String>,
        syncStatus: String,
    )

    suspend fun changeAssessmentStatus(
        idList: List<String>,
        syncStatus: String,
    )

    suspend fun changeFollowUpStatus(
        idList: List<Long>,
        syncStatus: String,
    )

    suspend fun changeFollowUpCallStatus(
        idList: List<Long>,
        isSynced: Int = 1,
    )

    /**
     * Reverts every currently-`InProgress` household, household member, assessment, and
     * follow-up to `NetworkError` so they're retryable on the next sync pass. Used when a
     * status-check response gives no evidence either way about an outstanding batch - see
     * `OfflineSyncRepository.getSyncStatusForOffline()`. `FollowUpCall` is intentionally excluded:
     * its `isSynced` flag is driven solely by confirmed downloaded data in
     * `saveFollowUpCallDetails()`, not by this upload/status machinery.
     */
    suspend fun revertAllInProgressToNetworkError()

    suspend fun insertOrUpdateHHFromBE(entities: List<HouseholdEntity>): List<Long>

    suspend fun insertOrUpdateHHMFromBE(entity: HouseholdMemberEntity): Long

    suspend fun insertOrUpdateHHMFromBE(entities: List<HouseholdMemberEntity>): List<Long>

    /**
     * Bulk counterpart of [insertOrUpdateHHMFromBE] for first-time sync, which never reads the
     * returned ids - see [org.medtroniclabs.uhis.db.dao.MemberDAO.insertOrUpdateFromBEBulk].
     */
    suspend fun insertOrUpdateHHMFromBEBulk(entities: List<HouseholdMemberEntity>)

    suspend fun getHouseholdIdsByFhirIds(fhirIds: List<String>): Map<String, Long>

    suspend fun getPregnancyDetailByPatientId(hhmLocalId: Long): PregnancyDetail?

    suspend fun savePregnancyDetail(detail: PregnancyDetail): Long

    suspend fun getChildVisitDetailByPatientId(hhmLocalId: Long): ChildVisitDetail?

    suspend fun saveUnitMetric(list: ArrayList<UnitMetricEntity>)

    suspend fun getDosageFrequencyList(): List<DosageFrequency>

    suspend fun insertOrUpdateFollowUp(entities: List<FollowUp>)

    suspend fun deleteCompletedFollowUp()

    suspend fun getUserHealthFacility(isUserSite: Boolean): ArrayList<HealthFacilityEntity>

    suspend fun updateMemberDeceasedStatus(
        id: Long,
        status: Boolean,
    )

    suspend fun insertConsentForm(form: ConsentForm): Long

    suspend fun getConsentFormByType(type: String): ConsentForm?

    suspend fun deleteAllConsentForm()

    suspend fun updatePhoneNumberForMembersByCategory(
        householdId: Long,
        phoneNumber: String?,
        category: String,
    )

    suspend fun changeMemberDetailsToNotSynced(id: Long)

    suspend fun saveDivisions(divisions: List<DivisionEntity>)

    suspend fun getDivisions(countryId: Long): List<DivisionEntity>

    suspend fun deleteDivisions()

    suspend fun saveDistricts(districts: List<DistrictEntity>)

    suspend fun deleteDistricts()

    suspend fun saveChiefDoms(chiefdoms: List<ChiefDomEntity>)

    suspend fun deleteChiefDoms()

    suspend fun insertRiskFactor(riskFactorEntity: RiskFactorEntity)

    suspend fun getAllRiskFactorEntityList(): List<RiskFactorEntity>

    suspend fun deleteRiskFactor()

    suspend fun getNCDShortageReason(type: String): List<ShortageReasonEntity>

    suspend fun deleteNCDShortageReason()

    suspend fun saveNCDShortageReason(shortageReasonEntity: List<ShortageReasonEntity>)

    suspend fun getUnitList(type: String): List<UnitMetricEntity>

    suspend fun deleteUnitMetric()

    suspend fun saveDosageFrequencyList(list: ArrayList<DosageFrequency>)

    suspend fun deleteDosageFrequencyList()

    suspend fun getSymptomList(): List<SignsAndSymptomsEntity>

    suspend fun getAssessmentClinicalWorkflow(
        gender: String,
        name: String,
    ): List<NCDAssessmentClinicalWorkflow>

    suspend fun saveCultures(cultures: List<CulturesEntity>)

    suspend fun getCultures(): List<CulturesEntity>

    suspend fun deleteCultures()

    suspend fun updateMemberDeceasedReason(
        id: Long,
        status: Boolean,
        deceasedReason: String?,
    )

    suspend fun updatePregnantStatus(
        memberId: Long,
        isPregnant: Boolean,
    )

    suspend fun getOtherHouseholdExcludeTBPatient(
        householdId: Long,
        patientId: Long,
    ): List<HouseholdMemberEntity>

    suspend fun getHouseholdsCountBasedSubVillage(subVillageId: Long): Int

    suspend fun getDisabilityMembersCountForHousehold(householdId: Long): Int

    /**
     * Updates no of disabilities with actual count disability members for given household
     * where no of disabilities is less than actual members
     */
    suspend fun updateDisabilityPersonsCountIfUnderCounted(householdId: Long)

    suspend fun updateGuardianHhIds(): Int

    /**
     * Updates no of people with actual count of members in household
     * where no of people is less than actual members
     */
    suspend fun updateUndercountedHouseholds(): Int

    /**
     * Updates no of disabilities with actual count disability members in household
     * where no of disabilities is less than actual members
     */
    suspend fun updateUndercountedDisabilityHouseholds(): Int

    fun getServiceMembers(
        searchInput: String?,
        filterBySs: List<Long> = emptyList(),
        filterBySubVillages: List<Long> = emptyList(),
        staticFilter: ServiceStaticFilter,
        allowNullHousehold: Boolean = false,
        qrCode: String? = null,
        restrictExternalToSkCreator: Boolean = false,
    ): LiveData<List<HouseholdMemberWithTb>>

    /**
     * Returns counts for the given static filters in a single combined query.
     * Dynamic filters match [getServiceMembers].
     */
    suspend fun getServiceMemberCounts(
        filters: List<ServiceStaticFilter>,
        searchInput: String = "",
        filterBySs: List<Long> = emptyList(),
        filterBySubVillages: List<Long> = emptyList(),
        allowNullHousehold: Boolean = false,
        qrCode: String? = null,
        restrictExternalToSkCreator: Boolean = false,
    ): Map<ServiceStaticFilter, Int>

    suspend fun getMemberAssessmentHistory(
        memberFhirId: String?,
        memberId: Long?,
        visitDate: String?,
        serviceProvided: String?,
    ): MemberAssessmentHistoryEntity?

    /** Batch form of [getMemberAssessmentHistoryByEncounterId], keyed by encounterId. */
    suspend fun getAssessmentHistoriesByEncounterIds(encounterIds: List<String>): Map<String, MemberAssessmentHistoryEntity>

    /**
     * Every existing row that could match [getMemberAssessmentHistory]'s fallback (no encounterId)
     * for the given members, fetched once instead of one query per incoming row.
     */
    suspend fun getAssessmentHistoriesByMemberFhirIdsOrMemberIds(
        memberFhirIds: List<String>,
        memberIds: List<Long>,
    ): List<MemberAssessmentHistoryEntity>

    suspend fun getMemberAssessmentHistoryByEncounterId(encounterId: String): MemberAssessmentHistoryEntity?

    suspend fun getAssessmentHistoryByLocalAssessmentId(localAssessmentId: Long): MemberAssessmentHistoryEntity?

    suspend fun updateAssessmentHistoryEncounterId(
        id: Long,
        encounterId: String,
    )

    /**
     * Deletes [assessmentHistory] and rebuilds its member's pregnancy/child detail, which is folded
     * from the history rows.
     */
    suspend fun deleteMemberAssessmentHistory(assessmentHistory: MemberAssessmentHistoryEntity)

    suspend fun insertMemberAssessmentHistory(historyList: List<MemberAssessmentHistoryEntity>)

    /**
     * PROTOTYPE for UHIS-2678 - executes a pre-built list of chunked multi-row
     * `INSERT OR REPLACE ... VALUES (...), (...), ...` statements (see
     * [org.medtroniclabs.uhis.db.local.MemberAssessmentHistoryBulkInsertSql]), one execution per
     * chunk instead of one per row. Pure DB execution only - callers run the Gson-serialize/build-
     * SQL step and [rebuildPregnancyAndChildDetailForHistory] separately so each can be timed on
     * its own to find which sub-step actually dominates (UHIS-2678 follow-up investigation).
     */
    suspend fun executeMemberAssessmentHistoryBulkInsert(queries: List<SupportSQLiteQuery>)

    /**
     * Rebuilds [PregnancyDetail]/[ChildVisitDetail] rows for any mother/child-service rows in
     * [historyList]. Public (rather than folded into the insert call as before) so it can be timed
     * separately from the raw insert (UHIS-2678 follow-up investigation).
     *
     * [isFirstTimeSync] must be `true` only when [historyList] is guaranteed to be a member's
     * *entire* known assessment history, not merely a batch - only true on a genuine first-time
     * sync (this table wiped immediately beforehand), never on an incremental sync. When true, the
     * rebuild folds directly from [historyList] already held in memory - skipping
     * [rebuildPregnancyDetailForMembers]/[rebuildChildVisitDetailForMembers]'s DB read of this same
     * table, which would otherwise re-deserialize `observations` JSON we just finished serializing
     * moments earlier for the insert. When false (incremental sync, or the on-demand single-member
     * fetch path), a member's existing mother/child rows from earlier syncs are not in [historyList]
     * at all, so the DB read is required to fold a complete episode rather than a partial one.
     */
    suspend fun rebuildPregnancyAndChildDetailForHistory(
        historyList: List<MemberAssessmentHistoryEntity>,
        isFirstTimeSync: Boolean,
    )

    suspend fun deleteAllMemberAssessmentHistory()

    fun getMemberWithAssessmentHistory(memberId: Long): LiveData<MemberAssessmentHistoryResponse?>

    suspend fun getDashboardCounts(
        startDate: String?,
        endDate: String?,
        ssIds: List<Long>,
        subVillageIds: List<Long>,
        useEncounterSsFilter: Int = 0,
        includeNcd360Kpis: Int = 1,
    ): DashboardCountsRow

    suspend fun insertMemberAssessmentHistory(assessmentHistory: MemberAssessmentHistoryEntity): Long

    /**
     * Sets only `nextFollowUpDate` on the history row with [id]. No pregnancy/child detail rebuild:
     * neither rebuilder reads this column.
     */
    suspend fun updateMemberAssessmentHistoryNextFollowUpDate(
        id: Long,
        nextFollowUpDate: String?,
    )

    /**
     * Sets only `referralFacilityType` on the history row with [id]. No pregnancy/child detail
     * rebuild: neither rebuilder reads this column.
     */
    suspend fun updateMemberAssessmentHistoryReferralFacilityType(
        id: Long,
        referralFacilityType: String?,
    )

    suspend fun getLastServiceHistory(
        memberLocalId: Long,
        serviceTypeFor: String,
    ): MemberAssessmentHistoryEntity?

    /**
     * Latest pregnancy-related history row for [memberLocalId] across any of [serviceTypesFor] -
     * used to resolve the currently open pregnancy episode id at save time, independent of
     * `PregnancyDetail`.
     */
    suspend fun getLatestMemberAssessmentHistoryByMemberLocalIdAndTypes(
        memberLocalId: Long,
        serviceTypesFor: List<String>,
    ): MemberAssessmentHistoryEntity?

    suspend fun getTodayServiceHistory(
        memberLocalId: Long,
        serviceTypeFor: String,
    ): List<MemberAssessmentHistoryEntity>

    suspend fun mutateAssessmentHistoryVisitDate(
        memberId: Long,
        noOfDays: Int,
    )

    suspend fun getVillageList(selectedParent: Long): List<VillageEntity>

    suspend fun updateSequenceCode(
        villageId: Long,
        newSequenceCode: Long,
    )

    suspend fun getShortageReason(type: String): List<ShortageReasonEntity>

    suspend fun getDiagnosis(
        gender: ArrayList<String>,
        type: ArrayList<String>,
    ): List<DiagnosisEntity>

    suspend fun getSymptomsListByType(type: String): List<SymptomEntity>

    suspend fun getHealthFacilitiesByType(type: String): List<HealthFacilityEntity>

    suspend fun saveDiagnosis(diseaseEntityList: ArrayList<DiagnosisEntity>)

    suspend fun deleteDiagnosisList()

    suspend fun getAllChiefDoms(): List<ChiefDomEntity>

    suspend fun getChiefdomById(chiefdomId: Long): ChiefDomEntity?

    suspend fun getChiefDomsByDistrictId(districtId: Long): List<ChiefDomEntity>

    suspend fun getAllDistricts(): List<DistrictEntity>

    suspend fun getSubVillage(villageId: Long): List<SubVillageEntity>

    suspend fun getSubVillage(villageIds: List<Long>): List<SubVillageEntity>

    suspend fun getMemberByQRCode(
        qrCode: String,
        memberId: Long?,
    ): List<HouseholdMemberEntity>

    suspend fun getLatestMemberServiceBAfterServiceA(
        memberId: Long,
        serviceA: String,
        serviceB: String,
    ): MemberAssessmentHistoryEntity?

    suspend fun getFollowupCall(
        followUpId: Long,
        callDate: String,
        userId: String,
    ): FollowUpCall?

    suspend fun insertFollowUpCall(followUpCall: FollowUpCall)

    suspend fun insertFollowUpCall(followUpCalls: List<FollowUpCall>)

    suspend fun getMembersFromAssessmentHistoryWhoReceivedNCD(): List<Long>
}

/** Statuses the unsynced counts cover by default: rows waiting for, or retrying, an upload. */
internal val defaultUnSyncedStatuses = listOf(OfflineSyncStatus.NotSynced.name, OfflineSyncStatus.NetworkError.name)
