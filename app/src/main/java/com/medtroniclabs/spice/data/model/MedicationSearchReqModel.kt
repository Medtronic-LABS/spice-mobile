package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class MedicationSearchReqModel(
    @SerializedName("medication_name")
    val medicationName: String
)