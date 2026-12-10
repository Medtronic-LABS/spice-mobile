package org.medtroniclabs.uhis.data.model

data class UpdatePatientCallRegister(
    val callRegisterId: Long,
    val status: String,
    val duration: Double? = null,
    val notes: String? = null,
    val callType: String? = null,
    var isWillingToVisitUHC: Boolean? = null,
    val reason: String? = null,
    val otherReason: String? = null,
    val wrongNumber: Boolean = false,
    var callDate: String? = null,
    val upazilaId: Long? = null,
    // Response only: the member's total attempts, including this call. Never sent (null).
    val attempts: Int? = null,
)
