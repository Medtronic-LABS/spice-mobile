package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class MedicalReviewBaseRequest(
    @SerializedName("patient_track_id")
    val patientTrackId: String,
    @SerializedName("tenant_id")
    val tenantId: String,
    @SerializedName("patient_visit_id")
    val patientVisitId: String? = null,
    @SerializedName("medical_review_id")
    var medicalReviewId: String? = null,
    @SerializedName("is_detailed_summary_required")
    var isDetailedSummaryRequired: Boolean? = null,
    @SerializedName("is_latest_required")
    val isLatestRequired: Boolean? = null,
    @SerializedName("is_medical_review_summary")
    val isMedicalReviewSummary: Boolean? = null
)

class PatientDetails(val visitID: String, val isInitialReview: Boolean, val patientID: String)