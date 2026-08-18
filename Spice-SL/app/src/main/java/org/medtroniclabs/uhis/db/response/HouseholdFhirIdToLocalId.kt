package org.medtroniclabs.uhis.db.response

/**
 * Row shape for [org.medtroniclabs.uhis.db.dao.HouseholdDAO.getHouseholdIdsByFhirIds] - a batched
 * fhir_id -> local id lookup used when resolving a household member's household in bulk instead
 * of one query per member.
 */
data class HouseholdFhirIdToLocalId(
    val fhirId: String,
    val id: Long,
)
