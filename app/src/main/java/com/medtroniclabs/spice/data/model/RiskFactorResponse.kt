package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class RiskFactorResponse(
    @SerializedName("non_lab")
    var non_lab: ArrayList<RiskClassificationModel>?
)