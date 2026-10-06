package org.medtroniclabs.uhis.db.response

/**
 * Maternal KPI counts from [org.medtroniclabs.uhis.db.dao.MemberAssessmentHistoryDao.getMaternalDashboardCounts].
 *
 * The two PNC fields count visits, not unique women. Together they equal every PNC visit
 * in the selected period.
 */
data class MaternalDashboardCountsRow(
    val pwIdentifiedFirst4MonthsWithAncCount: Int?,
    val anc3PlusCount: Int?,
    val highRiskPregnantWomenCount: Int?,
    val pncWithin72HoursCount: Int?,
    val pncAfter72HoursCount: Int?,
)
