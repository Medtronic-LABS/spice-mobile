package com.medtroniclabs.spice.data.model

data class PatientMedicalReviewHistoryResponse(
    val patientMedicalReview: ArrayList<MedicalReview>,
    val patient_review_dates: ArrayList<VisitDateModel>,
    var canUpdateDate: Boolean = false
)