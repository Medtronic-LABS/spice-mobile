package com.mdtlabs.ncd.data.model

data class AssessmentListRequest(
    val patient_track_id: String,
    val tenant_id: String? = null,
    val is_latest_required: Boolean,
    var limit: String? = null
)
