package com.medtroniclabs.spice.data.model

data class PatientHistoryRequest(
    val isLatestRequired: Boolean,
    val patientTrackId: Long,
    val tenantId: Long,
    val limit: Int? = null,
    val skip: Int? = null,
    var patientVisitId: Long? = null,
    var prescriptionId: Long? = null
)