package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class LifeStyleManagement(
    @SerializedName("referred_by")
    var referredBy: Any? = null,
    @SerializedName("referred_for")
    var referredFor: String? = null,
    @SerializedName("referred_by_display")
    var referredByDisplay: String? = null,
    @SerializedName("clinician_note")
    var clinicianNote: String? = null,
    @SerializedName("result_comments")
    var resultComments: String? = null,
    @SerializedName("lifestyle_assessment")
    var lifestyleAssessment: String? = null,
    @SerializedName("other_note")
    var otherNote: String? = null,
    @SerializedName("referred_date")
    var referredDate: String? = null,
    @SerializedName("assessed_date")
    var assessedDate: String? = null,
    val _id: String? = null,
    @SerializedName("assessed_by")
    var assessedBy: HashMap<String, String>? = null,
    @SerializedName("patient_visit_id")
    var patientVisitId: String? = null,
    @SerializedName("patient_track_id")
    var patientTrackId: String? = null,
    var lifestyle: List<Any>? = null,
    @SerializedName("is_expanded")
    var isExpanded: Boolean = false,
    var message: String? = null,
    @SerializedName("is_nutritionist")
    var isNutritionist: Boolean = false,
    @SerializedName("role_name")
    var roleName : String? = null
)