package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class VisitDateModel(
    @SerializedName("visit_date")
    val visitDate: String,
    val _id: String
    )