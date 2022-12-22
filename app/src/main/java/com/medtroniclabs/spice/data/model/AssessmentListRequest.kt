package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class AssessmentListRequest(
    @SerializedName("patient_track_id")
    val patientTrackId: Long,
    @SerializedName("tenant_id")
    val tenantId: Long? = null,
    @SerializedName("is_latest_required")
    val isLatestRequired: Boolean,
    var limit: Int? = null,
    var sort: SortRequestObject? = null,
    var skip: Int = 0
)
