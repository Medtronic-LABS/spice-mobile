package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class GlucoseLogResponse(
    var _id: String? = null,
    @SerializedName("glucose_value")
    var glucoseValue: Double? = null,
    @SerializedName("glucose_type")
    var glucoseType: String? = null,
    @SerializedName("glucose_date_time")
    var glucoseDateTime: String? = null,
    @SerializedName("last_meal_time")
    var lastMealTime: String? = null,
    @SerializedName("is_latest")
    var isLatest: Boolean? = null,
    @SerializedName("glucose_unit")
    val glucoseUnit: String? = null
)
