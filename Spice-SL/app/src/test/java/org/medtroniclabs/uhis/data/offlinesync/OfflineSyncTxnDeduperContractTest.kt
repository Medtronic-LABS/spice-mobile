package org.medtroniclabs.uhis.data.offlinesync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Contract tests for server-side offline-sync create dedupe (requestId + txnId).
 *
 * These mirror the backend acceptance criteria so mobile and service stay aligned:
 * - resend same requestId → zero new rows
 * - resend same txnId under a different requestId → that item skipped, siblings still insert
 * - payload with no txnId (old app) → unaffected
 * - same referenceId but different txnId (real edit) → both processed
 */
class OfflineSyncTxnDeduperContractTest {
    private lateinit var store: InMemoryOfflineSyncStore

    @Before
    fun setUp() {
        store = InMemoryOfflineSyncStore()
    }

    @Test
    fun resendSameRequestId_insertsZeroNewRows() {
        val payload =
            listOf(
                SyncItem(referenceId = "hh-1", txnId = "txn-a"),
                SyncItem(referenceId = "hh-2", txnId = "txn-b"),
            )

        val first = store.process(requestId = "req-1", items = payload)
        val second = store.process(requestId = "req-1", items = payload)

        assertEquals(listOf("hh-1", "hh-2"), first.insertedReferenceIds)
        assertEquals(emptyList<String>(), second.insertedReferenceIds)
        assertEquals(2, store.rowCount())
        assertEquals(1, store.fhirBundleCallCount)
    }

    @Test
    fun sameTxnIdUnderDifferentRequestId_skipsThatItem_siblingsStillInsert() {
        store.process(
            requestId = "req-1",
            items = listOf(SyncItem(referenceId = "hh-1", txnId = "txn-shared")),
        )

        val result =
            store.process(
                requestId = "req-2",
                items =
                    listOf(
                        SyncItem(referenceId = "hh-1-retry", txnId = "txn-shared"),
                        SyncItem(referenceId = "hh-2", txnId = "txn-new"),
                    ),
            )

        assertEquals(listOf("hh-2"), result.insertedReferenceIds)
        assertEquals(listOf("hh-1-retry"), result.skippedDuplicateTxnIds.map { it.referenceId })
        assertEquals(2, store.rowCount())
        assertEquals(2, store.fhirBundleCallCount)
    }

    @Test
    fun payloadWithoutTxnId_legacyApp_isUnaffected() {
        val first =
            store.process(
                requestId = "req-1",
                items = listOf(SyncItem(referenceId = "hh-legacy-1", txnId = null)),
            )
        val second =
            store.process(
                requestId = "req-2",
                items = listOf(SyncItem(referenceId = "hh-legacy-2", txnId = null)),
            )

        assertEquals(listOf("hh-legacy-1"), first.insertedReferenceIds)
        assertEquals(listOf("hh-legacy-2"), second.insertedReferenceIds)
        assertEquals(2, store.rowCount())
    }

    @Test
    fun sameReferenceIdDifferentTxnId_realEdit_bothProcessed() {
        val first =
            store.process(
                requestId = "req-1",
                items = listOf(SyncItem(referenceId = "hh-1", txnId = "txn-create")),
            )
        val second =
            store.process(
                requestId = "req-2",
                items = listOf(SyncItem(referenceId = "hh-1", txnId = "txn-edit")),
            )

        assertEquals(listOf("hh-1"), first.insertedReferenceIds)
        assertEquals(listOf("hh-1"), second.insertedReferenceIds)
        assertEquals(2, store.rowCount())
        assertTrue(store.seenTxnIds().containsAll(listOf("txn-create", "txn-edit")))
    }

    @Test
    fun identicalTxnIdAndRequestId_isNoOp_noSecondFhirBundleCall() {
        val payload =
            listOf(
                SyncItem(referenceId = "hh-1", txnId = "txn-1"),
                SyncItem(referenceId = "mem-1", txnId = "txn-2"),
            )

        store.process(requestId = "req-1", items = payload)
        store.process(requestId = "req-1", items = payload)

        assertEquals(1, store.fhirBundleCallCount)
        assertEquals(2, store.rowCount())
    }

    @Test
    fun sameFieldValuesFreshRequestIdAndTxnIds_stillCreatesDuplicate_contentDedupOutOfScope() {
        store.process(
            requestId = "req-1",
            items = listOf(SyncItem(referenceId = "hh-1", txnId = "txn-1", name = "Same Name")),
        )
        store.process(
            requestId = "req-2",
            items = listOf(SyncItem(referenceId = "hh-1", txnId = "txn-2", name = "Same Name")),
        )

        // Boundary of this fix: content-identical payloads with new ids are still inserted.
        assertEquals(2, store.rowCount())
        assertEquals(2, store.fhirBundleCallCount)
    }
}

data class SyncItem(
    val referenceId: String,
    val txnId: String?,
    val name: String = referenceId,
)

data class ProcessResult(
    val insertedReferenceIds: List<String>,
    val skippedDuplicateTxnIds: List<SyncItem>,
)

/**
 * Minimal stand-in for offline-sync/create dedupe used by [OfflineSyncTxnDeduperContractTest].
 * Not production code — documents the server contract for mobile QA alignment.
 */
class InMemoryOfflineSyncStore {
    private val processedRequestIds = mutableSetOf<String>()
    private val processedTxnIds = mutableSetOf<String>()
    private val rows = mutableListOf<SyncItem>()
    var fhirBundleCallCount: Int = 0
        private set

    fun process(
        requestId: String,
        items: List<SyncItem>,
    ): ProcessResult {
        if (requestId in processedRequestIds) {
            return ProcessResult(insertedReferenceIds = emptyList(), skippedDuplicateTxnIds = emptyList())
        }

        val inserted = mutableListOf<String>()
        val skipped = mutableListOf<SyncItem>()
        val accepted = mutableListOf<SyncItem>()

        items.forEach { item ->
            val txnId = item.txnId
            if (!txnId.isNullOrBlank() && txnId in processedTxnIds) {
                skipped += item
            } else {
                accepted += item
                inserted += item.referenceId
                if (!txnId.isNullOrBlank()) {
                    processedTxnIds += txnId
                }
            }
        }

        if (accepted.isNotEmpty()) {
            rows += accepted
            fhirBundleCallCount += 1
        }

        processedRequestIds += requestId
        return ProcessResult(insertedReferenceIds = inserted, skippedDuplicateTxnIds = skipped)
    }

    fun rowCount(): Int = rows.size

    fun seenTxnIds(): Set<String> = processedTxnIds.toSet()
}
