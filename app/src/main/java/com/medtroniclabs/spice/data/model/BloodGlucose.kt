package com.medtroniclabs.spice.data.model

import java.io.Serializable

data class BloodGlucose(
    val _id: String? = null,
    val glucose_value: String? = null,
    val glucose_type: String? = null,
    val glucose_date_time: String? = null,
    val created_at: String? = null,
    val hba1c: String? = null,
    val symptoms: ArrayList<String>? = null
): Serializable