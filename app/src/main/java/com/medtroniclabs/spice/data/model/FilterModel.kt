package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class FilterModel(
    @SerializedName("medical_review_date")
    var medicalReviewDate: String? = null,
    @SerializedName("assessment_date")
    var assessmentDate: String? = null,
    @SerializedName("is_red_risk_patient")
    var isRedRiskPatient: Boolean? = null,
    @SerializedName("cvd_risk_level")
    var cvdRiskLevel: String? = null,
    @SerializedName("screening_referral")
    var screeningReferral: Boolean? = null,
    @SerializedName("patient_status")
    var patientStatus: String? = null,
)