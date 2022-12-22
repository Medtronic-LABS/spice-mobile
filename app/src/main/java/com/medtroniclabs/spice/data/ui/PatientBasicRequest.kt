package com.medtroniclabs.spice.data.ui

import com.google.gson.annotations.SerializedName

data class PatientBasicRequest(
    @SerializedName("id")
    var _id: Long
)