package com.medtroniclabs.spice.network.resource

data class APIResponse<out T> constructor(
    val status: Boolean,
    val entity: T? = null,
    val entityList: ArrayList<out T>? = null,
    val message: String? = null,
    val responseCode: Int,
    val totalCount: Int? = null
)