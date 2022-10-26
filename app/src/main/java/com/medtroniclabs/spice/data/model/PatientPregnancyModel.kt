package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class PatientPregnancyModel(
    @SerializedName("patient_track_id")
    var patientTrackId: String?,
    @SerializedName("tenant_id")
    var tenantId: String?,
    @SerializedName("patient_pregnancy_id")
    var patientPregnancyId: String? = null
)