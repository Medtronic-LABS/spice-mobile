package com.medtroniclabs.spice.data.model

data class AdvancedSearchModel(
    var tenant_id: String,
    var first_name: String,
    var last_name: String,
    var phone_number: String,
    var sort: LinkedHashMap<String, Any>? = null
)