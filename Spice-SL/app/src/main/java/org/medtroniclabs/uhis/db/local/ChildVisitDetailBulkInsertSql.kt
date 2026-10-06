package org.medtroniclabs.uhis.db.local

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import org.medtroniclabs.uhis.db.entity.ChildVisitDetail
import org.medtroniclabs.uhis.db.entity.EntitiesName.CHILD_VISIT_DETAIL

/**
 * Mirrors [org.medtroniclabs.uhis.db.local.MemberAssessmentHistoryBulkInsertSql] - builds a
 * single `INSERT OR REPLACE ... VALUES (...), (...), ...` statement for a chunk of
 * [ChildVisitDetail] rows, bypassing Room's generated `@Insert` adapter (which binds/steps/resets
 * once per row for a list insert). Every column on this entity is a plain `String?`/`Long?` - no
 * `TypeConverter` involved - so there is no separate serialization pass here, just chunked
 * SQL-string building.
 *
 * Wired into [org.medtroniclabs.uhis.db.dao.ChildVisitDetailDao.upsertAllByEpisodeId] in place of
 * the plain list `@Insert`.
 *
 * Pure Kotlin, no Android/Room-runtime dependency beyond the query types - independently testable.
 */
object ChildVisitDetailBulkInsertSql {
    /**
     * Conservative chunk size for this entity's 7 columns: SQLite's default bound-parameter limit
     * is 999, so 100 rows x 7 columns = 700 stays safely under that with margin for older/smaller
     * configured limits.
     */
    const val CHUNK_SIZE = 100

    private const val COLUMN_COUNT = 7

    /** Splits [rows] into [CHUNK_SIZE]-sized groups and builds one query per group. */
    fun buildChunkedQueries(rows: List<ChildVisitDetail>): List<SupportSQLiteQuery> = rows.chunked(CHUNK_SIZE).map { chunk -> buildQuery(chunk) }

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
    private fun buildQuery(chunk: List<ChildVisitDetail>): SupportSQLiteQuery {
        val columnsSql = "id, householdMemberLocalId, episodeId, childVisitNo, childCongenitalDefect, startAt, endAt"
        val oneRowPlaceholders = "(${List(COLUMN_COUNT) { "?" }.joinToString(", ")})"
        val allRowsPlaceholders = List(chunk.size) { oneRowPlaceholders }.joinToString(", ")
        val sql = "INSERT OR REPLACE INTO $CHILD_VISIT_DETAIL ($columnsSql) VALUES $allRowsPlaceholders"

        val args = ArrayList<Any?>(chunk.size * COLUMN_COUNT)
        chunk.forEach { row ->
            args.add(if (row.id == 0L) null else row.id)
            args.add(row.householdMemberLocalId)
            args.add(row.episodeId)
            args.add(row.childVisitNo)
            args.add(row.childCongenitalDefect)
            args.add(row.startAt)
            args.add(row.endAt)
        }
        return SimpleSQLiteQuery(sql, args.toArray())
    }
}
