package org.medtroniclabs.uhis.data.ncd

import org.medtroniclabs.uhis.data.offlinesync.model.ProvenanceDto

data class NCDMRSummaryRequestResponse(
    val memberReference: String? = null,
    val patientReference: String? = null,
    val encounterReference: String? = null,
    val nextMedicalReviewDate: String? = null,
    val villageId: String? = null,
    val provenance: ProvenanceDto? = null,
    val patientVisitId: String? = null,
    val enrollmentType: String? = null,
    val identityValue: String? = null,
    val diagnosisType: List<String>? = null,
)
