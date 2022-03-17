package com.mdtlabs.ncd.data.model

data class BPLogListRequest(
    val patient_track_id: String,
    val tenant_id: String,
    val Is_latest_required: Boolean
)
