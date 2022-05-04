package com.medtroniclabs.spice.data.model

data class EnrollmentResponse(
    var _id: String? = null,
    var first_name: String? = null,
    var middle_name: String? = null,
    var last_name: String? = null,
    var enrollment_date: String? = null,
    var age: Int? = null,
    var gender: String? = null,
    var program_id: Int? = null,
    var national_id: String? = null,
    var phone_number: String? = null,
    var site_name: String? = null
)
