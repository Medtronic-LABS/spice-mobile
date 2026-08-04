package org.medtroniclabs.uhis.data

import org.medtroniclabs.uhis.data.offlinesync.model.ProvenanceDto

data class ReferPatientResult(
    val encounterId: String?,
    val type: String?,
    val referredReason: String?,
    val referredSiteId: String?,
    val referredClinicianId: String?,
    val patientReference: String?,
    val referred: Boolean = true,
    val provenance: ProvenanceDto?,
    val patientStatus: String?,
    val currentPatientStatus: String?,
    val assessmentName: String?,
    val patientId: String?,
    val householdId: String?,
    val villageId: String?,
    val memberId: String?,
    val category: String? = null,
    val tbIMRCompleted: Boolean? = null,
)
