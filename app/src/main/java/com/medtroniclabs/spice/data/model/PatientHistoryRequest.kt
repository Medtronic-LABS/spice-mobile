package com.medtroniclabs.spice.data.model

data class PatientHistoryRequest(
    val is_latest_required: Boolean,
    val patient_track_id: String,
    val tenant_id: String,
    val limit: Int? = null,
    val skip: Int? = null,
    var patient_visit_id: String? = null,
    var prescription_id: String? = null
)