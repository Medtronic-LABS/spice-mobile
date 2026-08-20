package org.medtroniclabs.uhis.data.offlinesync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medtroniclabs.uhis.data.offlinesync.utils.OutboundTxnIdEnsurer
import org.medtroniclabs.uhis.data.offlinesync.utils.TxnIds

class OutboundTxnIdEnsurerTest {
    @Test
    fun resolve_keepsExistingTxnId() {
        val existing = "already-set-txn"
        val result = OutboundTxnIdEnsurer.resolve(existing) { "should-not-be-used" }

        assertEquals(existing, result.txnId)
        assertFalse(result.wasGenerated)
    }

    @Test
    fun resolve_generatesWhenNullOrBlank() {
        val generated = "generated-txn"
        listOf(null, "", "   ").forEach { blank ->
            val result = OutboundTxnIdEnsurer.resolve(blank) { generated }
            assertEquals(generated, result.txnId)
            assertTrue(result.wasGenerated)
        }
    }

    @Test
    fun txnIds_new_isNonBlankUuidLike() {
        val id = TxnIds.new()
        assertTrue(TxnIds.isPresent(id))
        assertEquals(4, id.count { it == '-' })
    }
}
