package org.medtroniclabs.uhis.data.offlinesync.model

import org.medtroniclabs.uhis.db.entity.FollowUp
import org.medtroniclabs.uhis.db.entity.PregnancyDetail

data class ResponseInitialDownload(
    val households: List<HouseHold>?,
    val members: List<HouseHoldMember>?,
    val pregnancyInfos: List<PregnancyDetail>?,
    val followUps: List<FollowUp>?,
    val followUpCriteria: FollowUpCriteria?,
    val lastSyncTime: String,
)
