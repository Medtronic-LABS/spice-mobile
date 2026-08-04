package org.medtroniclabs.uhis.ncd.data

import org.medtroniclabs.uhis.data.offlinesync.model.ProvenanceDto

data class PatientVisitRequest(
    val patientReference: String? = null,
    val provenance: ProvenanceDto,
    val memberReference: String? = null,
)

data class PatientVisitResponse(
    val encounterReference: String? = null,
    val initialReviewed: Boolean? = false,
)
