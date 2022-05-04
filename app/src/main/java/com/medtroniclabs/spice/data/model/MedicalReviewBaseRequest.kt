package com.medtroniclabs.spice.data.model

data class MedicalReviewBaseRequest(
    val patient_track_id: String,
    val tenant_id: String,
    val patient_visit_id: String? = null,
    var medical_review_id: String? = null,
    var is_detailed_summary_required: Boolean? = null,
    val is_latest_required: Boolean? = null,
    val is_medical_review_summary: Boolean? = null
)

class PatientDetails(val visitID: String, val isInitialReview: Boolean, val patientID: String)