package org.medtroniclabs.uhis.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Transaction
import androidx.sqlite.db.SupportSQLiteQuery
import org.medtroniclabs.uhis.db.entity.ChildVisitDetail
import org.medtroniclabs.uhis.db.entity.MemberClinicalEntity
import org.medtroniclabs.uhis.db.local.ChildVisitDetailBulkInsertSql

@Dao
interface ChildVisitDetailDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(detail: ChildVisitDetail): Long

    /**
     * Executes a hand-built multi-row `INSERT OR REPLACE ... VALUES (...), (...), ...` statement
     * (one query covers a whole chunk of rows), as built by
     * [org.medtroniclabs.uhis.db.local.ChildVisitDetailBulkInsertSql]. Called from
     * [upsertAllByEpisodeId] instead of [saveAll] to avoid Room's generated adapter's per-row
     * bind/execute/reset loop for the list overload.
     */
    @RawQuery
    suspend fun insertOrReplaceBulk(query: SupportSQLiteQuery): Int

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
        ChildVisitDetailBulkInsertSql.buildChunkedQueries(details).forEach { insertOrReplaceBulk(it) }
    }

    @Query("DELETE FROM ChildVisitDetail")
    suspend fun deleteAllChildVisitDetails()

    /**
     * Moves child-visit rows from a duplicate member local id onto the row we keep before that
     * duplicate is deleted during status stamp recovery.
     */
    @Query(
        """
        UPDATE ChildVisitDetail
        SET householdMemberLocalId = :toMemberId
        WHERE householdMemberLocalId = :fromMemberId
        """,
    )
    suspend fun remapHouseholdMemberLocalId(
        fromMemberId: Long,
        toMemberId: Long,
    ): Int
}
