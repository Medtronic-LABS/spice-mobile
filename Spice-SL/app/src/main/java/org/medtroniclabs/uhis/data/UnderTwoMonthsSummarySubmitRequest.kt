package org.medtroniclabs.uhis.data

import org.medtroniclabs.uhis.data.offlinesync.model.ProvenanceDto

data class UnderTwoMonthsSummarySubmitRequest(
    val id: String,
    val memberId: String,
    val patientReference: String? = null,
    val provenance: ProvenanceDto,
    val nextVisitDate: String? = null,
    val patientStatus: String? = null,
)
