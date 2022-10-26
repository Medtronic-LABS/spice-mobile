package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class PatientMedicalReviewHistoryResponse(
    val patientMedicalReview: ArrayList<MedicalReview>,
    @SerializedName("patient_review_dates")
    var patientReviewDates: ArrayList<VisitDateModel>,
    var canUpdateDate: Boolean = false
)