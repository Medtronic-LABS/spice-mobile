package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class SearchModel(
    val searchValue: String? = null,
    val country: String? = null,
    @SerializedName("is_active")
    val isActive: Boolean? = null
)