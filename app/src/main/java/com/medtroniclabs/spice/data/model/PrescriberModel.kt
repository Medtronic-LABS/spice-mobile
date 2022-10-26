package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class PrescriberModel(
    var _id: String?,
    @SerializedName("first_name")
    var firstName: String?,
    @SerializedName("last_name")
    var lastName: String?,
    @SerializedName("phone_number")
    var phoneNumber: String?,
    @SerializedName("country_code")
    var countryCode: String?,
    @SerializedName("created_at")
    var createdAt: String?,
    @SerializedName("updated_at")
    var updatedAt: String?,
    @SerializedName("last_refil_date")
    var lastRefilDate: String?,
    @SerializedName("last_refill_visit_id")
    var lastRefillVisitId: String?
)