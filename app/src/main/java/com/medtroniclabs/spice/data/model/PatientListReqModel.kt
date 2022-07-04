package com.medtroniclabs.spice.data.model

data class PatientListReqModel(
    var skip: Int,
    var limit: Int,
    var is_from_enrollment: Boolean = false,
    var is_mypatients: Boolean = false,
    var tenant_id: String? = null,
    var first_name: String? = null,
    var last_name: String? = null,
    var phone_number: String? = null,
    var sort: Sort? = null,
) {
    data class Sort(
        var cvd_risk_score: Int,
        var last_review_date: String?,
        var is_red_risk_patient: Int? = null
    )
}