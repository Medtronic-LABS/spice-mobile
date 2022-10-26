package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class LoginResponse(
    val email: String?,
    @SerializedName("first_name")
    val firstName: String?,
    val username: String?,
    @SerializedName("last_name")
    val lastName: String?,
    @SerializedName("is_active")
    val isActive: Boolean,
    @SerializedName("is_blocked")
    val isBlocked: Boolean,
    val token: String,
    val _id: String,
    @SerializedName("country_code")
    val countryCode: String?,
    @SerializedName("device_info_id")
    val deviceInfoId: String,
    val country: String?,
    var timezone: TimeZoneModel? = null
)

data class TimeZoneModel(val _id: String, val offset: String? = null, val zone: String? = null)