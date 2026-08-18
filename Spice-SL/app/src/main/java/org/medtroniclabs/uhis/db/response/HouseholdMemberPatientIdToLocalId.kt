package org.medtroniclabs.uhis.db.response

/**
 * Row shape for [org.medtroniclabs.uhis.db.dao.PregnancyDetailDao.getHHMLocalIdsByPatientIds] - a
 * batched household-member patient_id -> local id lookup used to resolve a pregnancy record's
 * neonate in bulk instead of one query per record.
 */
data class HouseholdMemberPatientIdToLocalId(
    val patientId: String,
    val id: Long,
)
