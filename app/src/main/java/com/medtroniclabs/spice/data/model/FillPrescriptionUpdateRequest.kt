package com.medtroniclabs.spice.data.model

data class FillPrescriptionUpdateRequest(
    val patient_track_id: String,
    val tenant_id: String,
    val patient_visit_id: String,
    val fillprescriptions: ArrayList<FillPrescription>
)

data class FillPrescription(
    val _id: String,
    val prescription: String,
    var prescription_filled_days: Int = 0,
    var reason: String? = null,
    var other_reason_detail: String? = null,
    var instruction_note: String = "",
    var instruction_updated: Boolean = false
)