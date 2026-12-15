package org.medtroniclabs.uhis.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey
import org.medtroniclabs.uhis.appextensions.convertToUtcDateTime
import org.medtroniclabs.uhis.data.offlinesync.model.ProvenanceDto
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineSyncStatus
import org.medtroniclabs.uhis.db.entity.EntitiesName.FOLLOW_UP

/**
 * A member due a follow-up call. Its calls are stored in [FollowUpCall].
 *
 * Two kinds of rows use this table:
 * - Server follow-ups (household visit, referral, medical review), downloaded by offline sync
 *   and listed on the follow-up screens. Calls made on the device mark the row
 *   [OfflineSyncStatus.NotSynced], and the next offline sync uploads it with its calls.
 * - Tele Support calls made today by a Nurse, Health Educator or Telecounsellor when the follow-up
 *   list v2 is on (see `TeleSupportCallRepository`). They are saved as
 *   [OfflineSyncStatus.Success], so offline sync never uploads them, and are deleted once their
 *   Bangladesh day has passed.
 *
 * Only one user logs in on a device until app data is cleared, so the two kinds never share a
 * device.
 *
 * @property referenceId Local primary key.
 * @property id Backend follow-up id. Calls of a server follow-up link to it through
 * [FollowUpCall.followUpId]. For a Tele Support row, the call register id of the latest call.
 * @property householdId The member's household, from the backend. Null for Tele Support rows.
 * @property memberId The member: [HouseholdMemberEntity] `fhir_id` for server follow-ups, which the
 * list queries join on. For Tele Support rows, the patientTrackId.
 * @property encounterId The encounter that raised the follow-up, joined to
 * `MemberAssessmentHistory.encounterId`.
 * @property patientStatus The patient status shown on the follow-up list. For Tele Support rows,
 * `DECEASED` when a call reported the member dead, otherwise null.
 * @property currentPatientStatus From the backend; not read on the device.
 * @property reason Why the follow-up was raised, shown on the list. Null for Tele Support rows.
 * @property attempts Calls made so far. A call made on the device adds one. For Tele Support rows,
 * the total attempts including today's calls.
 * @property successfulAttempts Successful calls so far.
 * @property unsuccessfulAttempts Unsuccessful calls so far.
 * @property type For server follow-ups, `HH_VISIT`, `REFERRED` or `MEDICAL_REVIEW`
 * (`FollowUpDefinedParams`). For Tele Support rows, the follow-up tab the call was made from,
 * e.g. `SCREENED`.
 * @property encounterType The encounter type. Expected to be set on server follow-ups. For Tele
 * Support rows, the call type.
 * @property encounterName The encounter's menu name (e.g. NCD), used by the list filters. Expected
 * to be set on server follow-ups.
 * @property encounterDate When the encounter happened. The list sorts on it.
 * @property nextVisitDate When the follow-up is due. The list filters and sorts on it.
 * @property referredSiteId The site the member was referred to, for referral follow-ups.
 * @property referralFacilityType The type of facility the member was referred to, for referral
 * follow-ups.
 * @property villageId The sub-village id, used by the list's village filters. Empty for Tele
 * Support rows.
 * @property isCompleted True once no more calls are due: attempts reached the retry limit, or a
 * wrong number was reported. Completed rows that are synced are deleted after each offline sync
 * download. For Tele Support rows, true when the member is deceased, reported as a wrong number,
 * or out of attempts.
 * @property isWrongNumber True once a call reported the number as wrong. It also completes the
 * follow-up.
 * @property calledAt When the member was last called (epoch millis), as sent by the backend. For
 * Tele Support rows, when the latest call was recorded on the device; rows from before today are
 * deleted on it.
 * @property syncStatus Offline sync state. Rows that are [OfflineSyncStatus.NotSynced] or
 * [OfflineSyncStatus.NetworkError] are uploaded on the next offline sync.
 * @property updatedAt Last change (epoch millis). Rows from the backend take [calledAt].
 * @property txnId Id of the upload, so the backend can drop a repeated one. A new id is set for
 * every call made on the device.
 * @property followUpDetails The follow-up's calls. Not stored: filled from the download, and filled
 * with the unsynced calls before an upload.
 * @property provenance Sent with the upload. Not stored.
 */
@Entity(tableName = FOLLOW_UP)
data class FollowUp(
    @PrimaryKey(autoGenerate = true)
    val referenceId: Long = 0,
    val id: Long?,
    val householdId: String?,
    val memberId: String,
    val encounterId: String?,
    var patientStatus: String?,
    var currentPatientStatus: String? = null,
    val reason: String? = null,
    var attempts: Int = 0,
    var successfulAttempts: Int = 0,
    var unsuccessfulAttempts: Int = 0,
    val type: String,
    val encounterType: String? = null,
    val encounterName: String? = null,
    val encounterDate: String? = null,
    val nextVisitDate: String? = null,
    val referredSiteId: String? = null,
    @ColumnInfo(FU_COLUMN_REFERRAL_FACILITY_TYPE)
    val referralFacilityType: String? = null,
    val villageId: String,
    var isCompleted: Boolean = false,
    var isWrongNumber: Boolean = false,
    var calledAt: Long? = null,
    var syncStatus: OfflineSyncStatus = OfflineSyncStatus.Success,
    var updatedAt: Long = System.currentTimeMillis(),
    var txnId: String? = null,
) {
    @Ignore
    var followUpDetails: List<FollowUpCall>? = null

    @Ignore
    var provenance: ProvenanceDto = ProvenanceDto(modifiedDate = System.currentTimeMillis().convertToUtcDateTime())
}

const val FU_COLUMN_REFERRAL_FACILITY_TYPE = "referralFacilityType"
