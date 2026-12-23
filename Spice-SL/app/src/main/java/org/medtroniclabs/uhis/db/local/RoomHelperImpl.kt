package org.medtroniclabs.uhis.db.local

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.map
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.medtroniclabs.uhis.app.analytics.db.AnalyticsRepository
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.FollowUpPatientModel
import org.medtroniclabs.uhis.data.offlinesync.model.AssessmentDetails
import org.medtroniclabs.uhis.data.offlinesync.model.HouseHold
import org.medtroniclabs.uhis.data.offlinesync.model.HouseHoldMember
import org.medtroniclabs.uhis.data.offlinesync.model.HouseholdMemberWithTb
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineConstant.OFFLINE_SYNC_TAG
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineSyncStatus
import org.medtroniclabs.uhis.data.offlinesync.utils.TxnIds
import org.medtroniclabs.uhis.db.SpiceDataBase
import org.medtroniclabs.uhis.db.dao.AssessmentDAO
import org.medtroniclabs.uhis.db.dao.ChildVisitDetailDao
import org.medtroniclabs.uhis.db.dao.ConsentFormDao
import org.medtroniclabs.uhis.db.dao.FollowUpCallsDao
import org.medtroniclabs.uhis.db.dao.FollowUpDao
import org.medtroniclabs.uhis.db.dao.HouseholdDAO
import org.medtroniclabs.uhis.db.dao.HouseholdSortOrder
import org.medtroniclabs.uhis.db.dao.MemberAssessmentHistoryDao
import org.medtroniclabs.uhis.db.dao.MemberDAO
import org.medtroniclabs.uhis.db.dao.MetaDataDAO
import org.medtroniclabs.uhis.db.dao.PregnancyDetailDao
import org.medtroniclabs.uhis.db.dao.RiskFactorDAO
import org.medtroniclabs.uhis.db.dao.ShortageReasonDao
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
import org.medtroniclabs.uhis.db.entity.EntitiesName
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
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH
import org.medtroniclabs.uhis.ui.boarding.MenuTypeEnums
import org.medtroniclabs.uhis.ui.followup.FollowUpDefinedParams
import timber.log.Timber
import javax.inject.Inject

class RoomHelperImpl @Inject constructor(
    private val householdDAO: HouseholdDAO,
    private val memberDAO: MemberDAO,
    private val assessmentDAO: AssessmentDAO,
    private val metaDataDAO: MetaDataDAO,
    private val followUpDao: FollowUpDao,
    private val followUpCallsDao: FollowUpCallsDao,
    private val pregnancyDetailDao: PregnancyDetailDao,
    private val consentFormDao: ConsentFormDao,
    private val riskFactorDAO: RiskFactorDAO,
    private val shortageReasonDao: ShortageReasonDao,
    private val memberAssessmentHistoryDao: MemberAssessmentHistoryDao,
    private val childVisitDetailDao: ChildVisitDetailDao,
    private val spiceDataBase: SpiceDataBase,
    private val analyticsRepository: AnalyticsRepository,
) : RoomHelper {
    /**
     * Runs [block] as one Room transaction, so a caller making several separate DAO calls (e.g. a
     * sync batch's household/member/assessment-history writes) commits once instead of once per
     * call. No journal mode is set explicitly, so Room's `AUTOMATIC` default applies: WAL where
     * available, but a plain rollback journal on any device Android classifies as low-RAM - and on
     * a rollback journal, each separate transaction pays a full commit/fsync that a shared
     * transaction pays only once (UHIS-2676 investigation).
     */
    override suspend fun <T> runInTransaction(block: suspend () -> T): T = spiceDataBase.withTransaction(block)

    override suspend fun saveHouseHoldEntry(householdEntity: HouseholdEntity): Long = householdDAO.insertHouseHold(householdEntity)

    override suspend fun updateHousehold(householdEntity: HouseholdEntity) = householdDAO.updateHouseHold(householdEntity)

    override suspend fun getHouseHoldDetailsById(houseHoldId: Long): HouseholdEntity = householdDAO.getHouseHoldDetailsById(houseHoldId)

    override suspend fun getHouseHoldDetailsByIdWithActiveSs(houseHoldId: Long): HouseholdEntity = householdDAO.getHouseHoldDetailsByIdWithActiveSs(houseHoldId)

    override suspend fun registerMember(householdMemberEntity: HouseholdMemberEntity): Long = memberDAO.insertMember(householdMemberEntity)

    override suspend fun getAllHouseHoldMemberList(houseHoldId: Long): ArrayList<HouseholdMemberEntity> =
        ArrayList(memberDAO.getAllHouseHoldMemberList(houseHoldId))

    override suspend fun getMemberDetailsByID(memberId: Long): HouseholdMemberEntity = memberDAO.getMemberDetailsById(memberId)

    override suspend fun getMemberDetailsByIdWithActiveSs(memberId: Long): HouseholdMemberEntity = memberDAO.getMemberDetailsByIdWithActiveSs(memberId)

    override suspend fun getMemberCountPerHouseHold(householdId: Long): Int = memberDAO.getMemberCountPerHouseHold(householdId)

    override suspend fun getAllNationalIds(idType: String): List<String> = memberDAO.getAllNationalIds(idType)

    override suspend fun getAllUnSyncedHouseHolds(hhIds: List<String>): List<HouseHold> = householdDAO.getAllUnSyncedHouseHolds(hhIds)

    override suspend fun getAllUnSyncedHouseHoldMembers(
        houseHoldId: Long,
        memberIds: List<Long>,
    ): List<HouseHoldMember> = memberDAO.getAllUnSyncedHouseHoldMembers(houseHoldId, memberIds)

    override suspend fun getOtherHouseholdMembers(memberIds: List<String>): List<HouseHoldMember> = memberDAO.getOtherHouseholdMembers(memberIds)

    override suspend fun saveAssessment(assessmentEntity: AssessmentEntity): Long = assessmentDAO.insertAssessment(assessmentEntity)

    override suspend fun updateOtherAssessmentDetails(assessmentEntity: AssessmentEntity) = assessmentDAO.updateOtherAssessmentDetails(assessmentEntity)

    override suspend fun updateAssessmentSyncStatus(
        id: Long,
        syncStatus: String,
    ) = assessmentDAO.updateSyncStatus(id, syncStatus)

    override suspend fun promoteDraftAssessmentsToNotSynced() =
        assessmentDAO.updateSyncStatusForAll(OfflineSyncStatus.Draft.name, OfflineSyncStatus.NotSynced.name)

    override suspend fun getSymptomListByType(type: String): List<SignsAndSymptomsEntity> = assessmentDAO.getSymptomListByType(type)

    override suspend fun saveHealthFacility(healthFacilityEntityList: HealthFacilityEntity) {
        metaDataDAO.insertHealthFacility(healthFacilityEntityList)
    }

    override suspend fun updateHeadCountIfUnderCounted(householdId: Long) = householdDAO.updateHeadCountIfUnderCounted(householdId, txnId = TxnIds.new())

    override suspend fun updateHouseholdTxnId(
        id: Long,
        txnId: String,
    ) {
        householdDAO.updateTxnId(id, txnId)
    }

    override suspend fun updateMemberTxnId(
        id: Long,
        txnId: String,
    ) {
        memberDAO.updateTxnId(id, txnId)
    }

    override suspend fun updateAssessmentTxnId(
        id: Long,
        txnId: String,
    ) {
        assessmentDAO.updateTxnId(id, txnId)
    }

    override suspend fun updateFollowUpTxnId(
        referenceId: Long,
        txnId: String,
    ) {
        followUpDao.updateTxnId(referenceId, txnId)
    }

    override suspend fun deleteAllHealthFacility() {
        metaDataDAO.deleteAllHealthFacility()
    }

    override suspend fun saveVillage(villageEntityList: List<VillageEntity>) {
        metaDataDAO.insertVillages(villageEntityList)
    }

    override suspend fun getAllVillageEntity(): List<VillageEntity> = metaDataDAO.getVillages()

    override suspend fun getAllLinkedVillageEntity(): List<VillageEntity> = metaDataDAO.getLinkedVillages(SecuredPreference.getTenantId())

    override suspend fun saveSubVillages(subVillageEntityList: List<SubVillageEntity>) {
        metaDataDAO.insertSubVillages(subVillageEntityList)
    }

    override suspend fun deleteAllSubVillages() {
        metaDataDAO.deleteAllSubVillages()
    }

    override suspend fun saveShasthyaShebikas(shasthyaShebikaEntityList: List<ShasthyaShebikaEntity>) {
        metaDataDAO.insertShasthyaShebikas(shasthyaShebikaEntityList)
    }

    override suspend fun deleteAllShasthyaShebikas() {
        metaDataDAO.deleteAllShasthyaShebikas()
    }

    override suspend fun getShasthyaShebikaByShasthyaKormiId(shasthyaKormiId: Long): List<ShasthyaShebikaEntity> =
        metaDataDAO.getShasthyaShebikaByShasthyaKormiId(shasthyaKormiId)

    override suspend fun getShasthyaShebikaById(id: Long): ShasthyaShebikaEntity? = metaDataDAO.getShasthyaShebikaById(id)

    override suspend fun saveShasthyaKormis(shasthyaKormiEntityList: List<ShasthyaKormiEntity>) {
        metaDataDAO.insertShasthyaKormis(shasthyaKormiEntityList)
    }

    override suspend fun deleteAllShasthyaKormis() {
        metaDataDAO.deleteAllShasthyaKormis()
    }

    override suspend fun getAllShasthyaKormis(): List<ShasthyaKormiEntity> = metaDataDAO.getAllShasthyaKormis()

    override suspend fun insertShasthyaKormiLinkedVillages(linkedVillages: List<ShasthyaKormiLinkedVillageEntity>) {
        metaDataDAO.insertShasthyaKormiLinkedVillages(linkedVillages)
    }

    override suspend fun deleteAllShasthyaKormiLinkedVillages() {
        metaDataDAO.deleteAllShasthyaKormiLinkedVillages()
    }

    override suspend fun insertShasthyaShebikaLinkedVillages(linkedVillages: List<ShasthyaShebikaLinkedVillageEntity>) {
        metaDataDAO.insertShasthyaShebikaLinkedVillages(linkedVillages)
    }

    override suspend fun deleteAllShasthyaShebikaLinkedVillages() {
        metaDataDAO.deleteAllShasthyaShebikaLinkedVillages()
    }

    override suspend fun getSubVillagesByShasthyaShebikaId(shasthyaShebikaId: Long): List<SubVillageEntity> =
        metaDataDAO.getSubVillagesByShasthyaShebikaId(shasthyaShebikaId)

    override suspend fun getSubVillagesByShasthyaShebikaIds(shasthyaShebikaIds: List<Long>): List<SubVillageEntity> =
        metaDataDAO.getSubVillagesByShasthyaShebikaIds(shasthyaShebikaIds)

    /**
     * Delegates to [MetaDataDAO.getClinicalWorkflowId]
     */
    override suspend fun getClinicalWorkflowId(
        gender: String,
        age: Int,
    ): List<NCDAssessmentClinicalWorkflow> = metaDataDAO.getClinicalWorkflowId(gender, age, MenuTypeEnums.assessment.name)

    override suspend fun deleteAllVillages() {
        metaDataDAO.deleteAllVillages()
    }

    override suspend fun deleteAllHouseholds() {
        householdDAO.deleteAllHouseholds()
    }

    override suspend fun deleteAllHouseholdMembers() {
        memberDAO.deleteAllHouseholdMembers()
    }

    override suspend fun saveMenus(menuEntity: MenuEntity) {
        metaDataDAO.insertMenus(menuEntity)
    }

    override suspend fun saveClinicalWorkflows(clinicalWorkflows: List<ClinicalWorkflowEntity>) = metaDataDAO.saveClinicalWorkflows(clinicalWorkflows)

    override suspend fun deleteAllClinicalWorkflow() = metaDataDAO.deleteAllClinicalWorkflow()

    override suspend fun saveForms(forms: List<FormEntity>) = metaDataDAO.saveForms(forms)

    override suspend fun deleteAllForms() = metaDataDAO.deleteAllForms()

    override suspend fun replaceForms(forms: List<FormEntity>) = metaDataDAO.replaceForms(forms)

    override suspend fun replaceClinicalWorkflows(
        workflows: List<ClinicalWorkflowEntity>,
        conditions: List<ClinicalWorkflowConditionEntity>,
    ) = metaDataDAO.replaceClinicalWorkflows(workflows, conditions)

    override suspend fun insertSymptoms(symptomEntity: List<SignsAndSymptomsEntity>) {
        metaDataDAO.insertSymptoms(symptomEntity)
    }

    override suspend fun deleteAllSymptoms() {
        metaDataDAO.deleteAllSymptoms()
    }

    override suspend fun getFormData(formType: String): FormEntity = metaDataDAO.getFormData(formType)

    override suspend fun getFormEntityOrNull(formType: String): FormEntity? = metaDataDAO.getFormEntityOrNull(formType)

    override suspend fun replaceMenus(menus: List<MenuEntity>) = metaDataDAO.replaceMenus(menus)

    override suspend fun deleteAllMenus() {
        metaDataDAO.deleteAllMenus()
    }

    override suspend fun saveUserProfileDetails(userProfileEntity: UserProfileEntity) {
        metaDataDAO.insertUserProfileDetails(userProfileEntity)
    }

    override suspend fun deleteAllUserProfileDetails() {
        metaDataDAO.deleteAllUserProfileDetails()
    }

    override suspend fun getMenus(): List<MenuEntity> = metaDataDAO.getMenus()

    override suspend fun getUserProfile(): UserProfileEntity = metaDataDAO.getUserProfile()

    override suspend fun getVillageByID(villageId: Long): VillageEntity? = metaDataDAO.getVillageByID(villageId)

    override suspend fun getMenuForClinicalWorkflows(): List<ClinicalWorkflowEntity> = metaDataDAO.getMenuForClinicalWorkflows()

    override suspend fun deleteClinicalWorkflowConditions() {
        metaDataDAO.deleteClinicalWorkflowConditions()
    }

    override suspend fun insertClinicalWorkflowConditions(clinicalWorkflowConditions: List<ClinicalWorkflowConditionEntity>) {
        metaDataDAO.insertClinicalWorkflowConditions(clinicalWorkflowConditions)
    }

    override suspend fun getMemberClinicalProfileById(memberId: Long): MemberClinicalProfileModel = memberDAO.getMemberClinicalProfileById(memberId)

    override suspend fun updateFhirId(
        tableName: String,
        id: String,
        fhirId: String?,
        status: String,
    ): Int {
        val localId = id.toLongOrNull()
        if (localId == null) {
            Timber.tag(OFFLINE_SYNC_TAG).w("Ignoring %s status - referenceId '%s' is not a local row id", tableName, id)
            return 0
        }

        // Dispatch by type instead of interpolating the name into raw SQL. Every entity type the
        // device uploads is handled here; the backend's status response also carries join and
        // bookkeeping types (HouseholdMemberMap, MemberAssessmentFollowUpMap) that have no local
        // table at all. Under the old raw statement those - and FollowUp, whose columns are named
        // differently - would have thrown mid-loop and aborted every entity after them.
        return when (tableName) {
            EntitiesName.HOUSEHOLD -> {
                householdDAO.updateHouseholdFhirId(localId, fhirId, status)
            }

            EntitiesName.HOUSEHOLD_MEMBER -> {
                stampHouseholdMemberFhirId(localId, fhirId, status)
            }

            EntitiesName.ASSESSMENT -> {
                assessmentDAO.updateAssessmentFhirId(localId, fhirId, status)
            }

            EntitiesName.FOLLOW_UP -> {
                // There is nothing to stamp here: a follow-up only ever reaches the device from
                // the backend, so it already carries the backend id, and the status response's
                // fhirId is null because a follow-up is not a FHIR resource. Only the status
                // settles - but which column the incoming referenceId names depends on it: the
                // backend swaps in its own id only once the create/update succeeds, so a Failed
                // result still carries the device's local referenceId. The query keys off the
                // status for that reason. See FollowUpDao.updateFollowUpSyncStatus.
                followUpDao.updateFollowUpSyncStatus(localId, status)
            }

            else -> {
                Timber.tag(OFFLINE_SYNC_TAG).d("No local table for entity type '%s' - nothing to stamp", tableName)
                0
            }
        }
    }

    /**
     * Stamps member fhir id from status. If another local row already holds that fhir id
     * (download duplicate), remap local-id child links onto the status referenceId row,
     * delete the duplicate, then stamp — so UNIQUE does not fire and the batch can finish
     * polling.
     */
    private suspend fun stampHouseholdMemberFhirId(
        localId: Long,
        fhirId: String?,
        status: String,
    ): Int {
        if (fhirId.isNullOrBlank()) {
            return memberDAO.updateMemberFhirId(localId, fhirId, status)
        }

        var deletedDuplicateId: Long? = null
        val rowsChanged = spiceDataBase.withTransaction {
            val other = memberDAO.getByUniqueField(fhirId)
            if (other == null || other.id == localId) {
                return@withTransaction memberDAO.updateMemberFhirId(localId, fhirId, status)
            }
            // Never delete the fhir holder if the status referenceId row is already gone.
            val kept = memberDAO.getMemberByIdOrNull(localId)
            if (kept == null) {
                return@withTransaction 0
            }

            memberAssessmentHistoryDao.remapMemberId(other.id, localId)
            assessmentDAO.remapHouseholdMemberLocalId(other.id, localId)
            pregnancyDetailDao.remapHouseholdMemberLocalId(other.id, localId)
            childVisitDetailDao.remapHouseholdMemberLocalId(other.id, localId)
            memberDAO.remapMemberLocalIdReferences(other.id, localId)

            // Server patient id lives on the download duplicate. Keep it when the status row
            // has none, before that duplicate is deleted.
            other.patientId?.takeIf { it.isNotBlank() && kept.patientId.isNullOrBlank() }?.let { serverPatientId ->
                memberDAO.copyPatientIdIfEmpty(localId, serverPatientId)
            }

            carryDuplicateMemberEdit(kept, other)
            memberDAO.deleteMemberById(other.id)
            deletedDuplicateId = other.id

            memberDAO.updateMemberFhirId(localId, fhirId, status)
        }

        deletedDuplicateId?.let { duplicateId ->
            analyticsRepository.logEvent(
                eventName = AnalyticsDefinedParams.OFFLINE_SYNC_MEMBER_FHIR_DUPLICATE_RESOLVED,
                isCompleted = true,
                additionalParams = mapOf(
                    AnalyticsDefinedParams.SYNC_LOCAL_REFERENCE_ID to localId.toString(),
                    AnalyticsDefinedParams.SYNC_DUPLICATE_MEMBER_ID to duplicateId.toString(),
                    AnalyticsDefinedParams.SYNC_FHIR_ID to fhirId,
                ),
            )
        }
        return rowsChanged
    }

    /**
     * Copies a NotSynced edit from the download duplicate onto the row we keep.
     *
     * A death already on the kept row stays dead. If both rows are NotSynced, the newer
     * updatedAt supplies the other fields. If only the duplicate is NotSynced, its
     * user-editable fields are copied. Household linkage is left on the kept row.
     */
    private suspend fun carryDuplicateMemberEdit(
        kept: HouseholdMemberEntity,
        duplicate: HouseholdMemberEntity,
    ) {
        if (duplicate.sync_status != OfflineSyncStatus.NotSynced) return
        val bothNotSynced = kept.sync_status == OfflineSyncStatus.NotSynced
        if (bothNotSynced && kept.updatedAt > duplicate.updatedAt) return

        val keptDeceased = !kept.isActive
        val duplicateDeceased = !duplicate.isActive
        memberDAO.carryMemberEdit(
            id = kept.id,
            name = duplicate.name,
            phoneNumber = duplicate.phoneNumber,
            phoneNumberCategory = duplicate.phoneNumberCategory,
            dateOfBirth = duplicate.dateOfBirth,
            gender = duplicate.gender,
            isActive = if (keptDeceased) false else duplicate.isActive,
            deceasedReason = if (keptDeceased && !duplicateDeceased) kept.deceasedReason else duplicate.deceasedReason,
            motherReferenceId = duplicate.motherReferenceId,
            latitude = duplicate.latitude,
            longitude = duplicate.longitude,
            idType = duplicate.idType,
            nationalId = duplicate.nationalId,
            isHouseholdHead = duplicate.isHouseholdHead,
            guardianId = duplicate.guardianId,
            guardianFhirId = duplicate.guardianFhirId,
            maritalStatus = duplicate.maritalStatus,
            disability = duplicate.disability,
            qrCode = duplicate.qrCode,
            syncStatus = OfflineSyncStatus.NotSynced,
            updatedAt = duplicate.updatedAt,
            txnId = duplicate.txnId,
        )
    }

    override fun getFilteredHouseholdsLiveData(
        searchInput: String,
        filterByVillage: List<Long>,
        filterBySs: List<Long>,
        filterBySubVillages: List<Long>,
        filterByHhIds: List<Long>,
        sortOrder: HouseholdSortOrder,
    ): LiveData<List<HouseHoldEntityWithLastActivity>> =
        householdDAO.getHouseholdsWithLastActivity(
            searchTerm = searchInput,
            villageIds = filterByVillage,
            shasthyaShebikaIds = filterBySs,
            subVillageIds = filterBySubVillages,
            hhIds = filterByHhIds,
            sortOrder = sortOrder,
        )

    override suspend fun getUnSyncedHouseholdCount(syncStatus: List<String>): Int = householdDAO.getUnSyncedCount(syncStatus)

    override suspend fun getUnSyncedHouseholdMemberCount(syncStatus: List<String>): Int = memberDAO.getUnSyncedCount(syncStatus)

    override suspend fun getNearestHealthFacility(): List<HealthFacilityEntity> = metaDataDAO.getNearestHealthFacility()

    override suspend fun getPatientVisitCountByType(
        type: String,
        hhmLocalId: Long,
    ): MemberClinicalEntity? =
        when (type) {
            RMNCH.ANC -> pregnancyDetailDao.getAncDetail(hhmLocalId)
            RMNCH.PNC -> pregnancyDetailDao.getPncDetail(hhmLocalId)
            else -> childVisitDetailDao.getChildVisitDetail(hhmLocalId)
        }

    override suspend fun getHouseholdMemberIdByFhirId(fhirId: String?): Long? =
        if (fhirId != null) {
            memberDAO.getHouseholdMemberIdByFhirId(fhirId)
        } else {
            null
        }

    override suspend fun getHouseholdMemberIdsByFhirIds(fhirIds: List<String>): Map<String, Long> =
        if (fhirIds.isEmpty()) emptyMap() else memberDAO.getHouseholdMemberIdsByFhirIds(fhirIds)

    override suspend fun getAssessmentMemberDetails(id: Long): AssessmentMemberDetails = memberDAO.getAssessmentMemberDetails(id)

    override suspend fun getOtherUnSyncedAssessments(addedAssessmentIds: List<String>): List<AssessmentDetails> =
        assessmentDAO.getOtherUnSyncedAssessments(addedAssessmentIds)

    override suspend fun getUnSyncedAssessmentByHHMId(hhmId: Long): List<AssessmentDetails> = assessmentDAO.getUnSyncedAssessmentByHHMId(hhmId)

    override suspend fun getUnSyncedAssessmentCount(syncStatus: List<String>): Int = assessmentDAO.getUnSyncedCount(syncStatus)

    override suspend fun deleteAllFollowUps() {
        followUpDao.deleteAllFollowUps()
    }

    override fun getFollowUpPatientListLiveData(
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
        fromDate: String,
        toDate: String,
        screeningRetryAttempts: Int,
        remainingAttempt: Int?,
        callStatus: String?,
        cvdRisk: String?,
        riskStatus: String?,
        daysSinceLastCall: String?,
        sortOrder: FollowUpSortOrder,
    ): LiveData<List<FollowUpPatientModel>> {
        if (type == FollowUpDefinedParams.FU_TYPE_REFERRED) {
            return followUpDao.getReferredFollowUpPatientListLiveData(
                type = type,
                search = search,
                villageIds = villageIds,
                villageIdsSize = villageIdsSize,
                ncdSelectedReason = ncdSelectedReason,
                ncdSelectedReferralTo = ncdSelectedReferralTo,
                screeningRetryAttempts = screeningRetryAttempts,
                remainingAttempt = remainingAttempt,
                callStatus = callStatus,
                cvdRisk = cvdRisk,
                riskStatus = riskStatus,
                daysSinceLastCall = daysSinceLastCall,
                sortOrder = sortOrder,
            )
        } else {
            return followUpDao.getOtherFollowUpPatientListLiveData(
                type = type,
                search = search,
                shashthyaShebikaIds = shashthyaShebikaIds,
                shashthyaShebikaIdsSize = shashthyaShebikaIdsSize,
                villageIds = villageIds,
                villageIdsSize = villageIdsSize,
                selectedReferralReasonTypes = selectedReferralReasonTypes,
                selectedReferralReasonTypesSize = selectedReferralReasonTypesSize,
                fromDate = fromDate,
                toDate = toDate,
                screeningRetryAttempts = screeningRetryAttempts,
            )
        }
    }

    override suspend fun getAllSubVillageIds(): List<Long> = metaDataDAO.getSubVillageIds()

    override suspend fun deleteAllPregnancyDetails() {
        pregnancyDetailDao.deleteAllPregnancyDetails()
        childVisitDetailDao.deleteAllChildVisitDetails()
    }

    override suspend fun rebuildPregnancyDetailForMember(memberLocalId: Long) = rebuildPregnancyDetailForMembers(listOf(memberLocalId))

    /**
     * Rebuilds [PregnancyDetail] for every member in [memberLocalIds] in a handful of queries
     * total, not one round trip per member: one history query and one fhir-id lookup for the
     * whole batch, folded per member in Kotlin, then one existing-row lookup and one batch insert
     * for every resulting episode. This is what keeps a large sync's rebuild fast - see
     * `docs/pregnancy-detail-rebuild-implementation-plan.md`.
     */
    override suspend fun rebuildPregnancyDetailForMembers(memberLocalIds: List<Long>) {
        val ids = memberLocalIds.distinct()
        if (ids.isEmpty()) return

        val history = memberAssessmentHistoryDao.getMemberAssessmentHistoryByMemberLocalIdsAndTypes(
            ids,
            PregnancyDetailRebuilder.MOTHER_SERVICE_TYPES.map { it.lowercase() },
        )
        if (history.isEmpty()) return

        val memberFhirIds = memberDAO.getMemberFhirIdsByLocalIds(ids)
        val details = history
            .groupBy { it.memberId }
            .flatMap { (memberId, rows) ->
                if (memberId == null) emptyList() else PregnancyDetailRebuilder.rebuildMotherEpisodes(memberId, memberFhirIds[memberId], rows)
            }
        pregnancyDetailDao.upsertAllByEpisodeId(details)
    }

    override suspend fun rebuildChildVisitDetailForMember(memberLocalId: Long) = rebuildChildVisitDetailForMembers(listOf(memberLocalId))

    /**
     * Batch form of the child-side rebuild, same shape as [rebuildPregnancyDetailForMembers].
     */
    override suspend fun rebuildChildVisitDetailForMembers(memberLocalIds: List<Long>) {
        val ids = memberLocalIds.distinct()
        if (ids.isEmpty()) return

        val history = memberAssessmentHistoryDao.getMemberAssessmentHistoryByMemberLocalIdsAndTypes(
            ids,
            PregnancyDetailRebuilder.CHILD_SERVICE_TYPES.map { it.lowercase() },
        )
        if (history.isEmpty()) return

        val details = history
            .groupBy { it.memberId }
            .flatMap { (memberId, rows) -> if (memberId == null) emptyList() else PregnancyDetailRebuilder.rebuildChildEpisodes(memberId, rows) }
        childVisitDetailDao.upsertAllByEpisodeId(details)
    }

    /**
     * First-time-sync-only counterpart to [rebuildPregnancyDetailForMembers] - folds directly from
     * [motherRows] (already in memory, already deserialized) instead of re-reading and
     * re-deserializing this same data back out of [memberAssessmentHistoryDao]. Only correct when
     * [motherRows] is a member's entire mother-side history, which the caller
     * ([rebuildPregnancyAndChildDetailForHistory]) guarantees for `isFirstTimeSync = true`.
     */
    private suspend fun rebuildPregnancyDetailFromRows(motherRows: List<MemberAssessmentHistoryEntity>) {
        if (motherRows.isEmpty()) return
        val ids = motherRows.mapNotNull { it.memberId }.distinct()
        val memberFhirIds = memberDAO.getMemberFhirIdsByLocalIds(ids)
        val details = motherRows
            .groupBy { it.memberId }
            .flatMap { (memberId, rows) ->
                if (memberId == null) emptyList() else PregnancyDetailRebuilder.rebuildMotherEpisodes(memberId, memberFhirIds[memberId], rows)
            }
        pregnancyDetailDao.upsertAllByEpisodeId(details)
    }

    /** First-time-sync-only counterpart to [rebuildChildVisitDetailForMembers]; see [rebuildPregnancyDetailFromRows]. */
    private suspend fun rebuildChildVisitDetailFromRows(childRows: List<MemberAssessmentHistoryEntity>) {
        if (childRows.isEmpty()) return
        val details = childRows
            .groupBy { it.memberId }
            .flatMap { (memberId, rows) -> if (memberId == null) emptyList() else PregnancyDetailRebuilder.rebuildChildEpisodes(memberId, rows) }
        childVisitDetailDao.upsertAllByEpisodeId(details)
    }

    override suspend fun addCallHistory(
        followUp: FollowUp,
        history: FollowUpCall,
    ) {
        insertFollowUpCall(history)
        followUpDao.insertFollowUp(followUp)
    }

    override suspend fun saveFollowUpWithCall(
        followUp: FollowUp,
        call: FollowUpCall,
    ) {
        spiceDataBase.withTransaction {
            val referenceId = followUpDao.insertFollowUp(followUp)
            followUpCallsDao.insertFollowUpCall(call.copy(followUpId = referenceId))
        }
    }

    override suspend fun getFollowUpsByMemberIds(
        type: String,
        memberIds: List<String>,
        allMembers: Boolean,
    ): List<FollowUp> = if (memberIds.isEmpty() && !allMembers) emptyList() else followUpDao.getFollowUpsByMemberIds(type, memberIds, allMembers)

    // Chunked to stay under SQLite's default limit of 999 bound parameters.
    override suspend fun getFollowUpCallsByFollowUpIds(followUpIds: List<Long>): List<FollowUpCall> =
        followUpIds.chunked(FOLLOW_UP_CALL_LOOKUP_CHUNK_SIZE).flatMap { followUpCallsDao.getFollowUpCallsByFollowUpIds(it) }

    override suspend fun deleteFollowUpsCalledBefore(
        type: String,
        calledBefore: Long,
    ) = followUpDao.deleteFollowUpsCalledBefore(type, calledBefore)

    override suspend fun getAllFollowUpRequests(): List<FollowUp> = followUpDao.getAllFollowUps()

    override suspend fun getAllFollowUpCalls(id: Long): List<FollowUpCall> = followUpCallsDao.getAllFollowUpCalls(id)

    override suspend fun getFollowUpById(id: Long): FollowUp? = followUpDao.getFollowUpDetailsById(id)

    override suspend fun deleteAllFollowUpCalls() = followUpCallsDao.deleteAllFollowUpCalls()

    override suspend fun getUnSyncedFollowUpCount(syncStatus: List<String>): Int = followUpDao.getUnSyncedCount(syncStatus)

    override suspend fun deleteAllAssessments() = assessmentDAO.deleteAllAssessments()

    override fun getAllHouseHoldMembersLiveData(hhId: Long): LiveData<List<HouseholdMemberWithTb>> = memberDAO.getAllHouseHoldMembersLiveData(hhId)

    override suspend fun insertOrUpdateHHFromBE(entities: List<HouseholdEntity>): List<Long> = householdDAO.insertOrUpdateFromBE(entities)

    override suspend fun insertOrUpdateHHMFromBE(entity: HouseholdMemberEntity): Long = memberDAO.insertOrUpdateFromBE(entity)

    override suspend fun insertOrUpdateHHMFromBE(entities: List<HouseholdMemberEntity>): List<Long> = memberDAO.insertOrUpdateFromBE(entities)

    override suspend fun insertOrUpdateHHMFromBEBulk(entities: List<HouseholdMemberEntity>) = memberDAO.insertOrUpdateFromBEBulk(entities)

    override suspend fun getHouseholdIdsByFhirIds(fhirIds: List<String>): Map<String, Long> =
        if (fhirIds.isEmpty()) emptyMap() else householdDAO.getHouseholdIdsByFhirIds(fhirIds).associate { it.fhirId to it.id }

    override suspend fun changeHouseholdStatus(
        idList: List<String>,
        syncStatus: String,
    ) {
        householdDAO.updateInProgress(idList, syncStatus)
    }

    override suspend fun changeHouseholdMemberStatus(
        idList: List<String>,
        syncStatus: String,
    ) {
        memberDAO.updateInProgress(idList, syncStatus)
    }

    override suspend fun changeAssessmentStatus(
        idList: List<String>,
        syncStatus: String,
    ) {
        assessmentDAO.updateInProgress(idList, syncStatus)
    }

    override suspend fun changeFollowUpStatus(
        idList: List<Long>,
        syncStatus: String,
    ) {
        followUpDao.updateInProgress(idList, syncStatus)
    }

    override suspend fun getPregnancyDetailByPatientId(hhmLocalId: Long): PregnancyDetail? = pregnancyDetailDao.getPregnancyDetailByPatientId(hhmLocalId)

    override suspend fun savePregnancyDetail(detail: PregnancyDetail): Long = pregnancyDetailDao.savePregnancyDetail(detail)

    override suspend fun getChildVisitDetailByPatientId(hhmLocalId: Long): ChildVisitDetail? = childVisitDetailDao.getByHouseholdMemberLocalId(hhmLocalId)

    override suspend fun insertOrUpdateFollowUp(entities: List<FollowUp>) {
        followUpDao.insertOrUpdateFromBE(entities)
    }

    override suspend fun deleteCompletedFollowUp() {
        followUpDao.deleteCompletedFollowUp()
    }

    override suspend fun getUserHealthFacility(isUserSite: Boolean): ArrayList<HealthFacilityEntity> = ArrayList(metaDataDAO.getUserHealthFacility(isUserSite))

    override suspend fun updateMemberDeceasedStatus(
        id: Long,
        status: Boolean,
    ) {
        memberDAO.updateMemberDeceasedStatus(id, status, OfflineSyncStatus.NotSynced, txnId = TxnIds.new())
    }

    override suspend fun changeFollowUpCallStatus(
        idList: List<Long>,
        isSynced: Int,
    ) {
        followUpCallsDao.updateSyncSuccess(idList, isSynced)
    }

    override suspend fun revertAllInProgressToNetworkError() {
        householdDAO.updateSyncStatusForAll(OfflineSyncStatus.InProgress.name, OfflineSyncStatus.NetworkError.name)
        memberDAO.updateSyncStatusForAll(OfflineSyncStatus.InProgress.name, OfflineSyncStatus.NetworkError.name)
        assessmentDAO.updateSyncStatusForAll(OfflineSyncStatus.InProgress.name, OfflineSyncStatus.NetworkError.name)
        followUpDao.updateSyncStatusForAll(OfflineSyncStatus.InProgress.name, OfflineSyncStatus.NetworkError.name)
    }

    override suspend fun insertConsentForm(form: ConsentForm): Long = consentFormDao.insert(form)

    override suspend fun getConsentFormByType(type: String): ConsentForm? = consentFormDao.getConsentFormByType(type)

    override suspend fun deleteAllConsentForm() {
        consentFormDao.delete()
    }

    override suspend fun updatePhoneNumberForMembersByCategory(
        householdId: Long,
        phoneNumber: String?,
        category: String,
    ) {
        memberDAO.getActiveMemberIdsByPhoneCategory(householdId, category).forEach { memberId ->
            memberDAO.updatePhoneNumberById(memberId, phoneNumber, txnId = TxnIds.new())
        }
    }

    override suspend fun changeMemberDetailsToNotSynced(id: Long) {
        memberDAO.changeMemberDetailsToNotSynced(id, txnId = TxnIds.new())
    }

    override suspend fun saveDivisions(divisions: List<DivisionEntity>) {
        metaDataDAO.insertDivisions(divisions)
    }

    override suspend fun getDivisions(countryId: Long): List<DivisionEntity> = metaDataDAO.getDivisions(countryId)

    override suspend fun deleteDivisions() {
        metaDataDAO.deleteDivisions()
    }

    override suspend fun saveDistricts(districts: List<DistrictEntity>) {
        metaDataDAO.insertDistricts(districts)
    }

    override suspend fun deleteDistricts() {
        metaDataDAO.deleteCounties()
    }

    override suspend fun saveChiefDoms(chiefdoms: List<ChiefDomEntity>) {
        metaDataDAO.insertChiefDoms(chiefdoms)
    }

    override suspend fun deleteChiefDoms() {
        metaDataDAO.deleteChiefDoms()
    }

    override suspend fun insertRiskFactor(riskFactorEntity: RiskFactorEntity) {
        riskFactorDAO.insertRiskFactor(riskFactorEntity)
    }

    override suspend fun getAllRiskFactorEntityList(): List<RiskFactorEntity> = riskFactorDAO.getAllRiskFactorEntityList()

    override suspend fun deleteRiskFactor() = riskFactorDAO.deleteRiskFactor()

    override suspend fun getSymptomList(): List<SignsAndSymptomsEntity> = assessmentDAO.getSymptomList()

    override suspend fun getAssessmentClinicalWorkflow(
        gender: String,
        name: String,
    ): List<NCDAssessmentClinicalWorkflow> = metaDataDAO.getAssessmentClinicalWorkflow(gender, name)

    override suspend fun getNCDShortageReason(type: String): List<ShortageReasonEntity> = shortageReasonDao.getNCDShortageEntries(type)

    override suspend fun deleteNCDShortageReason() = shortageReasonDao.deleteNCDShortageReason()

    override suspend fun saveNCDShortageReason(shortageReasonEntity: List<ShortageReasonEntity>) = shortageReasonDao.saveNCDShortageReason(shortageReasonEntity)

    override suspend fun getUnitList(type: String): List<UnitMetricEntity> = metaDataDAO.getUnitList(type)

    override suspend fun saveUnitMetric(list: ArrayList<UnitMetricEntity>) {
        metaDataDAO.insertUnitMetricList(list)
    }

    override suspend fun getDosageFrequencyList(): List<DosageFrequency> = metaDataDAO.getDosageFrequencyList()

    override suspend fun deleteUnitMetric() {
        metaDataDAO.deleteUnitMetric()
    }

    override suspend fun saveDosageFrequencyList(list: ArrayList<DosageFrequency>) {
        metaDataDAO.insertDosageFrequencyList(list)
    }

    override suspend fun deleteDosageFrequencyList() {
        metaDataDAO.deleteDosageFrequencyList()
    }

    override suspend fun saveCultures(cultures: List<CulturesEntity>) {
        metaDataDAO.insertCultures(cultures)
    }

    override suspend fun getCultures(): List<CulturesEntity> = metaDataDAO.getCultures()

    override suspend fun deleteCultures() {
        metaDataDAO.deleteCultures()
    }

    override suspend fun insertLinkedVillages(linkedVillages: List<LinkedVillageEntity>) {
        metaDataDAO.insertLinkedVillages(linkedVillages)
    }

    override suspend fun deleteAllLinkedVillages() {
        metaDataDAO.deleteAllLinkedVillages()
    }

    override suspend fun updateMemberDeceasedReason(
        id: Long,
        status: Boolean,
        deceasedReason: String?,
    ) {
        memberDAO.updateMemberDeceasedReason(id, status, OfflineSyncStatus.NotSynced, deceasedReason, txnId = TxnIds.new())
    }

    override suspend fun updatePregnantStatus(
        memberId: Long,
        isPregnant: Boolean,
    ) = memberDAO.updatePregnantStatus(
        memberId,
        isPregnant,
        syncStatus = OfflineSyncStatus.NotSynced.name,
        txnId = TxnIds.new(),
    )

    override suspend fun getOtherHouseholdExcludeTBPatient(
        householdId: Long,
        patientId: Long,
    ): List<HouseholdMemberEntity> = memberDAO.getOtherHouseholdExcludeTBPatient(householdId, patientId)

    override suspend fun getHouseholdsCountBasedSubVillage(subVillageId: Long): Int = householdDAO.getHouseholdsCountBasedSubVillage(subVillageId)

    override suspend fun getDisabilityMembersCountForHousehold(householdId: Long): Int = memberDAO.getDisabilityMembersCountForHousehold(householdId)

    override suspend fun updateDisabilityPersonsCountIfUnderCounted(householdId: Long) =
        householdDAO.updateDisabilityPersonsCountIfUnderCounted(
            householdId,
            txnId = TxnIds.new(),
        )

    override suspend fun updateGuardianHhIds(): Int = memberDAO.updateGuardianHhIds()

    override suspend fun updateUndercountedHouseholds(): Int {
        val ids = householdDAO.getUndercountedHouseholdIds()
        ids.forEach { householdId ->
            householdDAO.updateHeadCountIfUnderCounted(householdId, txnId = TxnIds.new())
        }
        return ids.size
    }

    override suspend fun updateUndercountedDisabilityHouseholds(): Int {
        val ids = householdDAO.getUndercountedDisabilityHouseholdIds()
        ids.forEach { householdId ->
            householdDAO.updateDisabilityPersonsCountIfUnderCounted(householdId, txnId = TxnIds.new())
        }
        return ids.size
    }

    override fun getServiceMembers(
        searchInput: String?,
        filterBySs: List<Long>,
        filterBySubVillages: List<Long>,
        staticFilter: ServiceStaticFilter,
        allowNullHousehold: Boolean,
        qrCode: String?,
        restrictExternalToSkCreator: Boolean,
    ) = memberDAO.getServiceMembers(
        searchInput,
        filterBySs,
        filterBySubVillages,
        staticFilter,
        allowNullHousehold,
        qrCode,
        restrictExternalToSkCreator,
    )

    override suspend fun getServiceMemberCounts(
        filters: List<ServiceStaticFilter>,
        searchInput: String,
        filterBySs: List<Long>,
        filterBySubVillages: List<Long>,
        allowNullHousehold: Boolean,
        qrCode: String?,
        restrictExternalToSkCreator: Boolean,
    ): Map<ServiceStaticFilter, Int> =
        withContext(Dispatchers.IO) {
            memberDAO.getServiceMemberCounts(
                filters = filters,
                searchInput = searchInput,
                filterBySs = filterBySs,
                filterBySubVillages = filterBySubVillages,
                allowNullHousehold = allowNullHousehold,
                qrCode = qrCode,
                restrictExternalToSkCreator = restrictExternalToSkCreator,
            )
        }

    override suspend fun getMemberAssessmentHistory(
        memberFhirId: String?,
        memberId: Long?,
        visitDate: String?,
        serviceProvided: String?,
    ): MemberAssessmentHistoryEntity? = memberAssessmentHistoryDao.getAssessmentHistory(memberFhirId, memberId, visitDate, serviceProvided)

    override suspend fun getMemberAssessmentHistoryByEncounterId(encounterId: String): MemberAssessmentHistoryEntity? =
        memberAssessmentHistoryDao.getAssessmentHistoryByEncounterId(encounterId)

    override suspend fun getAssessmentHistoryByLocalAssessmentId(localAssessmentId: Long): MemberAssessmentHistoryEntity? =
        memberAssessmentHistoryDao.getAssessmentHistoryByLocalAssessmentId(localAssessmentId)

    override suspend fun updateAssessmentHistoryEncounterId(
        id: Long,
        encounterId: String,
    ) = memberAssessmentHistoryDao.updateAssessmentHistoryEncounterId(id, encounterId)

    override suspend fun deleteMemberAssessmentHistory(assessmentHistory: MemberAssessmentHistoryEntity) {
        memberAssessmentHistoryDao.deleteAssessmentHistory(assessmentHistory)
        rebuildPregnancyAndChildDetailForHistory(listOf(assessmentHistory), isFirstTimeSync = false)
    }

    override suspend fun getAssessmentHistoriesByEncounterIds(encounterIds: List<String>): Map<String, MemberAssessmentHistoryEntity> =
        if (encounterIds.isEmpty()) {
            emptyMap()
        } else {
            memberAssessmentHistoryDao
                .getAssessmentHistoriesByEncounterIds(encounterIds)
                .associateBy { it.encounterId!! }
        }

    override suspend fun getAssessmentHistoriesByMemberFhirIdsOrMemberIds(
        memberFhirIds: List<String>,
        memberIds: List<Long>,
    ): List<MemberAssessmentHistoryEntity> =
        if (memberFhirIds.isEmpty() && memberIds.isEmpty()) {
            emptyList()
        } else {
            memberAssessmentHistoryDao.getAssessmentHistoriesByMemberFhirIdsOrMemberIds(memberFhirIds, memberIds)
        }

    override suspend fun insertMemberAssessmentHistory(historyList: List<MemberAssessmentHistoryEntity>) {
        memberAssessmentHistoryDao.insertMemberAssessmentHistory(historyList)
        rebuildPregnancyAndChildDetailForHistory(historyList, isFirstTimeSync = false)
    }

    override suspend fun executeMemberAssessmentHistoryBulkInsert(queries: List<SupportSQLiteQuery>) {
        queries.forEach { query -> memberAssessmentHistoryDao.insertOrReplaceBulk(query) }
    }

    override suspend fun deleteAllMemberAssessmentHistory() = memberAssessmentHistoryDao.deleteMemberAssessmentHistory()

    override fun getMemberWithAssessmentHistory(memberId: Long): LiveData<MemberAssessmentHistoryResponse?> {
        val result = MediatorLiveData<MemberAssessmentHistoryResponse?>()
        var latestResponse: MemberAssessmentHistoryResponse? = null
        var latestPregnancy: List<PregnancyDetail>? = null
        var latestHouseholdHeadName: String? = null
        var householdHeadNameSource: LiveData<String?>? = null

        fun emit() {
            result.value = latestResponse?.copy(
                memberPregnancyDetails = latestPregnancy,
                householdHeadName = latestHouseholdHeadName,
            )
        }

        fun updateHouseholdHeadNameSource(householdId: Long?) {
            householdHeadNameSource?.let { result.removeSource(it) }
            householdHeadNameSource = null
            latestHouseholdHeadName = null
            if (householdId == null) {
                if (latestResponse != null) {
                    emit()
                }
                return
            }
            val source = householdDAO.observeHouseholdHeadName(householdId)
            householdHeadNameSource = source
            result.addSource(source) { headName ->
                latestHouseholdHeadName = headName
                if (latestResponse != null) {
                    emit()
                }
            }
        }

        val memberSource = memberDAO.getMemberWithAssessmentHistory(memberId).map { mapResult ->
            if (!mapResult.isNullOrEmpty()) {
                val entry = mapResult.entries.first()
                MemberAssessmentHistoryResponse(entry.key, entry.value)
            } else {
                null
            }
        }

        result.addSource(memberSource) { response ->
            latestResponse = response
            if (response == null) {
                updateHouseholdHeadNameSource(null)
                result.value = null
            } else {
                updateHouseholdHeadNameSource(response.member.householdId)
                emit()
            }
        }
        result.addSource(pregnancyDetailDao.observePregnancyDetails(memberId)) { pregnancy ->
            latestPregnancy = pregnancy
            if (latestResponse != null) {
                emit()
            }
        }
        return result
    }

    override suspend fun getDashboardCounts(
        startDate: String?,
        endDate: String?,
        ssIds: List<Long>,
        subVillageIds: List<Long>,
        userId: String,
        useEncounterSsFilter: Int,
        includeNcd360Kpis: Int,
    ): DashboardCountsRow {
        val base = memberAssessmentHistoryDao.getDashboardCounts(
            startDate,
            endDate,
            ssIds,
            ssIds.size,
            subVillageIds,
            subVillageIds.size,
            useEncounterSsFilter,
            includeNcd360Kpis,
        )
        val hhCount = householdDAO.getHouseholdRegisteredCount(
            startDate,
            endDate,
            ssIds,
            ssIds.size,
            subVillageIds,
            subVillageIds.size,
        ) ?: 0
        val maternal = memberAssessmentHistoryDao.getMaternalDashboardCounts(
            startDate,
            endDate,
            ssIds,
            ssIds.size,
            subVillageIds,
            subVillageIds.size,
        )
        val memberRegisteredCount = householdDAO.getMemberRegisteredCount(
            startDate,
            endDate,
            ssIds,
            ssIds.size,
            subVillageIds,
            subVillageIds.size,
        ) ?: 0
        val teleSupport = followUpCallsDao.getTeleSupportDashboardCounts(
            startDate,
            endDate,
            userId,
            ssIds,
            ssIds.size,
            subVillageIds,
            subVillageIds.size,
        )
        return base?.copy(
            householdRegisteredCount = hhCount,
            pwIdentifiedFirst4MonthsWithAncCount = maternal?.pwIdentifiedFirst4MonthsWithAncCount ?: 0,
            anc3PlusCount = maternal?.anc3PlusCount ?: 0,
            memberRegisteredCount = memberRegisteredCount,
            pncWithin72HoursCount = maternal?.pncWithin72HoursCount ?: 0,
            pncAfter72HoursCount = maternal?.pncAfter72HoursCount ?: 0,
            teleTotalCalls = teleSupport.totalCalls ?: 0,
            teleSuccessfulCalls = teleSupport.successfulCalls ?: 0,
            teleUnsuccessfulCalls = teleSupport.unsuccessfulCalls ?: 0,
            teleAvgSuccessfulCallMinutes = teleSupport.avgSuccessfulCallMinutes,
            teleL2cCount = teleSupport.teleL2cCount ?: 0,
        ) ?: DashboardCountsRow(
            screened = 0,
            referred = 0,
            registered = 0,
            assessed = 0,
            dispensed = 0,
            investigated = 0,
            nutritionistLifestyleCount = 0,
            psychologicalNotesCount = 0,
            familyPlanningCount = 0,
            pregnantWomenRegistrationCount = 0,
            pregnancyOutcomeCount = 0,
            ancCount = 0,
            childVisitCount = 0,
            tbAssessmentCount = 0,
            tbContactTracingCount = 0,
            eyeCareCount = 0,
            cataractCount = 0,
            otherServicesCount = 0,
            householdRegisteredCount = hhCount,
            pwIdentifiedFirst4MonthsWithAncCount = maternal?.pwIdentifiedFirst4MonthsWithAncCount ?: 0,
            anc3PlusCount = maternal?.anc3PlusCount ?: 0,
            highRiskPregnantWomenCount = 0,
            pncWithin72HoursCount = maternal?.pncWithin72HoursCount ?: 0,
            pncAfter72HoursCount = maternal?.pncAfter72HoursCount ?: 0,
            totalNcdServicesCount = 0,
            ncdScreeningFirstServiceCount = 0,
            ncdFollowUpAssessmentCount = 0,
            ncdFollowUpReferralCount = 0,
            glassesSoldCustomStatusCount = 0,
            ncdServicesInCataractCampCount = 0,
            patientsReferredForOperationCount = 0,
            memberRegisteredCount = memberRegisteredCount,
            teleTotalCalls = teleSupport.totalCalls ?: 0,
            teleSuccessfulCalls = teleSupport.successfulCalls ?: 0,
            teleUnsuccessfulCalls = teleSupport.unsuccessfulCalls ?: 0,
            teleAvgSuccessfulCallMinutes = teleSupport.avgSuccessfulCallMinutes,
            teleL2cCount = teleSupport.teleL2cCount ?: 0,
        )
    }

    override suspend fun insertMemberAssessmentHistory(assessmentHistory: MemberAssessmentHistoryEntity): Long {
        val id = memberAssessmentHistoryDao.insertMemberAssessmentHistory(assessmentHistory)
        rebuildPregnancyAndChildDetailForHistory(listOf(assessmentHistory), isFirstTimeSync = false)
        return id
    }

    override suspend fun updateMemberAssessmentHistoryNextFollowUpDate(
        id: Long,
        nextFollowUpDate: String?,
    ) = memberAssessmentHistoryDao.updateAssessmentHistoryNextFollowUpDate(id, nextFollowUpDate)

    override suspend fun updateMemberAssessmentHistoryReferralFacilityType(
        id: Long,
        referralFacilityType: String?,
    ) = memberAssessmentHistoryDao.updateAssessmentHistoryReferralFacilityType(id, referralFacilityType)

    /**
     * Rebuilds [PregnancyDetail]/[ChildVisitDetail] only for the members whose just-written history
     * rows are actually mother-side or Child Visit rows, routing each to the matching rebuild.
     *
     * On first-time sync, folds directly from [historyList] (see [rebuildPregnancyAndChildDetailForHistory]'s
     * KDoc on [RoomHelper] for why that's only safe there) via [rebuildPregnancyDetailFromRows]/
     * [rebuildChildVisitDetailFromRows] - skipping a DB read of the table we just wrote. Otherwise,
     * routes through [rebuildPregnancyDetailForMembers]/[rebuildChildVisitDetailForMembers], which
     * re-read this table by memberId to fold in any pre-existing episode history too.
     */
    override suspend fun rebuildPregnancyAndChildDetailForHistory(
        historyList: List<MemberAssessmentHistoryEntity>,
        isFirstTimeSync: Boolean,
    ) {
        if (isFirstTimeSync) {
            rebuildPregnancyDetailFromRows(
                historyList.filter { entity -> PregnancyDetailRebuilder.MOTHER_SERVICE_TYPES.any { it.equals(entity.serviceProvided, ignoreCase = true) } },
            )
            rebuildChildVisitDetailFromRows(
                historyList.filter { entity -> PregnancyDetailRebuilder.CHILD_SERVICE_TYPES.any { it.equals(entity.serviceProvided, ignoreCase = true) } },
            )
            return
        }

        val motherMemberIds = historyList
            .filter { entity -> PregnancyDetailRebuilder.MOTHER_SERVICE_TYPES.any { it.equals(entity.serviceProvided, ignoreCase = true) } }
            .mapNotNull { it.memberId }
        val childMemberIds = historyList
            .filter { entity -> PregnancyDetailRebuilder.CHILD_SERVICE_TYPES.any { it.equals(entity.serviceProvided, ignoreCase = true) } }
            .mapNotNull { it.memberId }
        rebuildPregnancyDetailForMembers(motherMemberIds)
        rebuildChildVisitDetailForMembers(childMemberIds)
    }

    override suspend fun getLastServiceHistory(
        memberLocalId: Long,
        serviceTypeFor: String,
    ): MemberAssessmentHistoryEntity? = memberAssessmentHistoryDao.getLatestMemberAssessmentHistoryByMemberLocalIdAndType(memberLocalId, serviceTypeFor)

    override suspend fun getLatestMemberAssessmentHistoryByMemberLocalIdAndTypes(
        memberLocalId: Long,
        serviceTypesFor: List<String>,
    ): MemberAssessmentHistoryEntity? =
        memberAssessmentHistoryDao.getLatestMemberAssessmentHistoryByMemberLocalIdAndTypes(
            memberLocalId,
            serviceTypesFor.map { it.lowercase() },
        )

    override suspend fun getTodayServiceHistory(
        memberLocalId: Long,
        serviceTypeFor: String,
    ): List<MemberAssessmentHistoryEntity> = memberAssessmentHistoryDao.getTodayServiceHistoryByMemberLocalIdAndType(memberLocalId, serviceTypeFor)

    override suspend fun mutateAssessmentHistoryVisitDate(
        memberId: Long,
        noOfDays: Int,
    ) = memberAssessmentHistoryDao.mutateDateByDays(memberId, noOfDays)

    override suspend fun getVillageList(selectedParent: Long): List<VillageEntity> = metaDataDAO.getVillagesByChiefDom(selectedParent)

    override suspend fun updateSequenceCode(
        villageId: Long,
        newSequenceCode: Long,
    ) {
    }

    override suspend fun getShortageReason(type: String): List<ShortageReasonEntity> = metaDataDAO.getShortageEntries(type)

    override suspend fun getDiagnosis(
        gender: ArrayList<String>,
        type: ArrayList<String>,
    ): List<DiagnosisEntity> = metaDataDAO.getDiagnosis(gender, type)

    override suspend fun getSymptomsListByType(type: String): List<SymptomEntity> = metaDataDAO.getSymptomsListByType(type)

    override suspend fun getHealthFacilitiesByType(type: String): List<HealthFacilityEntity> = metaDataDAO.getHealthFacilitiesByType(type)

    override suspend fun saveDiagnosis(diseaseEntityList: ArrayList<DiagnosisEntity>) {
        metaDataDAO.saveDiagnosis(diseaseEntityList)
    }

    override suspend fun deleteDiagnosisList() {
        metaDataDAO.deleteDiagnosisList()
    }

    override suspend fun getAllChiefDoms(): List<ChiefDomEntity> = metaDataDAO.getAllChiefDoms()

    override suspend fun getChiefdomById(chiefdomId: Long): ChiefDomEntity? = metaDataDAO.getChiefdomById(chiefdomId)

    override suspend fun getChiefDomsByDistrictId(districtId: Long): List<ChiefDomEntity> = metaDataDAO.getChiefDomsByDistrictId(districtId)

    override suspend fun getAllDistricts(): List<DistrictEntity> = metaDataDAO.getAllDistricts()

    override suspend fun getSubVillage(villageId: Long): List<SubVillageEntity> = metaDataDAO.getSubVillage(villageId)

    override suspend fun getSubVillage(villageIds: List<Long>): List<SubVillageEntity> = metaDataDAO.getSubVillage(villageIds)

    override suspend fun getMemberByQRCode(
        qrCode: String,
        memberId: Long?,
    ): List<HouseholdMemberEntity> = memberDAO.getMemberByQRCode(qrCode, memberId)

    override suspend fun getLatestMemberServiceBAfterServiceA(
        memberId: Long,
        serviceA: String,
        serviceB: String,
    ) = memberAssessmentHistoryDao.getLatestMemberServiceBAfterServiceA(memberId, serviceA, serviceB)

    override suspend fun insertFollowUpCall(followUpCall: FollowUpCall) = followUpCallsDao.insertFollowUpCall(followUpCall)

    override suspend fun insertFollowUpCall(followUpCalls: List<FollowUpCall>) = followUpCallsDao.insertDownloadedCalls(followUpCalls)

    override suspend fun getMembersFromAssessmentHistoryWhoReceivedNCD(): List<Long> =
        memberAssessmentHistoryDao.getMembersFromAssessmentHistoryWhoReceivedNCD()
}

private const val FOLLOW_UP_CALL_LOOKUP_CHUNK_SIZE = 900
