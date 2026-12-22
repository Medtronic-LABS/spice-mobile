package org.medtroniclabs.uhis.data.offlinesync.model

import com.google.gson.JsonElement

data class Assessment(
    val referenceId: Long,
    val assessmentType: String,
    val assessmentDetails: JsonElement,
    val villageId: String, // Sub-Village id of household else member
    val assessmentDate: String? = null,
    val patientStatus: String,
    val referredReasons: String? = null,
    val summary: JsonElement?,
    val peerSupervisorId: Long,
    val encounter: AssessmentEncounter,
    val followUpId: Long? = null,
    val updatedAt: Long,
    var txnId: String? = null,
    val shasthyaShebikaId: String? = null,
    val version: Long? = null,
)
