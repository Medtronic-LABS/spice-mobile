package com.mdtlabs.ncd.data.model

data class MedicalReviewBaseRequest(
    val patient_track_id: String,
    val tenant_id: String
)

class PatientDetails(val visitID: String, val isInitialReview: Boolean, val patientID: String)