package com.medtroniclabs.spice.data.account.workflow

import com.google.gson.annotations.SerializedName

data class AccountWorkflow(
    @SerializedName("view_screens")
    val viewScreens: ArrayList<String>,
    @SerializedName("form_input")
    val formInput: String,
    val _id: String
)