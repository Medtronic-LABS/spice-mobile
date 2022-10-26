package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class PatientLifeStyle(
    var comments: String?,
    @SerializedName("lifestyle_answer")
    var lifestyleAnswer: String?,
    var lifestyle: String?,
    @SerializedName("lifestyle_type")
    var lifestyleType: String?
)