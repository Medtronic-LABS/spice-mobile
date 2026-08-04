package org.medtroniclabs.uhis.data

import org.medtroniclabs.uhis.data.offlinesync.model.ProvenanceDto

data class EncounterDetails(
    val id: String? = null,
    val patientReference: String? = null,
    val patientId: String? = null,
    val memberId: String? = null,
    val provenance: ProvenanceDto,
    val patientVisitId: String? = null,
    val visitId: String? = null,
)
