package com.medtroniclabs.spice.data.model

data class PatientMedicalReviewHistoryResponse(
    val patientMedicalReview: ArrayList<MedicalReview>,
    var patient_review_dates: ArrayList<VisitDateModel>,
    var canUpdateDate: Boolean = false
)