package org.medtroniclabs.uhis.data.registration

import org.medtroniclabs.uhis.data.offlinesync.model.ProvenanceDto

data class UpdatePrescribedFacilityRequest(
    val memberId: String,
    val healthFacilityId: Long,
    var provenance: ProvenanceDto? = null,
)
