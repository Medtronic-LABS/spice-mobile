package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class ScreeningRequestModel(
    @SerializedName("national_id")
    val nationalId: String?
    )
