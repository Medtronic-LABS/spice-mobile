package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class PatientLifeStyleRequest(
    @SerializedName("patient_track_id")
    var patientTrackId: String?,
    @SerializedName("tenant_id")
    var tenantId: String?
)