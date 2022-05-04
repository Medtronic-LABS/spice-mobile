package com.medtroniclabs.spice.data.model

data class DeviceInfo(
    val device_id: String,
    val name: String,
    val model: String,
    val type: String,
    val version: String
)