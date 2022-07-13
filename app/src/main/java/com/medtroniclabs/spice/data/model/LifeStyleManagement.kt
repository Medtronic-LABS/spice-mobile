package com.medtroniclabs.spice.data.model

data class LifeStyleManagement(
    var referred_by: Any? = null,
    var referred_by_display: String? = null,
    var clinician_note: String? = null,
    var result_comments: String? = null,
    var referred_date: String? = null,
    var assessed_date: String? = null,
    val _id: String? = null,
    var assessed_by: HashMap<String, String>? = null,
    var patient_visit_id: String? = null,
    var patient_track_id: String? = null,
    var lifestyle: List<String>? = null
)
