package org.medtroniclabs.uhis.data.offlinesync.utils

import java.util.UUID

/**
 * Stable create/edit identifiers for offline-sync dedupe.
 * Generate a new id whenever a row is (re)queued for sync; never rotate on InProgress/Success.
 */
object TxnIds {
    fun new(): String = UUID.randomUUID().toString()

    fun isPresent(txnId: String?): Boolean = !txnId.isNullOrBlank()
}
