package org.medtroniclabs.uhis.db.local

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import org.medtroniclabs.uhis.db.entity.EntitiesName.PREGNANCY_DETAIL
import org.medtroniclabs.uhis.db.entity.PregnancyDetail

/**
 * Mirrors [org.medtroniclabs.uhis.db.local.MemberAssessmentHistoryBulkInsertSql] - builds a
 * single `INSERT OR REPLACE ... VALUES (...), (...), ...` statement for a chunk of
 * [PregnancyDetail] rows, bypassing Room's generated `@Insert` adapter (which binds/steps/resets
 * once per row for a list insert). Unlike the assessment-history entity, none of this entity's
 * columns go through a `TypeConverter` - every field is already a plain `String?`/`Long?`/
 * `Double?`/`Int?` - so there is no separate serialization pass here, just chunked SQL-string
 * building.
 *
 * Wired into [org.medtroniclabs.uhis.db.dao.PregnancyDetailDao.upsertAllByEpisodeId] in place of
 * the plain list `@Insert`.
 *
 * Pure Kotlin, no Android/Room-runtime dependency beyond the query types - independently testable.
 */
object PregnancyDetailBulkInsertSql {
    /**
     * Conservative chunk size for this entity's 26 columns: SQLite's default bound-parameter
     * limit is 999, so 35 rows x 26 columns = 910 stays safely under that with margin for
     * older/smaller configured limits.
     */
    const val CHUNK_SIZE = 35

    private const val COLUMN_COUNT = 26

    /** Splits [rows] into [CHUNK_SIZE]-sized groups and builds one query per group. */
    fun buildChunkedQueries(rows: List<PregnancyDetail>): List<SupportSQLiteQuery> = rows.chunked(CHUNK_SIZE).map { chunk -> buildQuery(chunk) }

    /**
     * Builds one `INSERT OR REPLACE` statement covering every row in [chunk].
     *
     * `id` needs the same handling Room's own generated adapter gives an `autoGenerate` primary
     * key: a row with `id == 0L` (no existing local match) must bind `NULL` for that column, not
     * the literal `0`, so SQLite assigns a fresh rowid the same way it would for a single-row
     * `@Insert`. Binding a literal `0` for every such row would make them all collide on the same
     * primary key, and `OR REPLACE` would then silently delete-and-reinsert over itself, keeping
     * only the last one - real, silent data loss if this is wrong.
     */
    private fun buildQuery(chunk: List<PregnancyDetail>): SupportSQLiteQuery {
        val columnsSql = "id, householdMemberLocalId, householdMemberId, pregnancyEpisodeId, " +
            "lastMenstrualPeriod, estimatedDeliveryDate, gravida, parity, numberOfLivingChildren, " +
            "ageOfLastChild, ancVisitNo, pregnantWomanExistingIllness, highRiskPregnantWoman, " +
            "gapsInAnc, ancWeight, ancBmi, ancVisitDate, pncVisitNo, pncIllness, highRiskMother, gapsInPnc, " +
            "dateOfDelivery, complicationsDuringDelivery, typeOfAbortion, startAt, endAt"
        val oneRowPlaceholders = "(${List(COLUMN_COUNT) { "?" }.joinToString(", ")})"
        val allRowsPlaceholders = List(chunk.size) { oneRowPlaceholders }.joinToString(", ")
        val sql = "INSERT OR REPLACE INTO $PREGNANCY_DETAIL ($columnsSql) VALUES $allRowsPlaceholders"

        val args = ArrayList<Any?>(chunk.size * COLUMN_COUNT)
        chunk.forEach { row ->
            args.add(if (row.id == 0L) null else row.id)
            args.add(row.householdMemberLocalId)
            args.add(row.householdMemberId)
            args.add(row.pregnancyEpisodeId)
            args.add(row.lastMenstrualPeriod)
            args.add(row.estimatedDeliveryDate)
            args.add(row.gravida)
            args.add(row.parity)
            args.add(row.numberOfLivingChildren)
            args.add(row.ageOfLastChild)
            args.add(row.ancVisitNo)
            args.add(row.pregnantWomanExistingIllness)
            args.add(row.highRiskPregnantWoman)
            args.add(row.gapsInAnc)
            args.add(row.ancWeight)
            args.add(row.ancBmi)
            args.add(row.ancVisitDate)
            args.add(row.pncVisitNo)
            args.add(row.pncIllness)
            args.add(row.highRiskMother)
            args.add(row.gapsInPnc)
            args.add(row.dateOfDelivery)
            args.add(row.complicationsDuringDelivery)
            args.add(row.typeOfAbortion)
            args.add(row.startAt)
            args.add(row.endAt)
        }
        return SimpleSQLiteQuery(sql, args.toArray())
    }
}
