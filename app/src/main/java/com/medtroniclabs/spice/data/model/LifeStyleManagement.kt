package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class LifeStyleManagement(
    var referredBy: Any? = null,
    var referredFor: String? = null,
    var referredByDisplay: String? = null,
    var clinicianNote: String? = null,
    @SerializedName("result_comments")
    var resultComments: String? = null,
    var lifestyleAssessment: String? = null,
    var otherNote: String? = null,
    var referredDate: String? = null,
    var assessedDate: String? = null,
    @SerializedName("id")
    val _id: String? = null,
    var assessedBy: HashMap<String, String>? = null,
    var patientVisitId: Long? = null,
    var patientTrackId: Long? = null,
    var lifestyle: List<Any>? = null,
    var isExpanded: Boolean = false,
    var message: String? = null,
    @SerializedName("nutritionist")
    var isNutritionist: Boolean = false,
    var roleName : String? = null
)