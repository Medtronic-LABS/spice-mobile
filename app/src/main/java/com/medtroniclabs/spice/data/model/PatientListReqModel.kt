package com.medtroniclabs.spice.data.model

data class PatientListReqModel(
    var skip: Int,
    var limit: Int,
    var tenant_id: String? = null,
    var first_name: String? = null,
    var last_name: String? = null,
    var phone_number: String? = null,
    var sort: LinkedHashMap<String, Any>? = null,
    var operating_unit: String? = null,
    var filter: FilterModel? = null,
)