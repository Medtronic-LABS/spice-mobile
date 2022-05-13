package com.medtroniclabs.spice.data.model

data class LoginResponse(
    val email: String?,
    val first_name: String?,
    val username: String?,
    val last_name: String?,
    val is_active: Boolean,
    val is_blocked: Boolean,
    val token: String,
    val _id: String,
    val country_code: String?,
    val device_info_id: String,
    val country: String?,
    val timezone_offset: String? = null
)