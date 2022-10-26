package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

data class BPResponse(
    val _id: String,
    @SerializedName("avg_systolic")
    val avgSystolic: Double,
    @SerializedName("avg_diastolic")
    val avgDiastolic: Double,
    @SerializedName("avg_pulse")
    val avgPulse: Double?,
    @SerializedName("created_at")
    val createdAt: String,
    val symptoms: ArrayList<String>? = null
): Serializable