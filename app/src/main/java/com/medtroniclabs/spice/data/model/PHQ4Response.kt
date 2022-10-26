package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class PHQ4Response(
    @SerializedName("phq4_score")
    var phq4Score: Int? = null,
    @SerializedName("phq4_risk_level")
    var phq4RiskLevel: String? = null
)
