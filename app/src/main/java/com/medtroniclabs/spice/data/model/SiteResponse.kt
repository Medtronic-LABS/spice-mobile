package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class SiteResponse(
    val name: String?,
    @SerializedName("id")
    val _id: Long,
    val roleName: List<String>,
    @SerializedName("displayName")
    val roleDisplayName: List<String>?=null,
    val tenantId: Long
)
