package org.medtroniclabs.uhis.db.local

import androidx.sqlite.db.SupportSQLiteProgram
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medtroniclabs.uhis.data.offlinesync.model.FollowUpCallStatus
import org.medtroniclabs.uhis.db.entity.FollowUpCall

class FollowUpCallBulkInsertSqlTest {
    /**
     * Records every bind call by 1-based column index, the way SQLite itself would apply them.
     */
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

    private fun call(
        id: Long = 0,
        isWillingToVisitUHC: Boolean? = true,
    ) = FollowUpCall(
        id = id,
        followUpId = 7840,
        callDate = "2026-12-18T18:44:39+00:00",
        duration = 0.75,
        attempts = 2,
        status = FollowUpCallStatus.SUCCESSFUL,
        callType = "SCREENED",
        isWillingToVisitUHC = isWillingToVisitUHC,
        reason = null,
        otherReason = null,
        isSynced = true,
        calledByUserId = "605",
        calledByUserFullName = "Phulbari Nurse",
        calledByUserRole = "NURSE",
    )

    private fun bind(query: androidx.sqlite.db.SupportSQLiteQuery): Map<Int, Any?> = RecordingProgram().also { query.bindTo(it) }.bound

    @Test
    fun calls_areSplitIntoChunksUnderTheBindLimit() {
        val rows = List(FollowUpCallBulkInsertSql.CHUNK_SIZE + 1) { call(id = 100L + it) }

        val queries = FollowUpCallBulkInsertSql.buildChunkedQueries(rows)

        assertEquals(2, queries.size)
        assertEquals(FollowUpCallBulkInsertSql.CHUNK_SIZE * 17, queries[0].argCount)
        assertTrue(queries.all { it.argCount < 999 })
    }

    @Test
    fun call_bindsColumnsAsRoomStoresThem() {
        val bound = bind(FollowUpCallBulkInsertSql.buildChunkedQueries(listOf(call(id = 133))).single())

        assertEquals(133L, bound[1])
        assertEquals(7840L, bound[2])
        assertEquals("SUCCESSFUL", bound[6])
        assertEquals(1L, bound[8])
        assertEquals(1L, bound[12])
        assertEquals("NURSE", bound[17])
    }

    @Test
    fun call_newRowBindsNullId_andMissingAnswerBindsNull() {
        val bound = bind(FollowUpCallBulkInsertSql.buildChunkedQueries(listOf(call(id = 0, isWillingToVisitUHC = null))).single())

        assertTrue(bound.containsKey(1))
        assertNull(bound[1])
        assertTrue(bound.containsKey(8))
        assertNull(bound[8])
    }
}
