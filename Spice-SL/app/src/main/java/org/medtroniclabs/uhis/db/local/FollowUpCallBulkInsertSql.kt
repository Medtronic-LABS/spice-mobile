package org.medtroniclabs.uhis.db.local

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import org.medtroniclabs.uhis.db.entity.EntitiesName.FOLLOW_UP_CALL
import org.medtroniclabs.uhis.db.entity.FollowUpCall

/**
 * Builds chunked multi-row `INSERT OR REPLACE ... VALUES (...), (...), ...` statements for
 * downloaded [FollowUpCall] rows, in place of Room's generated list `@Insert`, which binds and
 * steps once per row. Same approach as [FollowUpBulkInsertSql].
 *
 * Wired into [org.medtroniclabs.uhis.db.dao.FollowUpCallsDao.insertDownloadedCalls].
 */
object FollowUpCallBulkInsertSql {
    /**
     * 17 columns x 52 rows = 884 bound parameters, under SQLite's default limit of 999.
     */
    const val CHUNK_SIZE = 52

    private const val COLUMN_COUNT = 17

    /**
     * Splits [rows] into [CHUNK_SIZE]-sized groups and builds one query per group.
     */
    fun buildChunkedQueries(rows: List<FollowUpCall>): List<SupportSQLiteQuery> = rows.chunked(CHUNK_SIZE).map { chunk -> buildQuery(chunk) }

    /**
     * Builds one statement for every row in [chunk].
     *
     * A row with `id == 0L` binds `NULL` so SQLite assigns a new id, as Room does for an
     * `autoGenerate` key; binding `0` would put every such row on the same key. A downloaded call
     * keeps the id it arrived with. Enum and Boolean columns are bound as Room's converters store
     * them: the enum name, and 1/0 (`NULL` for a missing [FollowUpCall.isWillingToVisitUHC]).
     */
    private fun buildQuery(chunk: List<FollowUpCall>): SupportSQLiteQuery {
        val columnsSql = "id, followUpId, callDate, duration, attempts, status, callType, " +
            "isWillingToVisitUHC, reason, otherReason, wrongNumber, isSynced, latitude, longitude, " +
            "calledByUserId, calledByUserFullName, calledByUserRole"
        val oneRowPlaceholders = "(${List(COLUMN_COUNT) { "?" }.joinToString(", ")})"
        val allRowsPlaceholders = List(chunk.size) { oneRowPlaceholders }.joinToString(", ")
        val sql = "INSERT OR REPLACE INTO $FOLLOW_UP_CALL ($columnsSql) VALUES $allRowsPlaceholders"

        val args = ArrayList<Any?>(chunk.size * COLUMN_COUNT)
        chunk.forEach { row ->
            args.add(if (row.id == 0L) null else row.id)
            args.add(row.followUpId)
            args.add(row.callDate)
            args.add(row.duration)
            args.add(row.attempts)
            args.add(row.status.name)
            args.add(row.callType)
            args.add(row.isWillingToVisitUHC?.let { if (it) 1L else 0L })
            args.add(row.reason)
            args.add(row.otherReason)
            args.add(if (row.wrongNumber) 1L else 0L)
            args.add(if (row.isSynced) 1L else 0L)
            args.add(row.latitude)
            args.add(row.longitude)
            args.add(row.calledByUserId)
            args.add(row.calledByUserFullName)
            args.add(row.calledByUserRole)
        }
        return SimpleSQLiteQuery(sql, args.toArray())
    }
}
