package org.medtroniclabs.uhis.db.local

import androidx.sqlite.db.SupportSQLiteProgram
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medtroniclabs.uhis.db.converters.OfflineStatusTypeConverter
import org.medtroniclabs.uhis.db.entity.MemberAssessmentHistoryEntity

class MemberAssessmentHistoryBulkInsertSqlTest {
    /** Records every bind call by 1-based column index, the way SQLite itself would apply them. */
    private class RecordingProgram : SupportSQLiteProgram {
        val bound = HashMap<Int, Any?>()

        override fun bindNull(index: Int) {
            bound[index] = null
        }

        override fun bindLong(
            index: Int,
            value: Long,
        ) {
            bound[index] = value
        }

        override fun bindDouble(
            index: Int,
            value: Double,
        ) {
            bound[index] = value
        }

        override fun bindString(
            index: Int,
            value: String,
        ) {
            bound[index] = value
        }

        override fun bindBlob(
            index: Int,
            value: ByteArray,
        ) {
            bound[index] = value
        }

        override fun clearBindings() {
            bound.clear()
        }

        override fun close() = Unit
    }

    private fun row(
        id: Long = 0,
        memberFhirId: String? = "fhir-1",
        memberId: Long? = 42L,
        visitDate: String? = "2026-01-01T00:00:00+00:00",
        serviceProvided: String? = "ANC",
        encounterId: String? = "enc-1",
        customStatus: ArrayList<String>? = null,
        latestVisit: Boolean = true,
    ) = MemberAssessmentHistoryEntity(
        id = id,
        memberFhirId = memberFhirId,
        memberId = memberId,
        visitDate = visitDate,
        serviceProvided = serviceProvided,
        encounterId = encounterId,
        customStatus = customStatus,
        latestVisit = latestVisit,
        referralStatus = null,
        referralReason = null,
    )

    /** Runs both real steps in sequence, the way OfflineSyncRepository does. */
    private fun queriesFor(rows: List<MemberAssessmentHistoryEntity>) =
        MemberAssessmentHistoryBulkInsertSql.buildChunkedQueries(rows, MemberAssessmentHistoryBulkInsertSql.serializeJsonColumns(rows))

    @Test
    fun buildChunkedQueries_singleChunk_forRowCountAtOrBelowChunkSize() {
        val rows = List(MemberAssessmentHistoryBulkInsertSql.CHUNK_SIZE) { row() }
        val queries = queriesFor(rows)
        assertEquals(1, queries.size)
    }

    @Test
    fun buildChunkedQueries_splitsIntoMultipleChunks_whenOverChunkSize() {
        val rows = List(MemberAssessmentHistoryBulkInsertSql.CHUNK_SIZE + 1) { row() }
        val queries = queriesFor(rows)
        assertEquals(2, queries.size)
    }

    @Test
    fun buildChunkedQueries_sqlHasOneValuesGroupPerRow() {
        val queries = queriesFor(List(3) { row() })
        val sql = queries.single().sql
        assertTrue(sql.startsWith("INSERT OR REPLACE INTO MemberAssessmentHistory"))
        assertEquals(3, sql.count { it == '(' } - 1)
    }

    @Test
    fun buildQuery_zeroId_bindsNull_soSqliteAutoAssignsRowid() {
        val query = queriesFor(listOf(row(id = 0))).single()
        val program = RecordingProgram()
        query.bindTo(program)
        // Column 1 of the (only) row is `id` - must be NULL, never the literal 0, or every new
        // row in a chunk would collide on the same primary key under INSERT OR REPLACE.
        assertNull(program.bound[1])
    }

    @Test
    fun buildQuery_nonZeroId_bindsActualValue_soExistingRowIsReplaced() {
        val query = queriesFor(listOf(row(id = 99L))).single()
        val program = RecordingProgram()
        query.bindTo(program)
        assertEquals(99L, program.bound[1])
    }

    @Test
    fun buildQuery_bindsColumnsInSchemaOrder_forSecondRowInSameChunk() {
        val first = row(id = 0, memberFhirId = "fhir-a", visitDate = "2026-01-01T00:00:00+00:00")
        val second = row(id = 7L, memberFhirId = "fhir-b", visitDate = "2026-02-02T00:00:00+00:00")
        val query = queriesFor(listOf(first, second)).single()
        val program = RecordingProgram()
        query.bindTo(program)

        // 19 columns per row - second row's `id` and `visitDate` start at index 20 and 23.
        assertEquals(7L, program.bound[20])
        assertEquals("fhir-b", program.bound[21])
        assertEquals("2026-02-02T00:00:00+00:00", program.bound[23])
    }

    @Test
    fun buildQuery_localAssessmentId_bindsAsLastColumn() {
        val program = RecordingProgram().also {
            queriesFor(listOf(row().copy(localAssessmentId = 55L))).single().bindTo(it)
        }
        assertEquals(55L, program.bound[19])
    }

    @Test
    fun buildQuery_latestVisit_bindsAsIntegerZeroOrOne() {
        val trueProgram = RecordingProgram().also { queriesFor(listOf(row(latestVisit = true))).single().bindTo(it) }
        assertEquals(1L, trueProgram.bound[8])

        val falseProgram = RecordingProgram().also { queriesFor(listOf(row(latestVisit = false))).single().bindTo(it) }
        assertEquals(0L, falseProgram.bound[8])
    }

    @Test
    fun buildQuery_customStatus_reusesTypeConverter_forGsonSerialization() {
        val query = queriesFor(listOf(row(customStatus = arrayListOf("HIGH_RISK_PW")))).single()
        val program = RecordingProgram().also { query.bindTo(it) }
        assertEquals(OfflineStatusTypeConverter().fromArrayList(arrayListOf("HIGH_RISK_PW")), program.bound[7])
    }

    @Test
    fun serializeJsonColumns_preservesRowOrder_forMixedNullAndNonNullCustomStatus() {
        val rows = listOf(
            row(customStatus = arrayListOf("HIGH_RISK_PW")),
            row(customStatus = null),
            row(customStatus = arrayListOf("GLASSES_SOLD")),
        )
        val serialized = MemberAssessmentHistoryBulkInsertSql.serializeJsonColumns(rows)
        assertEquals(3, serialized.size)
        assertEquals(OfflineStatusTypeConverter().fromArrayList(arrayListOf("HIGH_RISK_PW")), serialized[0].customStatusJson)
        assertNull(serialized[1].customStatusJson)
        assertEquals(OfflineStatusTypeConverter().fromArrayList(arrayListOf("GLASSES_SOLD")), serialized[2].customStatusJson)
    }
}
