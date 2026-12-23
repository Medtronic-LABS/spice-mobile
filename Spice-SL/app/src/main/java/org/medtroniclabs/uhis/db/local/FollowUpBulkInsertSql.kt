package org.medtroniclabs.uhis.db.local

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import org.medtroniclabs.uhis.db.entity.EntitiesName.FOLLOW_UP
import org.medtroniclabs.uhis.db.entity.FollowUp

/**
 * Builds chunked multi-row `INSERT OR REPLACE ... VALUES (...), (...), ...` statements for
 * downloaded [FollowUp] rows, in place of Room's generated list `@Insert`, which binds and steps
 * once per row. Same approach as [PregnancyDetailBulkInsertSql].
 *
 * Wired into [org.medtroniclabs.uhis.db.dao.FollowUpDao.insertOrUpdateFromBE].
 *
 * No unit test, unlike [FollowUpCallBulkInsertSql]: building a [FollowUp] runs its `provenance`
 * initializer, which reads `SecuredPreference` and throws outside a real Android context. It is
 * verified on a device instead.
 */
object FollowUpBulkInsertSql {
    /**
     * 25 columns x 36 rows = 900 bound parameters, under SQLite's default limit of 999.
     */
    const val CHUNK_SIZE = 36

    private const val COLUMN_COUNT = 25

    /**
     * Splits [rows] into [CHUNK_SIZE]-sized groups and builds one query per group.
     */
    fun buildChunkedQueries(rows: List<FollowUp>): List<SupportSQLiteQuery> = rows.chunked(CHUNK_SIZE).map { chunk -> buildQuery(chunk) }

    /**
     * Builds one statement for every row in [chunk].
     *
     * `referenceId` is the local auto-generated key, so a row with `referenceId == 0L` binds
     * `NULL` and SQLite assigns a new one, as Room does for a single-row `@Insert`. Binding `0`
     * would put every new row on the same key, and `OR REPLACE` would keep only the last.
     * Enum and Boolean columns are bound as Room's converters store them: the enum name, and 1/0.
     */
    private fun buildQuery(chunk: List<FollowUp>): SupportSQLiteQuery {
        val columnsSql = "referenceId, id, householdId, memberId, encounterId, patientStatus, " +
            "currentPatientStatus, reason, attempts, successfulAttempts, unsuccessfulAttempts, type, " +
            "encounterType, encounterName, encounterDate, nextVisitDate, referredSiteId, referralFacilityType, " +
            "villageId, isCompleted, isWrongNumber, calledAt, syncStatus, updatedAt, txnId"
        val oneRowPlaceholders = "(${List(COLUMN_COUNT) { "?" }.joinToString(", ")})"
        val allRowsPlaceholders = List(chunk.size) { oneRowPlaceholders }.joinToString(", ")
        val sql = "INSERT OR REPLACE INTO $FOLLOW_UP ($columnsSql) VALUES $allRowsPlaceholders"

        val args = ArrayList<Any?>(chunk.size * COLUMN_COUNT)
        chunk.forEach { row ->
            args.add(if (row.referenceId == 0L) null else row.referenceId)
            args.add(row.id)
            args.add(row.householdId)
            args.add(row.memberId)
            args.add(row.encounterId)
            args.add(row.patientStatus)
            args.add(row.currentPatientStatus)
            args.add(row.reason)
            args.add(row.attempts)
            args.add(row.successfulAttempts)
            args.add(row.unsuccessfulAttempts)
            args.add(row.type)
            args.add(row.encounterType)
            args.add(row.encounterName)
            args.add(row.encounterDate)
            args.add(row.nextVisitDate)
            args.add(row.referredSiteId)
            args.add(row.referralFacilityType)
            args.add(row.villageId)
            args.add(if (row.isCompleted) 1L else 0L)
            args.add(if (row.isWrongNumber) 1L else 0L)
            args.add(row.calledAt)
            args.add(row.syncStatus.name)
            args.add(row.updatedAt)
            args.add(row.txnId)
        }
        return SimpleSQLiteQuery(sql, args.toArray())
    }
}
