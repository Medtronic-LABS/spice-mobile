package com.medtroniclabs.spice.data.model

import java.io.Serializable

data class BloodGlucoseListResponse(
    var skip: Int,
    var limit: Int,
    var total: Int,
    var data: ArrayList<BloodGlucose>?,
    var latest_glucoselog: BloodGlucose?,
    var glucose_thresholds: List<GlucoseThreshold>? = null
) : Serializable

data class GlucoseThreshold(
    var fbs: Int,
    var rbs: Int,
    val unit: String
) : Serializable