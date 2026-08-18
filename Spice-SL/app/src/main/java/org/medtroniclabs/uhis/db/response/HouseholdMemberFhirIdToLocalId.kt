package org.medtroniclabs.uhis.db.response

/**
 * Row shape for [org.medtroniclabs.uhis.db.dao.PregnancyDetailDao.getHHMLocalIdsByFhirIds] - a
 * batched household-member fhir_id -> local id lookup used when resolving pregnancy details in
 * bulk instead of one query per record.
 */
data class HouseholdMemberFhirIdToLocalId(
    val fhirId: String,
    val id: Long,
)
