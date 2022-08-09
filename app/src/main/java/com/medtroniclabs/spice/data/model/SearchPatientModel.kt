package com.medtroniclabs.spice.data.model

data class SearchPatientModel(
    var skip: Int,
    var limit: Int, val search_id: String, val is_search_user_org_patient: Boolean = false,
    val is_from_enrollment: Boolean = false,
    val is_mypatients: Boolean = false,
    val operating_unit: String?
)