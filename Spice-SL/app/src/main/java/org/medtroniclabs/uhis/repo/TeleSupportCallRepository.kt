package org.medtroniclabs.uhis.repo

import org.medtroniclabs.uhis.common.DateUtils
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.common.FilterEnum
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.model.FilterModel
import org.medtroniclabs.uhis.data.model.PatientListResModel
import org.medtroniclabs.uhis.data.model.UpdatePatientCallRegister
import org.medtroniclabs.uhis.data.offlinesync.model.FollowUpCallStatus
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineSyncStatus
import org.medtroniclabs.uhis.db.entity.FollowUp
import org.medtroniclabs.uhis.db.entity.FollowUpCall
import org.medtroniclabs.uhis.db.local.RoomHelper
import org.medtroniclabs.uhis.ui.followup.FollowUpDefinedParams
import javax.inject.Inject

/**
 * Tele Support calls made today for one follow-up (encounter) of a member, as stored on the
 * device. [encounterId] comes from GET call-register.
 */
data class TeleSupportCallState(
    val memberId: String,
    val encounterId: String?,
    val totalAttempts: Int,
    val latestStatus: FollowUpCallStatus?,
    val isDeceased: Boolean,
    val isWrongNumber: Boolean,
)

/**
 * The page after today's local calls are applied, and how many server rows were dropped.
 */
data class TeleSupportOverlayResult(
    val items: List<PatientListResModel>,
    val removedCount: Int,
)

/**
 * Stores the Tele Support calls made today (Nurse, Health Educator, Telecounsellor) in the
 * FollowUp/FollowUpCall tables, and applies them to the follow-up list v2 response, whose data
 * is current only up to the previous day.
 *
 * A row's type is the follow-up tab the call was made from (e.g. `OVERDUE`, `MISSED_VISIT`). Rows
 * are keyed by that type and the card's encounterId, since a member can be on more than one tab
 * or come back to a tab with a new encounter. Rows are saved as synced so offline sync never uploads them, and deleted once
 * their Bangladesh day has passed.
 */
class TeleSupportCallRepository @Inject constructor(
    private val roomHelper: RoomHelper,
) {
    /**
     * Records a call after `PUT spice-service/call-register` succeeded.
     *
     * @param followUpType the follow-up tab the call was made from.
     * @param patientTrackId the member, from the call-register response.
     * @param encounterId the encounter the call was made for, from GET call-register.
     * @param serverTotalAttempts the member's total attempts including this call, from the PUT
     * call-register response. Null when the backend didn't send it; today's stored total plus
     * this call is used then.
     * @param request the call result that was submitted.
     */
    suspend fun recordCall(
        followUpType: String,
        patientTrackId: Long,
        encounterId: String?,
        serverTotalAttempts: Int?,
        request: UpdatePatientCallRegister,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val memberId = patientTrackId.toString()
        val existing = roomHelper
            .getFollowUpsByMemberIds(followUpType, listOf(memberId), allMembers = false)
            .firstOrNull {
                it.encounterId == encounterId &&
                    it.calledAt?.let { calledAt -> DateUtils.isTodayInBangladesh(calledAt, nowMillis) } == true
            }
        val totalAttempts = totalAttemptsAfterCall(serverTotalAttempts, existing?.attempts)
        val status = callStatusOf(request.status)
        val isDeceased = existing?.patientStatus == FollowUpDefinedParams.PATIENT_STATUS_DECEASED || isDeceasedReason(request.reason)
        val isWrongNumber = existing?.isWrongNumber == true || request.wrongNumber
        val followUp = FollowUp(
            referenceId = existing?.referenceId ?: 0,
            id = request.callRegisterId,
            householdId = null,
            memberId = memberId,
            encounterId = encounterId,
            patientStatus = if (isDeceased) FollowUpDefinedParams.PATIENT_STATUS_DECEASED else null,
            reason = null,
            attempts = totalAttempts,
            type = followUpType,
            villageId = "",
            isCompleted = isDeceased || isWrongNumber || remainingAttempts(totalAttempts, SecuredPreference.getTeleSupportMaxAttempts(followUpType)) == 0,
            isWrongNumber = isWrongNumber,
            calledAt = nowMillis,
            syncStatus = OfflineSyncStatus.Success,
            updatedAt = nowMillis,
        )
        val call = FollowUpCall(
            followUpId = followUp.referenceId,
            callDate = DateUtils.formatDate(nowMillis) ?: "",
            duration = request.duration,
            attempts = totalAttempts,
            status = status,
            callType = request.callType,
            isWillingToVisitUHC = request.isWillingToVisitUHC,
            reason = null,
            otherReason = null,
            wrongNumber = request.wrongNumber,
            isSynced = true,
        )
        roomHelper.saveFollowUpWithCall(followUp, call)
    }

    /**
     * Deletes the [followUpType] tab's calls stored before today, in Bangladesh time. By then the
     * follow-up list v2 data includes them.
     */
    suspend fun deleteCallsBeforeToday(
        followUpType: String,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        roomHelper.deleteFollowUpsCalledBefore(
            followUpType,
            DateUtils.startOfDayInBangladeshMillis(nowMillis),
        )
    }

    /**
     * Today's stored calls from the [followUpType] tab for [memberIds] (patientTrackIds), or for
     * every member when [allMembers] is true: one per follow-up (encounter) called.
     */
    suspend fun getTodayCalls(
        followUpType: String,
        memberIds: List<String>,
        nowMillis: Long = System.currentTimeMillis(),
        allMembers: Boolean = false,
    ): List<TeleSupportCallState> {
        val followUps = roomHelper
            .getFollowUpsByMemberIds(followUpType, memberIds.distinct(), allMembers)
            .filter { it.calledAt?.let { calledAt -> DateUtils.isTodayInBangladesh(calledAt, nowMillis) } == true }
        if (followUps.isEmpty()) return emptyList()
        val latestCallByFollowUp = roomHelper
            .getFollowUpCallsByFollowUpIds(followUps.map { it.referenceId })
            .groupBy { it.followUpId }
            .mapValues { (_, calls) -> calls.maxByOrNull { it.id } }
        return followUps.map { followUp ->
            TeleSupportCallState(
                memberId = followUp.memberId,
                encounterId = followUp.encounterId,
                totalAttempts = followUp.attempts,
                latestStatus = latestCallByFollowUp[followUp.referenceId]?.status,
                isDeceased = followUp.patientStatus == FollowUpDefinedParams.PATIENT_STATUS_DECEASED,
                isWrongNumber = followUp.isWrongNumber,
            )
        }
    }

    /**
     * Applies today's stored calls from the [followUpType] tab to a page of that tab's follow-up
     * list v2 response.
     */
    suspend fun applyTodayCalls(
        followUpType: String,
        page: List<PatientListResModel>,
        filter: FilterModel?,
        nowMillis: Long = System.currentTimeMillis(),
    ): TeleSupportOverlayResult {
        val calls = getTodayCalls(followUpType, page.mapNotNull { it.id?.toString() }, nowMillis)
        return applyTeleSupportCalls(page, calls, filter, SecuredPreference.getTeleSupportMaxAttempts(followUpType))
    }

    /**
     * The patientTrackIds to send as `todayCalledPatientTrackIds`: members called today from the
     * [followUpType] tab who match [filter]'s call filters. Null when no call filter is applied,
     * since the server then returns every member anyway.
     */
    suspend fun getTodayCalledIdsMatching(
        followUpType: String,
        filter: FilterModel?,
        nowMillis: Long = System.currentTimeMillis(),
    ): List<Long>? {
        if (!hasCallFilter(filter)) return null
        val calls = getTodayCalls(followUpType, emptyList(), nowMillis, allMembers = true)
        return todayCalledIdsMatching(calls, filter, SecuredPreference.getTeleSupportMaxAttempts(followUpType))
    }
}

/**
 * Whether [filter] has a call filter (remaining attempts, call status or days since last call).
 * The server evaluates these on data up to the previous day.
 */
internal fun hasCallFilter(filter: FilterModel?): Boolean =
    !filter?.remainingAttempts.isNullOrEmpty() ||
        !filter?.callStatus.isNullOrBlank() ||
        !filter?.daysSinceLastCall.isNullOrBlank()

/**
 * IDs of the members in [calls] the list would keep: not deceased, not a wrong number, with
 * attempts left, and matching [filter]'s call filters. Same rules as [applyTeleSupportCalls].
 * A member called for more than one encounter is listed once.
 */
internal fun todayCalledIdsMatching(
    calls: List<TeleSupportCallState>,
    filter: FilterModel?,
    maxAttempts: Int,
): List<Long> =
    calls
        .filter { call ->
            val remaining = remainingAttempts(call.totalAttempts, maxAttempts)
            !call.isDeceased && !call.isWrongNumber && remaining > 0 && matchesCallFilters(remaining, call.latestStatus, filter)
        }.mapNotNull { it.memberId.toLongOrNull() }
        .distinct()

/**
 * Total attempts after the call just made. [serverTotalAttempts] comes from the PUT
 * call-register response and already includes the call; when it is missing, today's stored
 * total plus one is used.
 */
internal fun totalAttemptsAfterCall(
    serverTotalAttempts: Int?,
    storedTotalToday: Int?,
): Int = serverTotalAttempts ?: ((storedTotalToday ?: 0) + 1)

/**
 * Remaining attempts: [maxAttempts] minus [totalAttempts], never below 0.
 */
internal fun remainingAttempts(
    totalAttempts: Int,
    maxAttempts: Int,
): Int = (maxAttempts - totalAttempts).coerceAtLeast(0)

internal fun isDeceasedReason(reason: String?): Boolean = reason.equals(DefinedParams.DIED, ignoreCase = true)

internal fun callStatusOf(status: String?): FollowUpCallStatus =
    FollowUpCallStatus.entries.firstOrNull { it.name.equals(status, ignoreCase = true) } ?: FollowUpCallStatus.UNSUCCESSFUL

/**
 * The call status filter value ([FilterEnum.SUCCESSFUL] / [FilterEnum.UN_SUCCESSFUL]) for [status].
 */
internal fun callStatusFilterValue(status: FollowUpCallStatus): String =
    if (status == FollowUpCallStatus.SUCCESSFUL) FilterEnum.SUCCESSFUL.title else FilterEnum.UN_SUCCESSFUL.title

/**
 * Whether a member called today still matches the selected call filters. Days since last call
 * is 0 for them, so only "less than 10 days" matches.
 */
internal fun matchesCallFilters(
    remaining: Int,
    status: FollowUpCallStatus?,
    filter: FilterModel?,
): Boolean {
    if (filter == null) return true
    val remainingFilter = filter.remainingAttempts
    if (!remainingFilter.isNullOrEmpty() && remaining !in remainingFilter) return false
    val statusFilter = filter.callStatus
    if (!statusFilter.isNullOrBlank() && status != null && !statusFilter.equals(callStatusFilterValue(status), ignoreCase = true)) return false
    val daysFilter = filter.daysSinceLastCall
    return !(!daysFilter.isNullOrBlank() && daysFilter != FollowUpDefinedParams.DAYS_SINCE_LAST_CALL_LT_10)
}

/**
 * Applies [calls] to [page]. A card takes the call stored for its encounterId.
 *
 * - a called member's [PatientListResModel.retryAttempts] (shown as remaining attempts) becomes
 *   [maxAttempts] minus today's total attempts, and its [PatientListResModel.callInitiated] is
 *   cleared: today's call is finished, and the server's flag can still show a call that was open
 *   when the previous day's data was taken;
 * - a called member is dropped when deceased, reported as a wrong number, out of attempts, or no
 *   longer matching the call filters. The backend filters on data up to the previous day, so only
 *   members called today are checked again;
 * - members not in [page] are never added. A member whose call today makes them match the call
 *   filters comes from the server instead, through `todayCalledPatientTrackIds`.
 */
internal fun applyTeleSupportCalls(
    page: List<PatientListResModel>,
    calls: List<TeleSupportCallState>,
    filter: FilterModel?,
    maxAttempts: Int,
): TeleSupportOverlayResult {
    if (calls.isEmpty()) return TeleSupportOverlayResult(page, 0)
    val byEncounter = calls.filter { it.encounterId != null }.associateBy { it.encounterId }
    var removed = 0
    val items = page.mapNotNull { item ->
        val call = item.encounterId?.let { byEncounter[it] } ?: return@mapNotNull item
        val remaining = remainingAttempts(call.totalAttempts, maxAttempts)
        if (call.isDeceased || call.isWrongNumber || remaining == 0 || !matchesCallFilters(remaining, call.latestStatus, filter)) {
            removed++
            return@mapNotNull null
        }
        item.copy(retryAttempts = remaining, callInitiated = false)
    }
    return TeleSupportOverlayResult(items, removed)
}
