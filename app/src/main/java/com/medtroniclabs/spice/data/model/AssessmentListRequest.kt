package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class AssessmentListRequest(
    val patientTrackId: Long,
    @SerializedName("is_latest_required")
    val isLatestRequired: Boolean,
    var limit: Int? = null,
    var sort: SortRequestObject? = null,
    var skip: Int = 0
)
