package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class TreatmentPlanResponse(
    @SerializedName("label_name")
    var labelName: String? = null,
    var value: String? = null
)