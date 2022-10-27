package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class EnrollmentResponse(
    var _id: String? = null,
    @SerializedName("first_name")
    var firstName: String? = null,
    @SerializedName("middle_name")
    var middleName: String? = null,
    @SerializedName("last_name")
    var lastName: String? = null,
    @SerializedName("enrollment_date")
    var enrollmentDate: String? = null,
    var age: Int? = null,
    var gender: String? = null,
    @SerializedName("program_id")
    var programId: Int? = null,
    @SerializedName("national_id")
    var nationalId: String? = null,
    @SerializedName("phone_number")
    var phoneNumber: String? = null,
    @SerializedName("site_name")
    var siteName: String? = null
)
