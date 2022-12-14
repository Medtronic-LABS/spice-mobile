package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class ActivityObject(
    val roleName: String,
    val menus: Map<String, String>
)