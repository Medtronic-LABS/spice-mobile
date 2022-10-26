package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

data class BloodGlucoseListResponse(
    var skip: Int,
    var limit: Int,
    var total: Int,
    var data: ArrayList<BloodGlucose>?,
    @SerializedName("latest_glucoselog")
    var latestGlucoselog: BloodGlucose?,
    @SerializedName("glucose_thresholds")
    var glucoseThresholds: List<GlucoseThreshold>? = null
) : Serializable

data class GlucoseThreshold(
    var fbs: Int,
    var rbs: Int,
    val unit: String
) : Serializable