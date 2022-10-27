package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class PatientHistoryRequest(
    @SerializedName("is_latest_required")
    val isLatestRequired: Boolean,
    @SerializedName("patient_track_id")
    val patientTrackId: String,
    @SerializedName("tenant_id")
    val tenantId: String,
    val limit: Int? = null,
    val skip: Int? = null,
    @SerializedName("patient_visit_id")
    var patientVisitId: String? = null,
    @SerializedName("prescription_id")
    var prescriptionId: String? = null
)