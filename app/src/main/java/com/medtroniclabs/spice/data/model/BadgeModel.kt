package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class BadgeModel(
    @SerializedName("patient_track_id")
    var patientTrackId: Long?,
    @SerializedName("tenant_id")
    var tenantId: Long?
)