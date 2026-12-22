package org.medtroniclabs.uhis.db.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import org.medtroniclabs.uhis.data.offlinesync.model.AssessmentDetails
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineSyncStatus
import org.medtroniclabs.uhis.db.entity.AssessmentEntity
import org.medtroniclabs.uhis.db.entity.SignsAndSymptomsEntity

@Dao
interface AssessmentDAO {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssessment(memberEntity: AssessmentEntity): Long

    @Update
    suspend fun updateOtherAssessmentDetails(assessmentEntity: AssessmentEntity)

    @Query("SELECT * FROM Assessment WHERE memberId = :memberId ORDER BY id DESC LIMIT 1")
    suspend fun getLatestAssessmentForMember(memberId: Long): AssessmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSymptoms(symptomEntity: List<SignsAndSymptomsEntity>)

    @Query("SELECT * FROM SymptomEntity WHERE LOWER(type) = LOWER(:type) ORDER BY display_order")
    suspend fun getSymptomListByType(type: String): List<SignsAndSymptomsEntity>

    @Query(
        "SELECT a.id, a.householdMemberLocalId, a.villageId, a.assessmentType, a.assessmentDetails, a.patientId, a.referralStatus, a.referredReason, a.otherDetails, a.callResult, a.memberId, a.householdId, a.isReferred, a.created_at AS createdAt, a.followUpId, a.latitude, a.longitude, a.txnId, a.status as status, a.shasthyaShebikaId, a.version FROM Assessment AS a " +
            "WHERE a.sync_status IN (:status) AND a.householdMemberLocalId =:hhmId",
    )
    suspend fun getUnSyncedAssessmentByHHMId(
        hhmId: Long,
        status: List<String> = listOf(OfflineSyncStatus.NotSynced.name, OfflineSyncStatus.NetworkError.name),
    ): List<AssessmentDetails>

    @Query(
        "SELECT a.id, a.householdMemberLocalId, a.villageId, a.assessmentType, a.assessmentDetails, hhm.patient_id as patientId, a.referralStatus, a.referredReason, a.otherDetails, a.callResult, hhm.fhir_id as memberId, hh.fhir_id as householdId, a.isReferred, a.created_at AS createdAt, a.followUpId, a.latitude, a.longitude, a.txnId, a.status as status, a.shasthyaShebikaId, a.version FROM Assessment AS a " +
            "INNER JOIN HouseholdMember AS hhm ON a.householdMemberLocalId = hhm.id " +
            "LEFT JOIN Household AS hh ON hhm.household_id = hh.id " +
            "WHERE a.id NOT IN (:addedAssessmentIds) AND hhm.fhir_id IS NOT NULL AND (hh.id IS NULL OR hh.fhir_id IS NOT NULL) AND a.sync_status IN (:status)",
    )
    suspend fun getOtherUnSyncedAssessments(
        addedAssessmentIds: List<String>,
        status: List<String> = listOf(OfflineSyncStatus.NotSynced.name, OfflineSyncStatus.NetworkError.name),
    ): List<AssessmentDetails>

    @Query("SELECT COUNT(id) FROM Assessment where sync_status IN (:syncStatus)")
    suspend fun getUnSyncedCount(syncStatus: List<String> = listOf(OfflineSyncStatus.NotSynced.name, OfflineSyncStatus.NetworkError.name)): Int

    @Query("DELETE FROM Assessment")
    suspend fun deleteAllAssessments()

    @Query("UPDATE Assessment SET sync_status =:syncStatus, updated_at =:updatedAt WHERE id IN (:ids)")
    suspend fun updateInProgress(
        ids: List<String>,
        syncStatus: String,
        updatedAt: Long = System.currentTimeMillis(),
    )

    @Query("UPDATE Assessment SET txnId = :txnId WHERE id = :id")
    suspend fun updateTxnId(
        id: Long,
        txnId: String,
    )

    @Query("UPDATE Assessment SET sync_status = :syncStatus WHERE id = :id")
    suspend fun updateSyncStatus(
        id: Long,
        syncStatus: String,
    )

    @Query("UPDATE Assessment SET sync_status = :toStatus WHERE sync_status = :fromStatus")
    suspend fun updateSyncStatusForAll(
        fromStatus: String,
        toStatus: String,
    )

    /**
     * Moves assessments from a duplicate member local id onto the row we keep before that
     * duplicate is deleted during status stamp recovery.
     */
    @Query(
        """
        UPDATE Assessment
        SET householdMemberLocalId = :toMemberId
        WHERE householdMemberLocalId = :fromMemberId
        """,
    )
    suspend fun remapHouseholdMemberLocalId(
        fromMemberId: Long,
        toMemberId: Long,
    ): Int

    /**
     * Stamps the backend id onto an assessment once the sync status check confirms it.
     *
     * Assessments are the entity this matters most for: they are never downloaded back, so
     * this is their only route out of a pending state. A stamp that silently does nothing
     * leaves them unsynced and re-uploaded on every later cycle.
     *
     * See [HouseholdDAO.updateHouseholdFhirId] for why this is a typed query rather than a
     * raw one, and what the returned row count is for.
     */
    @Query(
        """
        UPDATE Assessment
        SET fhir_id = COALESCE(:fhirId, fhir_id),
            updated_at = :updatedAt,
            sync_status = CASE
                WHEN sync_status IN ('InProgress', 'NetworkError') THEN :status
                ELSE sync_status
            END
        WHERE id = :id
        """,
    )
    suspend fun updateAssessmentFhirId(
        id: Long,
        fhirId: String?,
        status: String,
        updatedAt: Long = System.currentTimeMillis(),
    ): Int

    @Query("SELECT * FROM SymptomEntity WHERE LOWER(type) = LOWER(:type) ORDER BY display_order")
    fun getSymptomListByTypeForNCD(type: String): LiveData<List<SignsAndSymptomsEntity>>

    @Query("SELECT * FROM SymptomEntity ORDER BY display_order")
    suspend fun getSymptomList(): List<SignsAndSymptomsEntity>

    @Query("SELECT * FROM ASSESSMENT WHERE id = :assessmentId")
    suspend fun getAssessment(assessmentId: Long): AssessmentEntity
}
