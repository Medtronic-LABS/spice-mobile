package org.medtroniclabs.uhis.db.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Transaction
import androidx.sqlite.db.SupportSQLiteQuery
import org.medtroniclabs.uhis.common.RoleConstant
import org.medtroniclabs.uhis.data.FollowUpPatientModel
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineSyncStatus
import org.medtroniclabs.uhis.db.entity.FollowUp
import org.medtroniclabs.uhis.db.local.FollowUpBulkInsertSql
import org.medtroniclabs.uhis.model.followup.FollowUpSortOrder
import org.medtroniclabs.uhis.ui.followup.FollowUpDefinedParams

@Dao
interface FollowUpDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFollowUp(followUp: FollowUp): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFollowUps(followUps: List<FollowUp>)

    @Query("DELETE FROM FollowUp")
    suspend fun deleteAllFollowUps()

    @Query("SELECT * FROM FollowUp WHERE id = :id")
    suspend fun getFollowUpDetailsById(id: Long): FollowUp?

    @Query("SELECT * FROM FollowUp WHERE id IN (:ids)")
    suspend fun getFollowUpDetailsByIds(ids: List<Long>): List<FollowUp>

    @Transaction
    @Query(
        "SELECT fu.id, hhm.id AS localPatientId, hhm.name, hhm.phone_number as phoneNumber, hhm.date_of_birth as dateOfBirth, hhm.gender, fu.reason, fu.patientStatus, sve.name AS village, hh.id as householdId, fu.type, fu.successfulAttempts, fu.unsuccessfulAttempts, fu.nextVisitDate, fu.encounterDate, fu.isWrongNumber, fu.encounterName, fu.encounterId, fu.referralFacilityType, ve.name AS unionName, " +
            "(SELECT status FROM FollowUpCall WHERE followUpId = fu.id ORDER BY callDate DESC LIMIT 1) AS recentCallStatus, " +
            // callDate is always UTC but its offset suffix varies (+0000, Z, +00:00), so only the
            // offset-free part is parsed to keep SQLite from rejecting the RFC 822 style suffix.
            "(SELECT CAST(strftime('%s', substr(callDate, 1, 19)) AS INTEGER) * 1000 FROM FollowUpCall WHERE followUpId = fu.id ORDER BY callDate DESC LIMIT 1) AS recentCalledAt, " +
            "CASE WHEN (:screeningRetryAttempts - fu.attempts) < 0 THEN 0 ELSE (:screeningRetryAttempts - fu.attempts) END AS remainingAttempts " +
            "FROM FollowUp AS fu INNER JOIN HouseholdMember AS hhm ON fu.memberId = hhm.fhir_id LEFT JOIN Household AS hh ON hhm.household_id = hh.id LEFT JOIN SubVillageEntity AS sve ON fu.villageId = sve.id LEFT JOIN VillageEntity AS ve ON hhm.villageId = ve.id " +
            "LEFT JOIN MemberAssessmentHistory AS mah ON mah.encounterId = fu.encounterId " +
            "WHERE fu.isCompleted = 0 AND " +
            "hhm.isActive = 1 AND " +
            // An SK sees only members registered by an SK (or with no creator role recorded); other
            // roles, such as the CHCP, see every member. The logged-in roles come from the stored profile.
            "(NOT EXISTS (SELECT 1 FROM UserProfileEntity AS upe, json_each(upe.profileData, '$.roles') AS upr " +
            "WHERE json_extract(upr.value, '$.name') = '${RoleConstant.SHASTIYA_KORMI}') OR " +
            "hhm.created_by_role_name IS NULL OR TRIM(hhm.created_by_role_name) = '' OR " +
            "LOWER(hhm.created_by_role_name) = LOWER('${RoleConstant.SHASTIYA_KORMI}')) AND " +
            "fu.id IS NOT NULL AND " +
            "CASE WHEN :villageIdsSize > 0 THEN fu.villageId IN (:villageIds) ELSE 1 END AND " +
            "(LOWER(fu.encounterName) = LOWER('${FollowUpDefinedParams.FILTER_NCD}')) AND " +
            "(:ncdSelectedReferralTo IS NULL OR :ncdSelectedReferralTo = '' OR LOWER(fu.referralFacilityType) = LOWER(:ncdSelectedReferralTo)) AND " +
            "(:ncdSelectedReason IS NULL OR :ncdSelectedReason = '' OR " +
            "(LOWER(:ncdSelectedReason) = 'both' AND LOWER(fu.reason) LIKE '%high bp%' AND LOWER(fu.reason) LIKE '%high bg%') OR " +
            "(LOWER(:ncdSelectedReason) = 'high bp' AND LOWER(fu.reason) LIKE '%high bp%' AND LOWER(fu.reason) NOT LIKE '%high bg%') OR " +
            "(LOWER(:ncdSelectedReason) = 'high bg' AND LOWER(fu.reason) LIKE '%high bg%' AND LOWER(fu.reason) NOT LIKE '%high bp%')) AND " +
            "fu.type=:type AND " +
            "(hhm.name LIKE '%' || :search || '%' OR hhm.phone_number LIKE '%' || :search || '%' OR :search IS NULL) AND " +
            "CASE WHEN :remainingAttempt IS NULL THEN 1 ELSE remainingAttempts = :remainingAttempt END AND " +
            "CASE WHEN :callStatus IS NULL OR :callStatus = '' THEN 1 ELSE recentCallStatus = :callStatus END AND " +
            "CASE WHEN :cvdRisk IS NULL OR :cvdRisk = '' THEN 1 " +
            "ELSE ((:cvdRisk = '${FollowUpDefinedParams.CVD_RISK_0_TO_LT_5}' AND CAST(json_extract(mah.observations, '$.cvdRiskScore') AS REAL) >= 0 AND CAST(json_extract(mah.observations, '$.cvdRiskScore') AS REAL) < 5) OR " +
            "(:cvdRisk = '${FollowUpDefinedParams.CVD_RISK_5_TO_LT_10}' AND CAST(json_extract(mah.observations, '$.cvdRiskScore') AS REAL) >= 5 AND CAST(json_extract(mah.observations, '$.cvdRiskScore') AS REAL) < 10) OR " +
            "(:cvdRisk = '${FollowUpDefinedParams.CVD_RISK_10_TO_LT_20}' AND CAST(json_extract(mah.observations, '$.cvdRiskScore') AS REAL) >= 10 AND CAST(json_extract(mah.observations, '$.cvdRiskScore') AS REAL) < 20) OR " +
            "(:cvdRisk = '${FollowUpDefinedParams.CVD_RISK_20_TO_LT_30}' AND CAST(json_extract(mah.observations, '$.cvdRiskScore') AS REAL) >= 20 AND CAST(json_extract(mah.observations, '$.cvdRiskScore') AS REAL) < 30) OR " +
            "(:cvdRisk = '${FollowUpDefinedParams.CVD_RISK_30_AND_ABOVE}' AND CAST(json_extract(mah.observations, '$.cvdRiskScore') AS REAL) >= 30)" +
            ") END AND " +
            "CASE WHEN :riskStatus IS NULL OR :riskStatus = '' THEN 1 ELSE (" +
            "CASE " +
            "WHEN (" +
            "json_extract(mah.observations, '$.bp') IS NOT NULL AND instr(json_extract(mah.observations, '$.bp'), '/') > 0 AND " +
            "json_extract(mah.observations, '$.bg') IS NOT NULL AND (" +
            "CAST(substr(json_extract(mah.observations, '$.bp'), 1, instr(json_extract(mah.observations, '$.bp'), '/') - 1) AS REAL) >= 160 OR " +
            "CAST(substr(json_extract(mah.observations, '$.bp'), instr(json_extract(mah.observations, '$.bp'), '/') + 1) AS REAL) >= 100 OR " +
            "CAST(json_extract(mah.observations, '$.bg') AS REAL) > 15" +
            ")" +
            ") THEN 'high' " +
            "WHEN (" +
            "json_extract(mah.observations, '$.bp') IS NOT NULL AND instr(json_extract(mah.observations, '$.bp'), '/') > 0 AND " +
            "json_extract(mah.observations, '$.bg') IS NOT NULL AND (" +
            "(CAST(substr(json_extract(mah.observations, '$.bp'), 1, instr(json_extract(mah.observations, '$.bp'), '/') - 1) AS REAL) >= 140 AND " +
            "CAST(substr(json_extract(mah.observations, '$.bp'), 1, instr(json_extract(mah.observations, '$.bp'), '/') - 1) AS REAL) <= 159) OR " +
            "(CAST(substr(json_extract(mah.observations, '$.bp'), instr(json_extract(mah.observations, '$.bp'), '/') + 1) AS REAL) >= 90 AND " +
            "CAST(substr(json_extract(mah.observations, '$.bp'), instr(json_extract(mah.observations, '$.bp'), '/') + 1) AS REAL) <= 99) OR " +
            "(LOWER(json_extract(mah.observations, '$.bgType')) = 'rbs' AND CAST(json_extract(mah.observations, '$.bg') AS REAL) >= 11.1 AND CAST(json_extract(mah.observations, '$.bg') AS REAL) <= 15) OR " +
            "(LOWER(json_extract(mah.observations, '$.bgType')) = 'fbs' AND CAST(json_extract(mah.observations, '$.bg') AS REAL) >= 7.0 AND CAST(json_extract(mah.observations, '$.bg') AS REAL) <= 15)" +
            ")" +
            ") THEN 'low' " +
            "WHEN (" +
            "json_extract(mah.observations, '$.bp') IS NULL OR " +
            "instr(json_extract(mah.observations, '$.bp'), '/') = 0 OR " +
            "json_extract(mah.observations, '$.bg') IS NULL OR (" +
            "(instr(json_extract(mah.observations, '$.bp'), '/') > 0 AND " +
            "CAST(substr(json_extract(mah.observations, '$.bp'), 1, instr(json_extract(mah.observations, '$.bp'), '/') - 1) AS REAL) < 140 AND " +
            "CAST(substr(json_extract(mah.observations, '$.bp'), instr(json_extract(mah.observations, '$.bp'), '/') + 1) AS REAL) < 90) AND (" +
            "(LOWER(json_extract(mah.observations, '$.bgType')) = 'rbs' AND CAST(json_extract(mah.observations, '$.bg') AS REAL) < 11.1) OR " +
            "(LOWER(json_extract(mah.observations, '$.bgType')) = 'fbs' AND CAST(json_extract(mah.observations, '$.bg') AS REAL) < 7.0)" +
            "))" +
            ") THEN 'normal' END" +
            ") = LOWER(:riskStatus) END AND " +
            "CASE WHEN :daysSinceLastCall IS NULL OR :daysSinceLastCall = '' THEN 1 " +
            "ELSE (recentCalledAt IS NOT NULL AND (" +
            "(:daysSinceLastCall = '${FollowUpDefinedParams.DAYS_SINCE_LAST_CALL_EQ_10}' AND CAST((strftime('%s','now') * 1000 - recentCalledAt) / 86400000 AS INTEGER) = 10) OR " +
            "(:daysSinceLastCall = '${FollowUpDefinedParams.DAYS_SINCE_LAST_CALL_GT_10}' AND CAST((strftime('%s','now') * 1000 - recentCalledAt) / 86400000 AS INTEGER) > 10) OR " +
            "(:daysSinceLastCall = '${FollowUpDefinedParams.DAYS_SINCE_LAST_CALL_LT_10}' AND CAST((strftime('%s','now') * 1000 - recentCalledAt) / 86400000 AS INTEGER) < 10)" +
            ")) END " +
            "ORDER BY " +
            "CASE WHEN :sortOrder = 'DEFAULT' THEN CASE " +
            "WHEN recentCalledAt IS NOT NULL AND date(recentCalledAt / 1000, 'unixepoch', 'localtime') = date('now', 'localtime') THEN 1 " +
            "ELSE 0 END END ASC, " +
            "CASE WHEN :sortOrder = 'DEFAULT' THEN remainingAttempts END DESC, " +
            "CASE WHEN :sortOrder = 'DEFAULT' THEN fu.encounterDate END ASC, " +
            "CASE WHEN :sortOrder = 'LATEST_SCREENING_DATE' THEN fu.encounterDate END DESC, " +
            "CASE WHEN :sortOrder = 'OLDEST_SCREENING_DATE' THEN fu.encounterDate END ASC",
    )
    fun getReferredFollowUpPatientListLiveData(
        type: String,
        search: String? = null,
        villageIds: List<Long> = listOf(),
        villageIdsSize: Int,
        ncdSelectedReason: String?,
        ncdSelectedReferralTo: String?,
        screeningRetryAttempts: Int,
        remainingAttempt: Int? = null,
        callStatus: String? = null,
        cvdRisk: String? = null,
        riskStatus: String? = null,
        daysSinceLastCall: String? = null,
        sortOrder: FollowUpSortOrder,
    ): LiveData<List<FollowUpPatientModel>>

    @Transaction
    @Query(
        "SELECT fu.id, hhm.id AS localPatientId, hhm.name, hhm.phone_number as phoneNumber, hhm.date_of_birth as dateOfBirth, hhm.gender, fu.reason, fu.patientStatus, ve.name AS village, hh.id as householdId, fu.type, fu.calledAt AS recentCalledAt, fu.successfulAttempts, fu.unsuccessfulAttempts, fu.nextVisitDate, fu.encounterDate, fu.isWrongNumber, fu.encounterName, fu.encounterId, " +
            "(SELECT status FROM FollowUpCall WHERE followUpId = fu.id ORDER BY callDate DESC LIMIT 1) AS recentCallStatus, " +
            "CASE WHEN (:screeningRetryAttempts - fu.attempts) < 1 THEN 1 ELSE (:screeningRetryAttempts - fu.attempts) END AS remainingAttempts, hh.id AS householdLocalId " +
            "FROM FollowUp AS fu INNER JOIN HouseholdMember AS hhm ON fu.memberId = hhm.fhir_id LEFT JOIN Household AS hh ON hhm.household_id = hh.id LEFT JOIN SubVillageEntity AS ve ON fu.villageId = ve.id " +
            "WHERE fu.isCompleted = 0 AND " +
            "hhm.isActive = 1 AND " +
            "fu.id IS NOT NULL AND " +
            "CASE WHEN :villageIdsSize > 0 THEN fu.villageId IN (:villageIds) WHEN :shashthyaShebikaIdsSize > 0 THEN fu.villageId IN (SELECT DISTINCT sslv.subVillageId FROM ShasthyaShebikaLinkedVillageEntity AS sslv WHERE sslv.shasthyaShebikaId IN (:shashthyaShebikaIds)) ELSE 1 END AND " +
            "(:selectedReferralReasonTypesSize = 0 OR (:selectedReferralReasonTypesSize > 0 AND LOWER(fu.encounterName) IN (:selectedReferralReasonTypes))) AND " +
            "fu.type=:type AND " +
            "(hhm.name LIKE '%' || :search || '%' OR hhm.phone_number LIKE '%' || :search || '%' OR :search IS NULL) AND " +
            "CASE WHEN :fromDate = '' THEN 1 ELSE date(fu.nextVisitDate) BETWEEN :fromDate AND :toDate END " +
            "ORDER BY fu.nextVisitDate",
    )
    fun getOtherFollowUpPatientListLiveData(
        type: String,
        search: String? = null,
        shashthyaShebikaIds: List<Long>,
        shashthyaShebikaIdsSize: Int,
        villageIds: List<Long> = listOf(),
        villageIdsSize: Int,
        selectedReferralReasonTypes: List<String>,
        selectedReferralReasonTypesSize: Int,
        fromDate: String = "",
        toDate: String = "",
        screeningRetryAttempts: Int,
    ): LiveData<List<FollowUpPatientModel>>

    @Query("SELECT * FROM FollowUp WHERE syncStatus IN (:syncStatus)")
    suspend fun getAllFollowUps(syncStatus: List<String> = listOf(OfflineSyncStatus.NotSynced.name, OfflineSyncStatus.NetworkError.name)): List<FollowUp>

    @Query("SELECT COUNT(referenceId) FROM FollowUp where syncStatus IN (:syncStatus)")
    suspend fun getUnSyncedCount(syncStatus: List<String> = listOf(OfflineSyncStatus.NotSynced.name, OfflineSyncStatus.NetworkError.name)): Int

    @Query(
        "UPDATE FollowUp SET isWrongNumber = 1, syncStatus = :syncStatus, isCompleted = CASE WHEN type = 'HH_VISIT' THEN 0 ELSE 1 END, txnId = :txnId WHERE referenceId = :referenceId",
    )
    suspend fun updateOtherFollowUpForWrongNumberByReferenceId(
        referenceId: Long,
        syncStatus: String = OfflineSyncStatus.NotSynced.name,
        txnId: String,
    )

    @Query("UPDATE FollowUp SET txnId = :txnId WHERE referenceId = :referenceId")
    suspend fun updateTxnId(
        referenceId: Long,
        txnId: String,
    )

    @Query("UPDATE FollowUp SET syncStatus =:syncStatus WHERE referenceId IN (:ids)")
    suspend fun updateInProgress(
        ids: List<Long>,
        syncStatus: String,
    )

    /**
     * Settles a follow-up's sync status once the status check reports a terminal result.
     *
     * Unlike household/member/assessment there is nothing to stamp. A follow-up is never created
     * on the device - every row arrives through [insertOrUpdateFromBE] - so [FollowUp.id] is
     * already the backend's id, and the status response carries `fhirId: null` because a follow-up
     * is not a FHIR resource. All that is left to apply is the status.
     *
     * Which column [id] names follows from [status]. The backend seeds the status row's
     * `referenceId` from the uploaded follow-up's device-side `referenceId` and only replaces it
     * with its own id once the create/update succeeds: a Success result carries this table's
     * [FollowUp.id], a Failed one still carries the local [FollowUp.referenceId]. Keying both on
     * `id` left a failed row InProgress for good while the batch counted as resolved, or - since
     * both are plain Longs - flipped an unrelated follow-up whose backend id happened to equal
     * that local id.
     */
    @Query(
        """
        UPDATE FollowUp
        SET updatedAt = :updatedAt,
            syncStatus = CASE
                WHEN syncStatus IN ('InProgress', 'NetworkError') THEN :status
                ELSE syncStatus
            END
        WHERE CASE WHEN :status = 'Failed' THEN referenceId ELSE id END = :id
        """,
    )
    suspend fun updateFollowUpSyncStatus(
        id: Long,
        status: String,
        updatedAt: Long = System.currentTimeMillis(),
    ): Int

    @Query("UPDATE FollowUp SET syncStatus = :toStatus WHERE syncStatus = :fromStatus")
    suspend fun updateSyncStatusForAll(
        fromStatus: String,
        toStatus: String,
    )

    @Transaction
    suspend fun insertOrUpdateFromBE(entity: FollowUp) {
        val existingEntity = entity.id?.let { getFollowUpDetailsById(it) }
        if (existingEntity?.syncStatus != OfflineSyncStatus.NotSynced) {
            val entityToInsert = existingEntity?.let { entity.copy(referenceId = it.referenceId) } ?: entity
            entityToInsert.updatedAt = entity.calledAt ?: 0
            entityToInsert.syncStatus = OfflineSyncStatus.Success
            insertFollowUp(entityToInsert)
        }
    }

    // Batch counterpart of insertOrUpdateFromBE - resolves every entity against a single
    // existing-rows lookup, then writes all inserts/updates in one statement instead of one
    // DB round trip per follow up.
    @Transaction
    suspend fun insertOrUpdateFromBE(entities: List<FollowUp>) {
        if (entities.isEmpty()) return

        // Looked up in chunks: a first sync with completed follow-ups can carry more ids than
        // SQLite's 999 bound-parameter limit.
        val ids = entities.mapNotNull { it.id }
        val existingById = ids.chunked(LOOKUP_CHUNK_SIZE).flatMap { getFollowUpDetailsByIds(it) }.associateBy { it.id }

        val toInsert = entities.mapNotNull { entity ->
            val existingEntity = entity.id?.let { existingById[it] }
            if (existingEntity?.syncStatus != OfflineSyncStatus.NotSynced) {
                val entityToInsert = existingEntity?.let { entity.copy(referenceId = it.referenceId) } ?: entity
                entityToInsert.updatedAt = entity.calledAt ?: 0
                entityToInsert.syncStatus = OfflineSyncStatus.Success
                entityToInsert
            } else {
                null
            }
        }

        FollowUpBulkInsertSql.buildChunkedQueries(toInsert).forEach { query -> executeFollowUpBulkInsert(query) }
    }

    @RawQuery
    suspend fun executeFollowUpBulkInsert(query: SupportSQLiteQuery): Int

    @Query("DELETE FROM FollowUp WHERE isCompleted = 1 AND syncStatus = :syncStatus")
    suspend fun deleteCompletedFollowUp(syncStatus: String = OfflineSyncStatus.Success.name)

    /**
     * Follow-ups of [type] for the given members, or for every member when [allMembers] is true
     * ([memberIds] is then ignored). Used for the Tele Support calls made today, where [type] is
     * the follow-up tab and members are keyed by patientTrackId.
     */
    @Query("SELECT * FROM FollowUp WHERE type = :type AND (:allMembers OR memberId IN (:memberIds))")
    suspend fun getFollowUpsByMemberIds(
        type: String,
        memberIds: List<String>,
        allMembers: Boolean,
    ): List<FollowUp>

    /**
     * Deletes the follow-ups of [type] last called before [calledBefore] (epoch millis), and
     * their calls.
     */
    @Transaction
    suspend fun deleteFollowUpsCalledBefore(
        type: String,
        calledBefore: Long,
    ) {
        deleteFollowUpCallsOfFollowUpsCalledBefore(type, calledBefore)
        deleteFollowUpsOnlyCalledBefore(type, calledBefore)
    }

    @Query(
        "DELETE FROM FollowUpCall WHERE followUpId IN " +
            "(SELECT referenceId FROM FollowUp WHERE type = :type AND (calledAt IS NULL OR calledAt < :calledBefore))",
    )
    suspend fun deleteFollowUpCallsOfFollowUpsCalledBefore(
        type: String,
        calledBefore: Long,
    )

    @Query("DELETE FROM FollowUp WHERE type = :type AND (calledAt IS NULL OR calledAt < :calledBefore)")
    suspend fun deleteFollowUpsOnlyCalledBefore(
        type: String,
        calledBefore: Long,
    )
}

/**
 * Ids per `IN (:ids)` lookup, under SQLite's default limit of 999 bound parameters.
 */
private const val LOOKUP_CHUNK_SIZE = 900
