package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class MedicalReviewBaseRequest(
    val patientTrackId: Long,
    val tenantId: Long,
    @SerializedName("patient_visit_id")
    val patientVisitId: Long? = null,
    @SerializedName("medical_review_id")
    var medicalReviewId: String? = null,
    @SerializedName("is_detailed_summary_required")
    var isDetailedSummaryRequired: Boolean? = null,
    @SerializedName("is_latest_required")
    val isLatestRequired: Boolean? = null,
    @SerializedName("is_medical_review_summary")
    val isMedicalReviewSummary: Boolean? = null
)

class PatientDetails(val visitID: Long, @SerializedName("initialReview") val isInitialReview: Boolean, val patientID: Long)