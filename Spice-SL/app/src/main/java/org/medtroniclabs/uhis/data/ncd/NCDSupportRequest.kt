package org.medtroniclabs.uhis.data.ncd

data class NCDSupportRequest(
    val userId: String,
    val summary: String,
    val healthFacilityId: Long,
)
