package com.medtroniclabs.spice.data.model

data class AssessmentListRequest(
    val patientTrackId: Long,
    val latestRequired: Boolean,
    var limit: Int? = null,
    var sort: SortRequestObject? = null,
    var skip: Int = 0,
    val tenantId: Long? = null
)
