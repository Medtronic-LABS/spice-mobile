package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class SiteRoleModel(
    val limit: Int? = null,
    val skip: Int? = null,
    val roleName: String? = null,
    val tenantId: Long? = null,
    val searchTerm: String? = null
)
