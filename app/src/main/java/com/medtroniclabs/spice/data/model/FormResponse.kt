package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class FormResponse (
    @SerializedName("input_form")
    val inputForm: String,
    @SerializedName("consent_form")
    val consentForm: String )
