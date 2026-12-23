package org.medtroniclabs.uhis.db.entity

import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.common.DateUtils
import org.medtroniclabs.uhis.common.DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ
import org.medtroniclabs.uhis.common.DateUtils.DATE_ddMMyyyy
import org.medtroniclabs.uhis.common.RoleConstant
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.offlinesync.model.FollowUpCallStatus
import org.medtroniclabs.uhis.data.servicerecipient.PatientHistoryDataItem
import org.medtroniclabs.uhis.db.entity.EntitiesName.FOLLOW_UP_CALL
import org.medtroniclabs.uhis.formgeneration.config.DefinedParams
import org.medtroniclabs.uhis.ui.assessment.utils.AssessmentUtil
import java.util.Locale

const val INDEX_FOLLOW_UP_CALL_FOLLOW_UP_DATE = "idx_follow_up_call_follow_up_date"

/**
 * One call made for a [FollowUp], either on this device or downloaded by offline sync.
 *
 * A call made on the device starts with [isSynced] false and is uploaded with its follow-up. It is
 * marked synced only when the backend sends it back in a later download, not when it is uploaded.
 * Tele Support calls (follow-up list v2) are saved as synced, so they are never uploaded.
 *
 * @property id Local primary key.
 * @property followUpId The follow-up this call belongs to. For server follow-ups, the backend id
 * ([FollowUp.id]); a downloaded call takes it from [callRegisterId]. For Tele Support calls, the
 * local [FollowUp.referenceId], because a Tele Support row's [FollowUp.id] changes with every call.
 * @property callDate When the call was made, as `yyyy-MM-dd'T'HH:mm:ssZZZZZ`
 * ([DATE_FORMAT_yyyyMMddHHmmssZZZZZ]).
 * @property duration Call length in minutes. Null when the call wasn't timed.
 * @property attempts The follow-up's total attempts, including this call.
 * @property status The call's outcome.
 * @property callType The call category, e.g. `MISSED_VISIT`.
 * @property isWillingToVisitUHC Whether the member agreed to visit the health centre. Null when not
 * asked.
 * @property reason The reason picked for the call's outcome. Null for Tele Support calls.
 * @property otherReason Free-text reason, when "other" was picked. Null for Tele Support calls.
 * @property wrongNumber True when the number was reported as wrong.
 * @property isSynced True once the backend has the call. Offline sync uploads only calls where this
 * is false.
 * @property latitude Device location when the call was recorded. 0 when not known.
 * @property longitude Device location when the call was recorded. 0 when not known.
 * @property calledByUserId The user who made the call. Together with [followUpId] and [callDate],
 * it matches a downloaded call to one already on the device.
 * @property calledByUserFullName The caller's name, shown in the call history.
 * @property calledByUserRole The caller's role, shown in the call history.
 * @property callRegisterId The backend follow-up id, sent with each downloaded call. Not stored: a
 * downloaded call that isn't on the device yet gets it as its [followUpId].
 */
@Entity(
    tableName = FOLLOW_UP_CALL,
    indices = [
        // The follow-up list looks up each follow-up's latest call.
        Index(value = ["followUpId", "callDate"], name = INDEX_FOLLOW_UP_CALL_FOLLOW_UP_DATE),
    ],
)
data class FollowUpCall(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val followUpId: Long,
    val callDate: String,
    val duration: Double?,
    val attempts: Int = 0,
    val status: FollowUpCallStatus = FollowUpCallStatus.UNSUCCESSFUL,
    val callType: String?,
    val isWillingToVisitUHC: Boolean?,
    val reason: String?,
    val otherReason: String?,
    val wrongNumber: Boolean = false,
    val isSynced: Boolean = false,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val calledByUserId: String = SecuredPreference.getUserId().toString(),
    val calledByUserFullName: String = AssessmentUtil.getLocalServiceProvidedByName() ?: "",
    val calledByUserRole: String = SecuredPreference.getRole(),
) {
    @Ignore
    var callRegisterId: Long = 0

    fun toPatientHistoryDataItem(): List<PatientHistoryDataItem> {
        val items = mutableListOf<PatientHistoryDataItem>()
        val calledAt = DateUtils.convertDateFormat(
            callDate,
            DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
            DATE_ddMMyyyy,
        )
        val duration = formatDuration()
        items.add(PatientHistoryDataItem(R.string.call_date, "$calledAt $duration"))
        items.add(PatientHistoryDataItem(R.string.called_by, "$calledByUserFullName ${RoleConstant.getRoleInDisplayFormatWithBraces(calledByUserRole)}"))
        items.add(PatientHistoryDataItem(R.string.call_category, getCallCategory(callType)))
        items.add(PatientHistoryDataItem(R.string.call_status, status.name))
        items.add(PatientHistoryDataItem(R.string.agreed_to_visit, getAgreedToVisit(isWillingToVisitUHC)))
        items.add(PatientHistoryDataItem(R.string.reason, reason))
        return items
    }

    private fun formatDuration(): String {
        duration?.let {
            val totalSeconds = (it * 60).toLong()
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60

            return String.format(Locale.ENGLISH, "(%02d:%02d min)", minutes, seconds)
        }
        return ""
    }

    private fun getCallCategory(cc: String?): String? {
        if (cc == "MISSED_VISIT") {
            return DefinedParams.MISSED_VISIT
        }

        return cc
    }

    private fun getAgreedToVisit(visit: Boolean?): String? {
        visit?.let {
            return if (it) "Yes" else "No"
        }
        return null
    }
}
