package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class TransferCreateRequest(
    val patientTrackId: Long,
    val tenantId: Long,
    val transferTo: Long?,
    val transferSite: Long?,
    val oldSite: Long?,
    val transferReason: String? = null
)
