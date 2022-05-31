package com.medtroniclabs.spice.data.model

data class AssessmentListRequest(
    val patient_track_id: String,
    val tenant_id: String? = null,
    val is_latest_required: Boolean,
    var limit: Int? = null,
    var sort: SortRequestObject? = null,
    var skip: Int = 0
)
