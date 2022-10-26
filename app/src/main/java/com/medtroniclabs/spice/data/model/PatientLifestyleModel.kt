package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class PatientLifestyleModel(
    var _id: String? = null,
    @SerializedName("tenant_id")
    var tenantId: String? = null,
    @SerializedName("patient_visit_id")
    var patientVisitId: String? = null,
    @SerializedName("patient_track_id")
    var patientTrackId: String? = null,
    @SerializedName("is_nutritionist")
    var isNutritionist: Boolean? = null,
    var lifestyle: ArrayList<Lifestyle>? = null,
    @SerializedName("is_nutrition_history_required")
    var isNutritionHistoryRequired: Boolean? = null
)

data class Lifestyle(
    var _id: String? = null,
    @SerializedName("lifestyle_assessment")
    var lifestyleAssessment: String? = null,
    @SerializedName("other_note")
    var otherNote: String? = null,
)