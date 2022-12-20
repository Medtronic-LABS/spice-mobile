package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class DeviceInfo(
    val deviceId: String,
    val name: String,
    val model: String,
    val type: String,
    val version: String,
    @SerializedName("id")
    val deviceInfoId: Long? = null,
    var tenantId: Long? = null,
)