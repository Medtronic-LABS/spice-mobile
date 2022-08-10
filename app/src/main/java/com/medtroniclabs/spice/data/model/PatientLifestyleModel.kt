package com.medtroniclabs.spice.data.model

data class PatientLifestyleModel(
    var _id: String? = null,
    var tenant_id: String? = null,
    var patient_visit_id: String? = null,
    var patient_track_id: String? = null,
    var is_nutritionist: Boolean? = null,
    var lifestyle: ArrayList<Lifestyle>? = null,
    var is_nutrition_history_required: Boolean? = null
)

data class Lifestyle(
    var _id: String? = null,
    var lifestyle_assessment: String? = null,
    var other_note: String? = null,
)