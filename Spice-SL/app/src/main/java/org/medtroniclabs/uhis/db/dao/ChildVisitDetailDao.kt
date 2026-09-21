package org.medtroniclabs.uhis.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import org.medtroniclabs.uhis.db.entity.ChildVisitDetail
import org.medtroniclabs.uhis.db.entity.MemberClinicalEntity

@Dao
interface ChildVisitDetailDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(detail: ChildVisitDetail): Long

    @Query("SELECT childVisitNo as visitCount FROM ChildVisitDetail WHERE householdMemberLocalId=:hhmLocalId ORDER BY CASE WHEN childVisitNo IS NULL THEN 0 ELSE 1 END DESC, childVisitNo DESC, id DESC Limit 1")
    suspend fun getChildVisitDetail(hhmLocalId: Long): MemberClinicalEntity?

    @Query("SELECT * FROM ChildVisitDetail WHERE householdMemberLocalId = :hhmLocalId ORDER BY endAt DESC, id DESC LIMIT 1")
    suspend fun getByHouseholdMemberLocalId(hhmLocalId: Long): ChildVisitDetail?

    @Query("SELECT * FROM ChildVisitDetail WHERE episodeId IN (:episodeIds)")
    suspend fun getByEpisodeIds(episodeIds: List<String>): List<ChildVisitDetail>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAll(details: List<ChildVisitDetail>)

    /**
     * Upserts every rebuilt row in [details] by its `episodeId` (unique per child) instead of
     * blindly inserting - mirrors `PregnancyDetailDao.upsertAllByEpisodeId`, batched the same way.
     */
    @Transaction
    suspend fun upsertAllByEpisodeId(details: List<ChildVisitDetail>) {
        if (details.isEmpty()) return
        val existingByEpisodeId = getByEpisodeIds(details.mapNotNull { it.episodeId }).associateBy { it.episodeId }
        details.forEach { detail ->
            existingByEpisodeId[detail.episodeId]?.let { detail.id = it.id }
        }
        saveAll(details)
    }

    @Query("DELETE FROM ChildVisitDetail")
    suspend fun deleteAllChildVisitDetails()
}
