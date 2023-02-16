package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class SiteRoleResponse(
    val id: Long?,
    val tenantId: Long?,
    val createdAt: String?,
    val updatedAt: String?,
    val firstName: String?,
    val email: String?,
    val username: String?,
    val lastName: String?
)