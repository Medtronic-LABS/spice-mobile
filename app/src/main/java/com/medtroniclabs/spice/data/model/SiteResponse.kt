package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class SiteResponse(
    val name: String?,
    val _id: String,
    @SerializedName("role_name")
    val roleName: String,
    @SerializedName("role_display_name")
    val roleDisplayName: String,
    @SerializedName("tenant_id")
    val tenantId: String
)
