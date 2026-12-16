package org.medtroniclabs.uhis.db.dao

import android.database.Cursor
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.MapColumn
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Transaction
import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import org.medtroniclabs.uhis.data.offlinesync.model.HouseHoldMember
import org.medtroniclabs.uhis.data.offlinesync.model.HouseholdMemberWithTb
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineSyncStatus
import org.medtroniclabs.uhis.db.entity.HouseholdEntity
import org.medtroniclabs.uhis.db.entity.HouseholdMemberEntity
import org.medtroniclabs.uhis.db.entity.MemberAssessmentHistoryEntity
import org.medtroniclabs.uhis.db.entity.MemberServiceIconRow
import org.medtroniclabs.uhis.db.local.HouseholdMemberBulkInsertSql
import org.medtroniclabs.uhis.model.MemberClinicalProfileModel
import org.medtroniclabs.uhis.model.assessment.AssessmentMemberDetails
import org.medtroniclabs.uhis.model.services.ServiceStaticFilter

@Dao
interface MemberDAO {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(memberEntity: HouseholdMemberEntity): Long

    /**
     * Retrieves all national IDs that are not null and match the specified ID type.
     *
     * @param idType The type of ID to filter by (e.g., National ID).
     * @return A list of matching national IDs.
     */
    @Query("SELECT national_id FROM HouseHoldMember WHERE national_id IS NOT NULL AND id_type = :idType")
    suspend fun getAllNationalIds(idType: String): List<String>

    @Query("SELECT * FROM HouseHoldMember WHERE household_id = :houseHoldId")
    suspend fun getAllHouseHoldMemberList(houseHoldId: Long): List<HouseholdMemberEntity>

    @Query(
        """
        SELECT
            hhm.*,
            (SELECT MAX(strftime('%s', visitDate) * 1000)
             FROM MemberAssessmentHistory mah
             WHERE mah.memberId = hhm.id) AS recent_service_date
        FROM householdmember AS hhm
        WHERE hhm.household_id = :houseHoldId
        """,
    )
    fun getAllHouseHoldMembersLiveDataRaw(houseHoldId: Long): LiveData<List<HouseholdMemberWithTb>>

    fun getAllHouseHoldMembersLiveData(houseHoldId: Long): LiveData<List<HouseholdMemberWithTb>> = attachAssessmentHistoryToMembers(getAllHouseHoldMembersLiveDataRaw(houseHoldId))

    @Query("SELECT * FROM HouseHoldMember WHERE household_id = :houseHoldId AND isActive =:aliveStatus")
    fun getAliveHouseHoldMembers(
        houseHoldId: Long,
        aliveStatus: Boolean,
    ): List<HouseholdMemberEntity>

    @Query("SELECT * FROM HouseHoldMember WHERE id = :memberId")
    suspend fun getMemberDetailsById(memberId: Long): HouseholdMemberEntity

    /**
     * Resolves [HouseholdMemberEntity.shasthyaShebikaId] to the currently active Shasthya Shebika
     * for the member's sub-village — basis subVillageId, via ShasthyaShebikaLinkedVillageEntity —
     * instead of returning the raw stamped column, so a member always reports its "current" SS even
     * when the originally stamped one was reassigned (UHIS-2436). Resolves to null if no active SS
     * is linked to the sub-village.
     */
    @Query(
        """
        SELECT
            (
                SELECT sslv.shasthyaShebikaId
                FROM ShasthyaShebikaLinkedVillageEntity AS sslv
                INNER JOIN ShasthyaShebikaEntity AS active_ss
                    ON active_ss.id = sslv.shasthyaShebikaId
                WHERE sslv.subVillageId = hhm.sub_village_id
                    AND active_ss.isActive = true
                LIMIT 1
            ) AS shasthya_shebika_id,
            hhm.*
        FROM HouseHoldMember AS hhm
        WHERE hhm.id = :memberId
        """,
    )
    suspend fun getMemberDetailsByIdWithActiveSs(memberId: Long): HouseholdMemberEntity

    @Query("SELECT COUNT(household_id) FROM HouseHoldMember WHERE household_id = :householdId")
    suspend fun getMemberCountPerHouseHold(householdId: Long): Int

    @Query("SELECT date_of_birth, gender, marital_status FROM HouseHoldMember WHERE id = :memberId")
    suspend fun getMemberClinicalProfileById(memberId: Long): MemberClinicalProfileModel

    @Query(
        "SELECT hhm.*, hh.fhir_id as household_fhir_id, hh.village_id as village_id, ve.name as village_name, hh.sub_village_id as sub_village_id, sv.name as sub_village_name FROM HouseHoldMember AS hhm " +
            "INNER JOIN Household as hh ON hh.id = hhm.household_id " +
            "INNER JOIN VillageEntity AS ve ON hh.village_id = ve.id " +
            "LEFT JOIN SubVillageEntity AS sv ON hh.sub_village_id = sv.id " +
            "WHERE hhm.id NOT IN (:memberIds) AND (hh.fhir_id IS NULL OR hhm.fhir_id IS NULL) AND hhm.household_id = :houseHoldId AND hhm.sync_status IN (:status)",
    )
    suspend fun getAllUnSyncedHouseHoldMembers(
        houseHoldId: Long,
        memberIds: List<Long>,
        status: List<String> = listOf(
            OfflineSyncStatus.NotSynced.name,
            OfflineSyncStatus.NetworkError.name,
        ),
    ): List<HouseHoldMember>

    @Query(
        "SELECT hhm.*, hh.fhir_id as household_fhir_id, COALESCE(hh.village_id, hhm.villageId) as village_id, ve.name as village_name, COALESCE(hh.sub_village_id, hhm.sub_village_id) as sub_village_id, sv.name as sub_village_name FROM HouseHoldMember AS hhm " +
            "LEFT JOIN Household as hh ON hh.id = hhm.household_id " +
            "LEFT JOIN VillageEntity AS ve ON ve.id = COALESCE(hh.village_id, hhm.villageId) " +
            "LEFT JOIN SubVillageEntity AS sv ON sv.id = COALESCE(hh.sub_village_id, hhm.sub_village_id) " +
            "WHERE hhm.id NOT IN (:memberIds) AND (hh.id IS NULL OR hh.fhir_id IS NOT NULL) AND hhm.sync_status IN (:status)",
    )
    suspend fun getOtherHouseholdMembers(
        memberIds: List<String>,
        status: List<String> = listOf(
            OfflineSyncStatus.NotSynced.name,
            OfflineSyncStatus.NetworkError.name,
        ),
    ): List<HouseHoldMember>

    @Query("SELECT COUNT(id) FROM HouseholdMember where sync_status IN (:syncStatus)")
    suspend fun getUnSyncedCount(
        syncStatus: List<String> = listOf(
            OfflineSyncStatus.NotSynced.name,
            OfflineSyncStatus.NetworkError.name,
        ),
    ): Int

    @Query("SELECT id FROM HouseholdMember WHERE fhir_id =:fhirId")
    suspend fun getHouseholdMemberIdByFhirId(fhirId: String): Long?

    /**
     * Batch form of [getHouseholdMemberIdByFhirId], keyed by fhirId. A per-row call here turns a
     * full first-time sync's assessment-history resolution into one Room round trip per incoming
     * row (thousands on a first sync) - cheap on an emulator's host CPU, but each round trip pays
     * real hardware/SQLCipher decrypt cost on a device, where it dominates total sync time
     * (UHIS-2496 investigation: 53s of a 62s sync for ~4000 rows, collapsing to ~3s once batched).
     */
    @Query("SELECT fhir_id, id FROM HouseholdMember WHERE fhir_id IN (:fhirIds)")
    suspend fun getHouseholdMemberIdsByFhirIds(fhirIds: List<String>): Map<@MapColumn("fhir_id") String, @MapColumn("id") Long>

    @Query(
        "SELECT hhm.name, hhm.gender, hhm.date_of_birth AS dateOfBirth, hhm.patient_id AS patientId, CASE WHEN hh.sub_village_id IS NOT NULL THEN CAST(hh.sub_village_id AS TEXT) WHEN hhm.sub_village_id IS NOT NULL THEN CAST(hhm.sub_village_id AS TEXT) ELSE '0' END as subVillageId, CASE WHEN hh.village_id IS NOT NULL THEN CAST(hh.village_id AS TEXT) WHEN hhm.villageId IS NOT NULL THEN CAST(hhm.villageId AS TEXT) ELSE '0' END as villageId, hhm.fhir_id AS memberId, hh.household_no as householdNo, hh.fhir_id AS householdId, hhm.id AS id, COALESCE(hh.id, 0) AS householdLocalId, NULL AS contactTracingStatus, NULL AS isPregnant, hhm.phone_number AS phoneNumber, " +
            "CAST(sslv.shasthyaShebikaId AS TEXT) AS shasthyaShebikaId " +
            "FROM HouseholdMember AS hhm " +
            "LEFT JOIN Household AS hh ON hh.id = hhm.household_id " +
            "LEFT JOIN ShasthyaShebikaLinkedVillageEntity AS sslv ON sslv.subVillageId = COALESCE(hh.sub_village_id, hhm.sub_village_id) " +
            "WHERE hhm.id=:id",
    )
    suspend fun getAssessmentMemberDetails(id: Long): AssessmentMemberDetails

    @Query("DELETE FROM HouseholdMember")
    suspend fun deleteAllHouseholdMembers()

    /**
     * Removes one member row after local-id child links have been remapped onto the status
     * referenceId row. Used when a download duplicate already holds the same fhir_id.
     */
    @Query("DELETE FROM HouseholdMember WHERE id = :id")
    suspend fun deleteMemberById(id: Long): Int

    /**
     * Copies the server patient id from a download duplicate onto the row we keep, only when
     * that row has none yet. The duplicate is the only local copy of the id the server assigned.
     */
    @Query(
        """
        UPDATE HouseholdMember
        SET patient_id = :patientId
        WHERE id = :id
            AND (patient_id IS NULL OR patient_id = '')
        """,
    )
    suspend fun copyPatientIdIfEmpty(
        id: Long,
        patientId: String,
    ): Int

    /**
     * Points guardian / mother local-id links from a duplicate member onto the row we keep.
     */
    @Query(
        """
        UPDATE HouseholdMember
        SET guardian_hh_member_id = CASE
                WHEN guardian_hh_member_id = :fromMemberId THEN :toMemberId
                ELSE guardian_hh_member_id
            END,
            motherReferenceId = CASE
                WHEN motherReferenceId = :fromMemberId THEN :toMemberId
                ELSE motherReferenceId
            END
        WHERE guardian_hh_member_id = :fromMemberId OR motherReferenceId = :fromMemberId
        """,
    )
    suspend fun remapMemberLocalIdReferences(
        fromMemberId: Long,
        toMemberId: Long,
    ): Int

    @Query("SELECT patient_id FROM HouseholdMember WHERE fhir_id =:fhirId")
    suspend fun getPatientIdByFhirId(fhirId: String): String?

    @Query("SELECT patient_id FROM HouseholdMember WHERE id =:id")
    suspend fun getPatientIdById(id: Long): String

    /**
     * Loads one member by local id, or null when that row is already gone. Status stamp uses this
     * inside the transaction so a missing referenceId row is not followed by deleting the only
     * remaining copy.
     */
    @Query("SELECT * FROM HouseholdMember WHERE id = :id LIMIT 1")
    suspend fun getMemberByIdOrNull(id: Long): HouseholdMemberEntity?

    @Query("SELECT * FROM HouseholdMember WHERE fhir_id = :fhirId LIMIT 1")
    suspend fun getByUniqueField(fhirId: String): HouseholdMemberEntity?

    @Query("SELECT * FROM HouseholdMember WHERE fhir_id IN (:fhirIds)")
    suspend fun getByUniqueFields(fhirIds: List<String>): List<HouseholdMemberEntity>

    /**
     * Locally created members stay unstamped (`fhir_id` null) until status applies the server id.
     * Downloads echo device [HouseholdMemberEntity.createdAt] and creator (`created_by` /
     * createdBySpiceUserId), so that pair is how we adopt the local row instead of inserting a
     * duplicate when fhir_id has not landed yet.
     */
    @Query(
        """
        SELECT * FROM HouseholdMember
        WHERE fhir_id IS NULL AND created_by = :createdBy AND created_at = :createdAt
        LIMIT 1
        """,
    )
    suspend fun getUnstampedByCreatorAndCreatedAt(
        createdBy: Long,
        createdAt: Long,
    ): HouseholdMemberEntity?

    /**
     * All unstamped locals in one shot. Callers match exact (created_by, created_at) pairs in
     * memory so list/bulk download never runs one query per member.
     */
    @Query("SELECT * FROM HouseholdMember WHERE fhir_id IS NULL")
    suspend fun getAllUnstamped(): List<HouseholdMemberEntity>

    /**
     * Stamps server fhir id only. Leaves sync_status and every other local column unchanged so a
     * NotSynced edit keeps its pending work while history/status can still join on fhir_id.
     */
    @Query("UPDATE HouseholdMember SET fhir_id = :fhirId WHERE id = :id")
    suspend fun updateFhirIdOnly(
        id: Long,
        fhirId: String,
    ): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMembers(memberEntities: List<HouseholdMemberEntity>): List<Long>

    /**
     * Builds the BE merge row for an existing local member. Keeps the local household_id when the
     * match was by unstamped (created_by, created_at), so a duplicate household insert on the same
     * download cannot pull the member onto the wrong household.
     */
    private fun mergeDownloadedMember(
        entity: HouseholdMemberEntity,
        existingEntity: HouseholdMemberEntity,
        matchedByUnstampedPair: Boolean,
    ): HouseholdMemberEntity {
        val entityToInsert = entity.copy(id = existingEntity.id)
        entityToInsert.sync_status = existingEntity.sync_status
        entityToInsert.fhirId = entity.fhirId
        entityToInsert.createdAt = entity.createdAt
        entityToInsert.updatedAt = entity.updatedAt
        // copy() only clones data-class ctor fields; BaseEntity.createdBy resets to the
        // logged-in user. Re-apply BE createdBySpiceUserId so re-sync updates keep the creator.
        entityToInsert.createdBy = entity.createdBy
        if (matchedByUnstampedPair) {
            entityToInsert.householdId = existingEntity.householdId
        }
        return entityToInsert
    }

    /**
     * Merges one downloaded member into the local row.
     *
     * A null fhir id, or no local match, is stored as Success.
     * The server fhir id is matched first. If that row is missing, an unstamped local is matched
     * by createdBy and createdAt.
     * A NotSynced match keeps its edits and only receives the fhir id, so later history in the
     * same download can still find the member.
     * Any other match is replaced with the downloaded row. An unstamped-pair match keeps the
     * local household id.
     */
    @Transaction
    suspend fun insertOrUpdateFromBE(entity: HouseholdMemberEntity): Long {
        val fhirId = entity.fhirId
        // No server id yet. Save the row as already synced.
        if (fhirId == null) {
            entity.sync_status = OfflineSyncStatus.Success
            return insertMember(entity)
        }
        // Use the row that already has this fhir id. If none, take the unstamped local
        // with the same createdBy and createdAt.
        val existingByFhirId = getByUniqueField(fhirId)
        val existingEntity = existingByFhirId
            ?: getUnstampedByCreatorAndCreatedAt(entity.createdBy, entity.createdAt)
        val matchedByUnstampedPair = existingByFhirId == null && existingEntity != null

        // Nothing local to update. Save the download as already synced.
        if (existingEntity == null) {
            entity.sync_status = OfflineSyncStatus.Success
            return insertMember(entity)
        }
        // Keep the pending edit. Write only the fhir id so later history can find this member.
        if (existingEntity.sync_status == OfflineSyncStatus.NotSynced) {
            updateFhirIdOnly(existingEntity.id, fhirId)
            return existingEntity.id
        }
        // Replace with the download. An unstamped-pair match keeps the local household id.
        return insertMember(mergeDownloadedMember(entity, existingEntity, matchedByUnstampedPair))
    }

    /**
     * Merges a downloaded member list and returns each local id, in the same order.
     *
     * Uses the same rules as [insertOrUpdateFromBE]. Unstamped locals are loaded once and
     * matched in memory by createdBy and createdAt, so this does not query once per member.
     * New and merged rows are inserted together. A NotSynced match only gets its fhir id.
     */
    @Transaction
    suspend fun insertOrUpdateFromBE(entities: List<HouseholdMemberEntity>): List<Long> {
        if (entities.isEmpty()) return emptyList()
        val fhirIds = entities.mapNotNull { it.fhirId }
        val existingByFhirId = if (fhirIds.isEmpty()) emptyMap() else getByUniqueFields(fhirIds).associateBy { it.fhirId }
        // One load of every unstamped local, then match createdBy and createdAt in memory.
        val needsUnstampedLookup = entities.any { entity ->
            entity.fhirId != null && existingByFhirId[entity.fhirId] == null
        }
        val unstampedByCreatorAndCreatedAt =
            if (needsUnstampedLookup) {
                getAllUnstamped().associateBy { it.createdBy to it.createdAt }
            } else {
                emptyMap()
            }

        val results = arrayOfNulls<Long>(entities.size)
        val toInsert = mutableListOf<HouseholdMemberEntity>()
        val toInsertIndices = mutableListOf<Int>()

        entities.forEachIndexed { index, entity ->
            val fhirId = entity.fhirId
            // No server id yet. Save the row as already synced.
            if (fhirId == null) {
                entity.sync_status = OfflineSyncStatus.Success
                toInsert.add(entity)
                toInsertIndices.add(index)
                return@forEachIndexed
            }
            // Use the row that already has this fhir id. If none, take the unstamped local
            // with the same createdBy and createdAt.
            val existingByFhir = existingByFhirId[fhirId]
            val existingEntity = existingByFhir
                ?: unstampedByCreatorAndCreatedAt[entity.createdBy to entity.createdAt]
            val matchedByUnstampedPair = existingByFhir == null && existingEntity != null

            when {
                // Nothing local to update. Save the download as already synced.
                existingEntity == null -> {
                    entity.sync_status = OfflineSyncStatus.Success
                    toInsert.add(entity)
                    toInsertIndices.add(index)
                }

                // Keep the pending edit. Write only the fhir id.
                existingEntity.sync_status == OfflineSyncStatus.NotSynced -> {
                    updateFhirIdOnly(existingEntity.id, fhirId)
                    results[index] = existingEntity.id
                }

                // Replace with the download. An unstamped-pair match keeps the local household id.
                else -> {
                    toInsert.add(mergeDownloadedMember(entity, existingEntity, matchedByUnstampedPair))
                    toInsertIndices.add(index)
                }
            }
        }

        if (toInsert.isNotEmpty()) {
            val insertedIds = insertMembers(toInsert)
            toInsertIndices.forEachIndexed { i, idx -> results[idx] = insertedIds[i] }
        }

        return results.map { it!! }
    }

    /**
     * Merges a downloaded member list when the caller does not need the local ids.
     *
     * Uses the same rules as [insertOrUpdateFromBE]. Unstamped locals are loaded once and
     * matched in memory by createdBy and createdAt.
     * New and merged rows are written with chunked INSERT OR REPLACE
     * ([HouseholdMemberBulkInsertSql]). A NotSynced match only gets its fhir id.
     *
     * First-time sync calls this from insertHouseholdMembers.
     */
    @Transaction
    suspend fun insertOrUpdateFromBEBulk(entities: List<HouseholdMemberEntity>) {
        if (entities.isEmpty()) return

        val fhirIds = entities.mapNotNull { it.fhirId }
        val existingByFhirId = if (fhirIds.isEmpty()) emptyMap() else getByUniqueFields(fhirIds).associateBy { it.fhirId }
        // One load of every unstamped local, then match createdBy and createdAt in memory.
        val needsUnstampedLookup = entities.any { entity ->
            entity.fhirId != null && existingByFhirId[entity.fhirId] == null
        }
        val unstampedByCreatorAndCreatedAt =
            if (needsUnstampedLookup) {
                getAllUnstamped().associateBy { it.createdBy to it.createdAt }
            } else {
                emptyMap()
            }

        val toInsert = mutableListOf<HouseholdMemberEntity>()
        entities.forEach { entity ->
            val fhirId = entity.fhirId
            // No server id yet. Save the row as already synced.
            if (fhirId == null) {
                entity.sync_status = OfflineSyncStatus.Success
                toInsert.add(entity)
                return@forEach
            }
            // Use the row that already has this fhir id. If none, take the unstamped local
            // with the same createdBy and createdAt.
            val existingByFhir = existingByFhirId[fhirId]
            val existingEntity = existingByFhir
                ?: unstampedByCreatorAndCreatedAt[entity.createdBy to entity.createdAt]
            val matchedByUnstampedPair = existingByFhir == null && existingEntity != null

            when {
                // Nothing local to update. Save the download as already synced.
                existingEntity == null -> {
                    entity.sync_status = OfflineSyncStatus.Success
                    toInsert.add(entity)
                }

                // Keep the pending edit. Write only the fhir id.
                existingEntity.sync_status == OfflineSyncStatus.NotSynced -> {
                    updateFhirIdOnly(existingEntity.id, fhirId)
                }

                // Replace with the download. An unstamped-pair match keeps the local household id.
                else -> {
                    toInsert.add(mergeDownloadedMember(entity, existingEntity, matchedByUnstampedPair))
                }
            }
        }
        if (toInsert.isEmpty()) return

        HouseholdMemberBulkInsertSql.buildChunkedQueries(toInsert).forEach { query -> executeHouseholdMemberBulkInsert(query) }
    }

    @RawQuery
    suspend fun executeHouseholdMemberBulkInsert(query: SupportSQLiteQuery): Int

    @Query("UPDATE HouseholdMember SET sync_status =:syncStatus WHERE id IN (:memberIds)")
    suspend fun updateInProgress(
        memberIds: List<String>,
        syncStatus: String,
    )

    @Query("UPDATE HouseholdMember SET sync_status = :toStatus WHERE sync_status = :fromStatus")
    suspend fun updateSyncStatusForAll(
        fromStatus: String,
        toStatus: String,
    )

    /**
     * Stamps the backend id onto a member once the sync status check confirms it.
     * See [HouseholdDAO.updateHouseholdFhirId] for why this is a typed query rather than a
     * raw one, and what the returned row count is for.
     */
    @Query(
        """
        UPDATE HouseholdMember
        SET fhir_id = COALESCE(:fhirId, fhir_id),
            sync_status = CASE
                WHEN sync_status IN ('InProgress', 'NetworkError') THEN :status
                ELSE sync_status
            END
        WHERE id = :id
        """,
    )
    suspend fun updateMemberFhirId(
        id: Long,
        fhirId: String?,
        status: String,
    ): Int

    @Query("UPDATE HouseholdMember SET sync_status =:syncStatus, txnId =:txnId WHERE id = :id")
    suspend fun changeMemberDetailsToNotSynced(
        id: Long,
        syncStatus: OfflineSyncStatus = OfflineSyncStatus.NotSynced,
        txnId: String,
    )

    @Query("UPDATE HouseholdMember SET isActive = :status, sync_status =:syncStatus, updated_at =:updatedAt, txnId =:txnId WHERE id = :id")
    suspend fun updateMemberDeceasedStatus(
        id: Long,
        status: Boolean,
        syncStatus: OfflineSyncStatus,
        updatedAt: Long = System.currentTimeMillis(),
        txnId: String,
    )

    @Query("UPDATE HouseholdMember SET isActive = :status, sync_status =:syncStatus , deceasedReason=:deceasedReason ,updated_at =:updatedAt, txnId =:txnId WHERE id = :id")
    suspend fun updateMemberDeceasedReason(
        id: Long,
        status: Boolean,
        syncStatus: OfflineSyncStatus,
        deceasedReason: String?,
        updatedAt: Long = System.currentTimeMillis(),
        txnId: String,
    )

    /**
     * Copies one member's user-editable fields onto the row we keep. Death flags are already
     * resolved by the caller so a recorded death is not turned active again. Household linkage
     * is not touched.
     */
    @Query(
        """
        UPDATE HouseholdMember
        SET name = :name,
            phone_number = :phoneNumber,
            phone_number_category = :phoneNumberCategory,
            date_of_birth = :dateOfBirth,
            gender = :gender,
            isActive = :isActive,
            deceasedReason = :deceasedReason,
            motherReferenceId = :motherReferenceId,
            latitude = :latitude,
            longitude = :longitude,
            id_type = :idType,
            national_id = :nationalId,
            is_house_hold_head = :isHouseholdHead,
            guardian_hh_member_id = :guardianId,
            guardian_hh_member_fhir_id = :guardianFhirId,
            marital_status = :maritalStatus,
            disability = :disability,
            qr_code = :qrCode,
            sync_status = :syncStatus,
            updated_at = :updatedAt,
            txnId = :txnId
        WHERE id = :id
        """,
    )
    suspend fun carryMemberEdit(
        id: Long,
        name: String,
        phoneNumber: String?,
        phoneNumberCategory: String?,
        dateOfBirth: String,
        gender: String,
        isActive: Boolean,
        deceasedReason: String?,
        motherReferenceId: Long?,
        latitude: Double,
        longitude: Double,
        idType: String,
        nationalId: String?,
        isHouseholdHead: Boolean,
        guardianId: Long?,
        guardianFhirId: String?,
        maritalStatus: String?,
        disability: String?,
        qrCode: String?,
        syncStatus: OfflineSyncStatus,
        updatedAt: Long,
        txnId: String?,
    ): Int

    @Query("UPDATE householdmember SET phone_number = :phoneNumber, sync_status =:syncStatus, updated_at =:updatedAt, txnId =:txnId WHERE household_id = :householdId AND is_house_hold_head = 1")
    suspend fun updatePhoneNumberForHouseholdHead(
        householdId: Long,
        phoneNumber: String?,
        syncStatus: String = OfflineSyncStatus.NotSynced.name,
        updatedAt: Long = System.currentTimeMillis(),
        txnId: String,
    )

    @Query(
        "SELECT id FROM householdmember WHERE household_id = :householdId AND phone_number_category = :category AND isActive = 1",
    )
    suspend fun getActiveMemberIdsByPhoneCategory(
        householdId: Long,
        category: String,
    ): List<Long>

    @Query(
        "UPDATE householdmember SET phone_number = :phoneNumber, sync_status = :syncStatus, updated_at = :updatedAt, txnId = :txnId WHERE id = :id",
    )
    suspend fun updatePhoneNumberById(
        id: Long,
        phoneNumber: String?,
        syncStatus: String = OfflineSyncStatus.NotSynced.name,
        updatedAt: Long = System.currentTimeMillis(),
        txnId: String,
    )

    @Query("UPDATE HouseholdMember SET household_id = :householdId, sync_status =:syncStatus, updated_at =:updatedAt, txnId =:txnId WHERE fhir_id = :memberFhirId")
    suspend fun updateHouseholdHeadAndRelationShipForMember(
        memberFhirId: String,
        householdId: Long,
        syncStatus: String = OfflineSyncStatus.NotSynced.name,
        updatedAt: Long = System.currentTimeMillis(),
        txnId: String,
    )

    @Query("UPDATE HouseholdMember SET sync_status =:syncStatus, txnId =:txnId WHERE id = :memberId AND (:isPregnant IS NULL OR :isPregnant IS NOT NULL)")
    suspend fun updatePregnantStatus(
        memberId: Long,
        isPregnant: Boolean,
        syncStatus: String = OfflineSyncStatus.NotSynced.name,
        txnId: String,
    )

    @Query("SELECT * FROM HouseholdMember WHERE household_id = :householdId AND id != :patientId AND isActive=1 AND substr(date_of_birth, 1, 10) < date('now','-10 years') ")
    suspend fun getOtherHouseholdExcludeTBPatient(
        householdId: Long,
        patientId: Long,
    ): List<HouseholdMemberEntity>

    @Query("SELECT fhir_id FROM HouseholdMember WHERE id =:hhmId")
    suspend fun getMemberFhirIdByLocalId(hhmId: Long): String?

    /**
     * Batch form of [getMemberFhirIdByLocalId] - one query for every id instead of one query per
     * member, keyed by local id.
     */
    @Query("SELECT id, fhir_id FROM HouseholdMember WHERE id IN (:hhmIds)")
    suspend fun getMemberFhirIdsByLocalIds(hhmIds: List<Long>): Map<@MapColumn("id") Long, @MapColumn("fhir_id") String?>

    @Query("UPDATE HouseholdMember SET txnId = :txnId WHERE id = :id")
    suspend fun updateTxnId(
        id: Long,
        txnId: String,
    )

    @Query("SELECT COUNT(id) FROM HouseholdMember WHERE disability='present' AND household_id=:householdId")
    suspend fun getDisabilityMembersCountForHousehold(householdId: Long): Int

    @Query(
        """
        UPDATE HouseholdMember
        SET guardian_hh_member_id = (
            SELECT guardian.id
            FROM HouseholdMember AS guardian
            WHERE guardian.fhir_id = HouseholdMember.guardian_hh_member_fhir_id
        )
        WHERE guardian_hh_member_fhir_id IS NOT NULL
        """,
    )
    suspend fun updateGuardianHhIds(): Int

    /**
     * Internal raw-query entry point. Use [getServiceMembers] instead.
     *
     * **observedEntities** ensures Room re-delivers LiveData whenever any of the
     * three underlying tables change.
     */
    @RawQuery(observedEntities = [HouseholdEntity::class, HouseholdMemberEntity::class, MemberAssessmentHistoryEntity::class])
    fun getServiceMembersRaw(query: SimpleSQLiteQuery): LiveData<List<HouseholdMemberWithTb>>

    /**
     * Returns a live list of members with last-activity info.
     *
     * **Filters** (all optional):
     * @param searchInput match against member name, phone number, or national ID/BRN; blank = no filter
     * @param filterBySs whitelist of Shasthya Shebika IDs; empty = no filter
     * @param filterBySubVillages whitelist of sub-village IDs; empty = no filter
     * @param staticFilter selected static service bucket to apply
     *
     */
    fun getServiceMembers(
        searchInput: String?,
        filterBySs: List<Long>,
        filterBySubVillages: List<Long>,
        staticFilter: ServiceStaticFilter,
        /** FO/PO: members may have no household; use member-level joins and sub-village like external flow. */
        allowNullHousehold: Boolean = false,
        qrCode: String? = null,
        restrictExternalToSkCreator: Boolean = false,
    ): LiveData<List<HouseholdMemberWithTb>> {
        val query = ServiceMemberQueryBuilder.buildListQuery(
            searchInput = searchInput,
            filterBySs = filterBySs,
            filterBySubVillages = filterBySubVillages,
            staticFilter = staticFilter,
            allowNullHousehold = allowNullHousehold,
            qrCode = qrCode,
            restrictExternalToSkCreator = restrictExternalToSkCreator,
        )
        return attachAssessmentHistoryToMembers(getServiceMembersRaw(query))
    }

    @Query(
        """
        SELECT memberId, serviceProvided, visitDate, customStatus
        FROM MemberAssessmentHistory
        WHERE memberId IN (:memberIds)
            AND serviceProvided IS NOT NULL AND serviceProvided != ''
        ORDER BY visitDate DESC, id DESC
        """,
    )
    fun getServiceIconsForMembers(
        memberIds: List<Long>,
    ): LiveData<List<MemberServiceIconRow>>

    @Query(
        """
        SELECT * FROM MemberAssessmentHistory
        WHERE memberId IN (:memberIds)
        ORDER BY visitDate DESC, id DESC
        """,
    )
    fun getAssessmentHistoryForMembers(
        memberIds: List<Long>,
    ): LiveData<List<MemberAssessmentHistoryEntity>>

    private fun attachAssessmentHistoryToMembers(
        membersLiveData: LiveData<List<HouseholdMemberWithTb>>,
    ): LiveData<List<HouseholdMemberWithTb>> {
        val result = MediatorLiveData<List<HouseholdMemberWithTb>>()
        var latestMembers: List<HouseholdMemberWithTb> = emptyList()
        var historySource: LiveData<List<MemberServiceIconRow>>? = null

        fun attachHistory(history: List<MemberServiceIconRow>?) {
            val grouped = history.orEmpty().groupBy { it.memberId }
            result.value = latestMembers.map { member ->
                member.apply {
                    assessmentHistory = grouped[member.id].orEmpty().map { row ->
                        MemberAssessmentHistoryEntity(
                            memberId = row.memberId,
                            visitDate = row.visitDate,
                            serviceProvided = row.serviceProvided,
                            customStatus = row.customStatus,
                            latestVisit = false,
                            referralStatus = null,
                            referralReason = null,
                        )
                    }
                }
            }
        }

        result.addSource(membersLiveData) { members ->
            latestMembers = members
            historySource?.let { result.removeSource(it) }
            val memberIds = members.map { it.id }
            if (memberIds.isEmpty()) {
                result.value = emptyList()
                return@addSource
            }
            val newHistorySource = getServiceIconsForMembers(memberIds)
            historySource = newHistorySource
            result.addSource(newHistorySource, ::attachHistory)
        }

        return result
    }

    /**
     * Combined count query: returns a single row with one `cnt_<index>` column per requested
     * filter (see [ServiceMemberCountQueryBuilder]). Read via [getServiceMemberCounts].
     */
    @RawQuery
    fun getServiceMemberCountsCursor(query: SimpleSQLiteQuery): Cursor

    /**
     * Returns counts for [filters] in a single pass over the member table.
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
    ): Map<ServiceStaticFilter, Int> {
        if (filters.isEmpty()) return emptyMap()
        val query = ServiceMemberCountQueryBuilder.buildCombinedCountQuery(
            filters = filters,
            searchInput = searchInput,
            filterBySs = filterBySs,
            filterBySubVillages = filterBySubVillages,
            allowNullHousehold = allowNullHousehold,
            qrCode = qrCode,
            restrictExternalToSkCreator = restrictExternalToSkCreator,
        )
        val counts = LinkedHashMap<ServiceStaticFilter, Int>()
        getServiceMemberCountsCursor(query).use { cursor ->
            if (cursor.moveToFirst()) {
                filters.forEachIndexed { index, filter ->
                    val columnIndex = cursor.getColumnIndex("${ServiceMemberCountQueryBuilder.COUNT_COLUMN_PREFIX}$index")
                    counts[filter] = if (columnIndex >= 0) cursor.getInt(columnIndex) else 0
                }
            } else {
                filters.forEach { counts[it] = 0 }
            }
        }
        return counts
    }

    /**
     * Retrieves a member and their associated assessment history, sorted by visit date in descending order.
     * Uses a LEFT JOIN to combine [HouseholdMemberEntity] and [MemberAssessmentHistoryEntity] in a single query.
     *
     * Recent pregnancy is not included here; [org.medtroniclabs.uhis.db.local.RoomHelper.getMemberWithAssessmentHistory]
     * composes the full [org.medtroniclabs.uhis.db.response.MemberAssessmentHistoryResponse], including the
     * pregnancy episode with the latest [org.medtroniclabs.uhis.db.entity.PregnancyDetail.endAt].
     *
     * @param memberId The local ID of the member to retrieve.
     * @return A map where the key is the member entity and the value is a list of their assessment histories.
     */
    @Transaction
    @Query("SELECT * FROM HouseHoldMember AS hhm LEFT JOIN memberassessmenthistory AS mah ON hhm.id = mah.memberId WHERE hhm.id = :memberId ORDER BY mah.visitDate DESC, mah.encounterId DESC")
    fun getMemberWithAssessmentHistory(memberId: Long): LiveData<Map<HouseholdMemberEntity, List<MemberAssessmentHistoryEntity>>?>

    @Query("SELECT * FROM HouseHoldMember WHERE qr_code = :qrCode AND (:memberId IS NULL OR id != :memberId)")
    suspend fun getMemberByQRCode(
        qrCode: String,
        memberId: Long?,
    ): List<HouseholdMemberEntity>
}
