package org.medtroniclabs.uhis.data.offlinesync.utils

/**
 * Resolves a txnId for an outbound sync item.
 * Returns the existing id when present; otherwise a newly generated one and [wasGenerated]=true
 * so callers can persist it before the HTTP call.
 */
object OutboundTxnIdEnsurer {
    data class Result(
        val txnId: String,
        val wasGenerated: Boolean,
    )

    fun resolve(
        current: String?,
        newId: () -> String = TxnIds::new,
    ): Result {
        val existing = current?.takeIf { TxnIds.isPresent(it) }
        return if (existing != null) {
            Result(txnId = existing, wasGenerated = false)
        } else {
            Result(txnId = newId(), wasGenerated = true)
        }
    }
}
