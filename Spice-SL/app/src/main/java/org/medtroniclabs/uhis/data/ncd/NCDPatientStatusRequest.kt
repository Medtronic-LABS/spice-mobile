package org.medtroniclabs.uhis.data.ncd

import org.medtroniclabs.uhis.data.offlinesync.model.ProvenanceDto

data class NCDPatientStatusRequest(
    val id: String? = null,
    val memberReference: String? = null,
    val provenance: ProvenanceDto? = null,
    val ncdPatientStatus: NcdPatientStatus? = null,
    val patientReference: String? = null,
    val patientVisitId: String? = null,
)

data class NcdPatientStatus(
    val id: String? = null,
    val diabetesStatus: String? = null,
    val hypertensionStatus: String? = null,
    val hypertensionYearOfDiagnosis: String? = null,
    val diabetesYearOfDiagnosis: String? = null,
    val diabetesControlledType: String? = null,
    val diabetesDiagnosis: String? = null,
)
