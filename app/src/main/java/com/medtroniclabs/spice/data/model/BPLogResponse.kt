package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName
import com.medtroniclabs.spice.data.ui.BPModel

data class BPLogResponse(
    var _id: String? = null,
    @SerializedName("bplog_details")
    var bplogDetails: ArrayList<BPModel> = arrayListOf(),
    @SerializedName("is_regular_smoker")
    var isRegularSmoker: Boolean? = null,
    @SerializedName("avg_systolic")
    var avgSystolic: Double = 0.0,
    @SerializedName("avg_diastolic")
    var avgDiastolic: Double = 0.0,
    @SerializedName("avg_pulse")
    var avgPulse: Double = 0.0,
    var height: Int? = null,
    var weight: Int? = null,
    var bmi: Double? = null,
    var temperature: Int? = null,
    @SerializedName("cvd_risk_level")
    var cvdRiskLevel: String? = null,
    @SerializedName("cvd_risk_score")
    var cvdRiskScore: Int? = null,
    @SerializedName("is_latest")
    var isLatest: Boolean? = null
)
