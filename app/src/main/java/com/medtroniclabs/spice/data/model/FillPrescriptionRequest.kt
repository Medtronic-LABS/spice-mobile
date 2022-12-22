package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class FillPrescriptionRequest(
    @SerializedName("patient_track_id")
    val patientTrackId: Long,
    @SerializedName("tenant_id")
    val tenantId: Long
    )