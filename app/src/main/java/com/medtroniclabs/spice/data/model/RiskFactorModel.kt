package com.medtroniclabs.spice.data.model

data class RiskFactorModel(
    var bmi: String,
    var color: String? = null,
    var sbp: String,
    var risk_level: String,
    var risk_score: Int
)
