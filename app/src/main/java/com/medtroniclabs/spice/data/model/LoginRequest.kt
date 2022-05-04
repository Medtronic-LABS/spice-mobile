package com.medtroniclabs.spice.data.model

data class LoginRequest(
    var username: String,
    var password: String,
    var options: OptionsModel,
    var device_info: DeviceInfo
)

