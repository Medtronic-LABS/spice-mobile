package com.medtroniclabs.spice.data.model

data class FillPrescriptionRequest(
    val patientTrackId: Long,
    val tenantId: Long
)