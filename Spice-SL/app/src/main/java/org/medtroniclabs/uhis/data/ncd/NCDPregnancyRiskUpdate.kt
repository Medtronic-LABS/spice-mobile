package org.medtroniclabs.uhis.data.ncd

import org.medtroniclabs.uhis.data.offlinesync.model.ProvenanceDto

data class NCDPregnancyRiskUpdate(
    var isPregnancyRisk: Boolean? = null,
    val memberReference: String? = null,
    val patientReference: String? = null,
    val provenance: ProvenanceDto? = null,
)
