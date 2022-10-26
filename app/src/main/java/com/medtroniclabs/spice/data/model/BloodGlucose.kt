package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

data class BloodGlucose(
    val _id: String? = null,
    @SerializedName("glucose_value")
    val glucoseValue: String? = null,
    @SerializedName("glucose_type")
    val glucoseType: String? = null,
    @SerializedName("glucose_date_time")
    val glucoseDateTime: String? = null,
    @SerializedName("created_at")
    val createdAt: String? = null,
    val hba1c: String? = null,
    @SerializedName("hba1c_unit")
    val hba1cUnit:String? = null,
    val symptoms: ArrayList<String>? = null,
    @SerializedName("glucose_unit")
    val glucoseUnit:String ?= null
): Serializable