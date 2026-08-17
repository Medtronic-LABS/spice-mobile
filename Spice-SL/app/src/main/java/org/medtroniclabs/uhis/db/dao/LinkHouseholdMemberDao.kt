package org.medtroniclabs.uhis.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.common.DefinedParams.ASSIGNED
import org.medtroniclabs.uhis.data.offlinesync.model.HouseholdMemberFhirId
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineSyncStatus
import org.medtroniclabs.uhis.db.entity.LinkHouseholdMember

@Dao
interface LinkHouseholdMemberDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(linkHHM: LinkHouseholdMember): Long

    @Query("DELETE FROM LinkHouseholdMember WHERE memberId IN (:memberIds)")
    suspend fun delete(memberIds: List<String>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(linkHHM: List<LinkHouseholdMember>)

    @Query("DELETE FROM LinkHouseholdMember")
    suspend fun deleteAllLinkHouseholdMember()

    @Query("UPDATE LinkHouseholdMember SET syncStatus =:syncStatus WHERE memberId IN (:ids)")
    suspend fun updateInProgress(
        ids: List<String>,
        syncStatus: String,
    )

    @Query("UPDATE LinkHouseholdMember SET status = :status, syncStatus = :syncStatus WHERE memberId = :memberId")
    suspend fun updateMemberAsAssigned(
        memberId: String,
        status: String = ASSIGNED,
        syncStatus: OfflineSyncStatus = OfflineSyncStatus.NotSynced,
    )

    @Query("SELECT hhm.id as hhmId, hhm.fhir_id as hhmFhirId FROM HouseholdMember AS hhm INNER JOIN LinkHouseholdMember AS lhhm ON hhm.fhir_id = lhhm.memberId WHERE hhm.patient_id = :patientId AND lhhm.status = :status")
    suspend fun getUnAssignedParentFhirId(
        patientId: String,
        status: String = DefinedParams.UnAssigned,
    ): List<HouseholdMemberFhirId>

    @Query("SELECT hhm.id as hhmId, hhm.fhir_id as hhmFhirId FROM HouseholdMember AS hhm INNER JOIN LinkHouseholdMember AS lhhm ON hhm.fhir_id = lhhm.memberId INNER JOIN HouseholdMember AS parent ON hhm.motherReferenceId = parent.id WHERE parent.patient_id = :parentId AND lhhm.status = :status")
    suspend fun getUnAssignedChildFhirIds(
        parentId: String,
        status: String = DefinedParams.UnAssigned,
    ): List<HouseholdMemberFhirId>

    @Query("UPDATE LinkHouseholdMember SET status = :status, syncStatus = :syncStatus WHERE memberId in (:memberIds)")
    suspend fun updateMembersAsAssigned(
        memberIds: List<String>,
        status: String = ASSIGNED,
        syncStatus: OfflineSyncStatus = OfflineSyncStatus.NotSynced,
    )
}
