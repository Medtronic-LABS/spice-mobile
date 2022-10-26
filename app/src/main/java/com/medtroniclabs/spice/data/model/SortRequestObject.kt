package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class SortRequestObject(
    @SerializedName("created_at")
    val createdAt: Int
    )
