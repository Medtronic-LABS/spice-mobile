package com.medtroniclabs.spice.data.model

data class GlucoseLogResponse(
    var _id: String? = null,
    var glucose_value: Double? = null,
    var glucose_type: String? = null,
    var glucose_date_time: String? = null,
    var last_meal_time: String? = null,
    var is_latest: Boolean? = null,
    val glucose_unit: String? = null
)
