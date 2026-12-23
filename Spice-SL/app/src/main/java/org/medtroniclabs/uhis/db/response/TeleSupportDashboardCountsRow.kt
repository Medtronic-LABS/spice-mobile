package org.medtroniclabs.uhis.db.response

/**
 * Tele Support KPI counts for the dashboard, from [org.medtroniclabs.uhis.db.dao.FollowUpCallsDao.getTeleSupportDashboardCounts].
 *
 * @property totalCalls Calls made by the logged-in user in the date range.
 * @property successfulCalls Of those, calls with status `SUCCESSFUL`.
 * @property unsuccessfulCalls Of those, every other call (unsuccessful, unreachable or wrong number),
 * so successful + unsuccessful = total.
 * @property avgSuccessfulCallMinutes Average duration in minutes of the successful calls; an untimed
 * call counts as 0 minutes. Null when there are no successful calls.
 * @property teleL2cCount Unique patients enrolled at a facility in the date range whose last call
 * before the enrolment was made by the logged-in user.
 */
data class TeleSupportDashboardCountsRow(
    val totalCalls: Int? = 0,
    val successfulCalls: Int? = 0,
    val unsuccessfulCalls: Int? = 0,
    val avgSuccessfulCallMinutes: Double? = null,
    val teleL2cCount: Int? = 0,
)
