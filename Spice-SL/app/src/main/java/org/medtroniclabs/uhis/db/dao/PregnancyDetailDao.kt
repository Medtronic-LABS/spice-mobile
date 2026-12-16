package org.medtroniclabs.uhis.db.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Transaction
import androidx.sqlite.db.SupportSQLiteQuery
import org.medtroniclabs.uhis.db.entity.MemberClinicalEntity
import org.medtroniclabs.uhis.db.entity.PregnancyDetail
import org.medtroniclabs.uhis.db.local.PregnancyDetailBulkInsertSql

@Dao
interface PregnancyDetailDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePregnancyDetail(details: PregnancyDetail): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPregnancyDetails(list: List<PregnancyDetail>)

    /**
     * Executes a hand-built multi-row `INSERT OR REPLACE ... VALUES (...), (...), ...` statement
     * (one query covers a whole chunk of rows), as built by
     * [org.medtroniclabs.uhis.db.local.PregnancyDetailBulkInsertSql]. Called from
     * [upsertAllByEpisodeId] instead of [insertPregnancyDetails] to avoid Room's generated
     * adapter's per-row bind/execute/reset loop for the list overload.
     */
    @RawQuery
    suspend fun insertOrReplaceBulk(query: SupportSQLiteQuery): Int

    @Query("DELETE FROM PregnancyDetail WHERE householdMemberLocalId = :hhmLocalId")
    suspend fun updatePregnancyAnc(hhmLocalId: Long)

    /**
     * Moves pregnancy rows from a duplicate member local id onto the row we keep before that
     * duplicate is deleted during status stamp recovery.
     */
    @Query(
        """
        UPDATE PregnancyDetail
        SET householdMemberLocalId = :toMemberId
        WHERE householdMemberLocalId = :fromMemberId
        """,
    )
    suspend fun remapHouseholdMemberLocalId(
        fromMemberId: Long,
        toMemberId: Long,
    ): Int

    @Query("SELECT ancVisitNo as visitCount FROM PregnancyDetail WHERE householdMemberLocalId=:hhmLocalId ORDER BY CASE WHEN ancVisitNo IS NULL THEN 0 ELSE 1 END DESC, ancVisitNo DESC, id DESC Limit 1")
    suspend fun getAncDetail(hhmLocalId: Long): MemberClinicalEntity?

    @Query("SELECT pncVisitNo as visitCount FROM PregnancyDetail WHERE householdMemberLocalId = :hhmLocalId ORDER BY CASE WHEN pncVisitNo IS NULL THEN 0 ELSE 1 END DESC, pncVisitNo DESC, id DESC Limit 1")
    suspend fun getPncDetail(hhmLocalId: Long): MemberClinicalEntity?

    @Query("SELECT * FROM PregnancyDetail WHERE householdMemberLocalId=:hhmLocalId ORDER BY endAt DESC, id DESC Limit 1")
    suspend fun getPregnancyDetailByPatientId(hhmLocalId: Long): PregnancyDetail?

    @Query("SELECT * FROM PregnancyDetail WHERE householdMemberLocalId = :hhmLocalId ORDER BY endAt DESC, id DESC LIMIT 1")
    fun observeRecentPregnancyDetail(hhmLocalId: Long): LiveData<PregnancyDetail?>

    @Query("SELECT * FROM PregnancyDetail WHERE householdMemberLocalId = :hhmLocalId ORDER BY endAt DESC, id DESC")
    fun observePregnancyDetails(hhmLocalId: Long): LiveData<List<PregnancyDetail>>

    @Query("SELECT * FROM PregnancyDetail WHERE pregnancyEpisodeId IN (:episodeIds)")
    suspend fun getByPregnancyEpisodeIds(episodeIds: List<String>): List<PregnancyDetail>

    /**
     * Upserts every rebuilt row in [details] by its `pregnancyEpisodeId` (unique per episode)
     * instead of blindly inserting - a repeated rebuild for an episode updates that row rather
     * than losing its `id` and creating a duplicate (which would break anything referencing it,
     * e.g. `MemberClinicalEntity` visit-count queries keyed off the latest row).
     *
     * Batched regardless of how many members/episodes [details] spans: one lookup query for every
     * existing row plus one batch insert, instead of a select-then-insert pair per episode - the
     * shape that made a large sync's rebuild slow (see
     * `docs/pregnancy-detail-rebuild-implementation-plan.md`).
     */
    @Transaction
    suspend fun upsertAllByEpisodeId(details: List<PregnancyDetail>) {
        if (details.isEmpty()) return
        val existingByEpisodeId = getByPregnancyEpisodeIds(details.mapNotNull { it.pregnancyEpisodeId }).associateBy { it.pregnancyEpisodeId }
        details.forEach { detail ->
            existingByEpisodeId[detail.pregnancyEpisodeId]?.let { detail.id = it.id }
        }
        PregnancyDetailBulkInsertSql.buildChunkedQueries(details).forEach { insertOrReplaceBulk(it) }
    }

    @Query("DELETE from PregnancyDetail")
    suspend fun deleteAllPregnancyDetails()
}
