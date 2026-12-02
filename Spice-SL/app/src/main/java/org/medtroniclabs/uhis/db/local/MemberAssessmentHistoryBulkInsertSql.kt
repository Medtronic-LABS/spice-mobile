package org.medtroniclabs.uhis.db.local

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import org.medtroniclabs.uhis.db.converters.OfflineStatusTypeConverter
import org.medtroniclabs.uhis.db.entity.EntitiesName.MEMBER_ASSESSMENT_HISTORY_ENTITY
import org.medtroniclabs.uhis.db.entity.MemberAssessmentHistoryEntity

/**
 * PROTOTYPE for UHIS-2678 - builds a single `INSERT OR REPLACE ... VALUES (...), (...), ...`
 * statement for a chunk of rows, bypassing Room's generated `@Insert` adapter (which compiles one
 * statement and executes it once per row: bind, step, reset). The batch insert is already wrapped
 * in one transaction either way (UHIS-2676 confirmed this empirically - wrapping the existing
 * per-row-executed insert in an explicit transaction produced no measurable change, meaning Room's
 * list `@Insert` already commits once for the whole batch, not once per row).
 *
 * A follow-up investigation (dropping every secondary index and measuring the raw insert alone)
 * found the actual SQL execution was only ~600ms of a ~8s phase - the real cost is Gson
 * serialization and SQL-string building, not index maintenance or per-row statement overhead.
 * [serializeJsonColumns] is split out as its own step so that cost can be measured separately from
 * [buildChunkedQueries]'s pure string-building work.
 *
 * Pure Kotlin, no Android/Room-runtime dependency beyond the query types - independently testable.
 */
object MemberAssessmentHistoryBulkInsertSql {
    /**
     * Conservative chunk size for this entity's 19 columns: SQLite's default bound-parameter limit
     * is 999, so 50 rows x 19 columns = 950 stays safely under that with margin for older/smaller
     * configured limits, while still cutting ~6000 rows down to ~120 statement executions instead
     * of one per row.
     */
    const val CHUNK_SIZE = 50

    private const val COLUMN_COUNT = 19

    private val converter = OfflineStatusTypeConverter()

    /** The two Gson-serialized JSON columns for one row, precomputed ahead of SQL-string building. */
    data class SerializedJsonColumns(
        val customStatusJson: String?,
        val observationsJson: String?,
    )

    /**
     * Runs both Gson-serialized columns (`customStatus`, `observations`) for every row in [rows],
     * in the same order, as its own pass - so this cost can be timed separately from the pure
     * string-building work in [buildChunkedQueries].
     */
    fun serializeJsonColumns(rows: List<MemberAssessmentHistoryEntity>): List<SerializedJsonColumns> =
        rows.map { row ->
            SerializedJsonColumns(
                customStatusJson = converter.fromArrayList(row.customStatus),
                observationsJson = converter.fromMemberAssessmentObservations(row.observations),
            )
        }

    /**
     * Splits [rows] into [CHUNK_SIZE]-sized groups and builds one query per group. [serializedJsonColumns]
     * must be the result of calling [serializeJsonColumns] on this same [rows] list, in the same order.
     */
    fun buildChunkedQueries(
        rows: List<MemberAssessmentHistoryEntity>,
        serializedJsonColumns: List<SerializedJsonColumns>,
    ): List<SupportSQLiteQuery> = rows.zip(serializedJsonColumns).chunked(CHUNK_SIZE).map { chunk -> buildQuery(chunk) }

    /**
     * Builds one `INSERT OR REPLACE` statement covering every row in [chunk].
     *
     * `id` needs the same handling Room's own generated adapter gives an `autoGenerate` primary
     * key: a row with `id == 0L` (no existing local match, per [AssessmentHistoryResolver]) must
     * bind `NULL` for that column, not the literal `0`, so SQLite assigns a fresh rowid the same
     * way it would for a single-row `@Insert`. Binding a literal `0` for every such row would make
     * them all collide on the same primary key, and `OR REPLACE` would then silently delete-and-
     * reinsert over itself, keeping only the last one - real, silent data loss if this is wrong.
     */
    private fun buildQuery(chunk: List<Pair<MemberAssessmentHistoryEntity, SerializedJsonColumns>>): SupportSQLiteQuery {
        val columnsSql = "id, memberFhirId, memberId, visitDate, serviceProvided, encounterId, " +
            "customStatus, latestVisit, referralStatus, referralFacilityType, referralReason, " +
            "nextFollowUpDate, serviceProvidedByName, serviceProvidedByRole, facilityName, " +
            "practitionerId, observations, shasthyaShebikaId, localAssessmentId"
        val oneRowPlaceholders = "(${List(COLUMN_COUNT) { "?" }.joinToString(", ")})"
        val allRowsPlaceholders = List(chunk.size) { oneRowPlaceholders }.joinToString(", ")
        val sql = "INSERT OR REPLACE INTO $MEMBER_ASSESSMENT_HISTORY_ENTITY ($columnsSql) VALUES $allRowsPlaceholders"

        val args = ArrayList<Any?>(chunk.size * COLUMN_COUNT)
        chunk.forEach { (row, json) ->
            args.add(if (row.id == 0L) null else row.id)
            args.add(row.memberFhirId)
            args.add(row.memberId)
            args.add(row.visitDate)
            args.add(row.serviceProvided)
            args.add(row.encounterId)
            args.add(json.customStatusJson)
            args.add(if (row.latestVisit) 1L else 0L)
            args.add(row.referralStatus)
            args.add(row.referralFacilityType)
            args.add(row.referralReason)
            args.add(row.nextFollowUpDate)
            args.add(row.serviceProvidedByName)
            args.add(row.serviceProvidedByRole)
            args.add(row.facilityName)
            args.add(row.practitionerId)
            args.add(json.observationsJson)
            args.add(row.shasthyaShebikaId)
            args.add(row.localAssessmentId)
        }
        return SimpleSQLiteQuery(sql, args.toArray())
    }
}
