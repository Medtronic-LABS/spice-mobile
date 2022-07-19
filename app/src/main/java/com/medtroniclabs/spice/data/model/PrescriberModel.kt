package com.medtroniclabs.spice.data.model

data class PrescriberModel(
    var _id: String?,
    var first_name: String?,
    var last_name: String?,
    var phone_number: String?,
    var country_code: String?,
    var created_at: String?,
    var updated_at: String?,
    var last_refil_date: String?,
    var last_refill_visit_id: String?
)