package org.medtroniclabs.uhis.data.registration

data class UpdatePrescribedFacilityRequest(
    val memberId: String,
    val healthFacilityId: Long,
)
