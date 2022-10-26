package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class DeviceInfo(
    @SerializedName("device_id")
    val deviceId: String,
    val name: String,
    val model: String,
    val type: String,
    val version: String
)