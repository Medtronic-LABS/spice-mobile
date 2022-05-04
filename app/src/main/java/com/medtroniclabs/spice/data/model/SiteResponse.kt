package com.medtroniclabs.spice.data.model

data class SiteResponse(
    val name: String?,
    val _id: String,
    val role_name: String,
    val role_display_name: String,
    val tenant_id: String
)
