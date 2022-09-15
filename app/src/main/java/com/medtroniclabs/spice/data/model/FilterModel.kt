package com.medtroniclabs.spice.data.model

data class FilterModel(
    var medical_review_date: String? = null,
    var assessment_date: String? = null,
    var is_red_risk_patient: Boolean? = null,
    var cvd_risk_level: String? = null,
    var screening_referral: Boolean? = null,
    var patient_status: String? = null,
)