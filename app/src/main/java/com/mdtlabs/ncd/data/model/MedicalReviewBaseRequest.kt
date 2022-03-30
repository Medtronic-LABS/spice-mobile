package com.mdtlabs.ncd.data.model

data class MedicalReviewBaseRequest(
    val patient_track_id: String,
    val tenant_id: String,
    val patient_visit_id: String? = null,
    var medical_review_id: String? = null
)

class PatientDetails(val visitID: String, val isInitialReview: Boolean, val patientID: String)