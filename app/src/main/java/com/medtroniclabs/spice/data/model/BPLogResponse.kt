package com.medtroniclabs.spice.data.model

import com.medtroniclabs.spice.data.ui.BPModel

data class BPLogResponse(
    var _id: String? = null,
    var bplog_details: ArrayList<BPModel> = arrayListOf(),
    var is_regular_smoker: Boolean? = null,
    var avg_systolic: Double = 0.0,
    var avg_diastolic: Double = 0.0,
    var avg_pulse: Double = 0.0,
    var height: Int? = null,
    var weight: Int? = null,
    var bmi: Double? = null,
    var temperature: Int? = null,
    var cvd_risk_level: String? = null,
    var cvd_risk_score: Int? = null,
    var is_latest: Boolean? = null
)
