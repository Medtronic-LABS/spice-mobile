package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class SortRequestObject(
    @SerializedName("bp_taken_on")
    val bpTakenOn: Int? = null,
    val bgTakenOn: Int? = null,
)
