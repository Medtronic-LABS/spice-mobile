package org.medtroniclabs.uhis.data.resource

import org.medtroniclabs.uhis.data.offlinesync.model.ProvenanceDto

data class LabourDeliverySummaryRequest(
    var motherDTO: MotherDTO?,
    var neonateDTO: NeonateDTO?,
)

data class MotherDTO(
    val id: String? = null,
    val patientReference: String? = null,
    val patientId: String? = null,
    val memberId: String? = null,
    var nextVisitDate: String? = null,
    val householdId: String? = null,
    val provenance: ProvenanceDto,
    val patientStatus: String? = null,
)

data class NeonateDTO(
    val id: String? = null,
    val patientReference: String? = null,
    val patientId: String? = null,
    val memberId: String? = null,
    val householdId: String? = null,
    val provenance: ProvenanceDto,
    val patientStatus: String? = null,
)
