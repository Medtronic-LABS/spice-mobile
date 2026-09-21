package org.medtroniclabs.uhis.data.offlinesync.model

import org.medtroniclabs.uhis.db.entity.FollowUp
import org.medtroniclabs.uhis.db.entity.MemberAssessmentHistoryEntity

data class ResponseMemberDetails(
    val member: HouseHoldMember,
    val followUps: List<FollowUp>?,
    val assessmentHistory: List<MemberAssessmentHistoryEntity>?,
)
