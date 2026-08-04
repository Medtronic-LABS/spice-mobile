package org.medtroniclabs.uhis.ncd.data

import org.medtroniclabs.uhis.data.offlinesync.model.ProvenanceDto

data class NCDPatientRemoveRequest(
    val patientId: String? = null,
    val reason: String? = null,
    val provenance: ProvenanceDto = ProvenanceDto(),
    val otherReason: String? = null,
    val memberId: String? = null,
)
