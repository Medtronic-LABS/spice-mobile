package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class ActivityObject(
    @SerializedName("role_name")
    val roleName: String,
    val menus: Map<String, String>
)