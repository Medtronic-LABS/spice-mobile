package com.medtroniclabs.spice.data.model

import java.io.Serializable

data class BPResponse(
    val _id: String,
    val avg_systolic: Double,
    val avg_diastolic: Double,
    val avg_pulse: Double?,
    val created_at: String,
    val symptoms: ArrayList<String>? = null
): Serializable