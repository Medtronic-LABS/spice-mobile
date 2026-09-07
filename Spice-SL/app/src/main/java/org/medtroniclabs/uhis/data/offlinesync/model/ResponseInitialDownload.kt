package org.medtroniclabs.uhis.data.offlinesync.model

import org.medtroniclabs.uhis.db.entity.FollowUp
import org.medtroniclabs.uhis.db.entity.PregnancyDetail

/**
 * Combined payload used after the four entity download APIs succeed.
 * [lastSyncTime] is unused for persistence; each slice stores its own watermark.
 */
data class ResponseInitialDownload(
    val households: List<HouseHold>?,
    val members: List<HouseHoldMember>?,
    val pregnancyInfos: List<PregnancyDetail>?,
    val followUps: List<FollowUp>?,
    val followUpCriteria: FollowUpCriteria?,
    val lastSyncTime: String = "",
)

/** Response of POST /offline-sync/households. */
data class ResponseSyncedHouseholds(
    val households: List<HouseHold>?,
    val lastSyncTime: String?,
)

/** Response of POST /offline-sync/members. */
data class ResponseSyncedMembers(
    val members: List<HouseHoldMember>?,
    val lastSyncTime: String?,
)

/** Response of POST /offline-sync/pregnancy-info. */
data class ResponseSyncedPregnancyInfo(
    val pregnancyInfos: List<PregnancyDetail>?,
    val lastSyncTime: String?,
)

/** Response of POST /offline-sync/follow-ups, including follow-up criteria. */
data class ResponseSyncedFollowUps(
    val followUps: List<FollowUp>?,
    val followUpCriteria: FollowUpCriteria?,
    val lastSyncTime: String?,
)
