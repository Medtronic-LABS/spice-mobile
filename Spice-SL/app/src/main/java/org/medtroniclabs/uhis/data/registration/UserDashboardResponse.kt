package org.medtroniclabs.uhis.data.registration

/**
 * Online dashboard-count entity.
 * The screen reads only [kpis]. Extra JSON count fields from the backend are ignored.
 */
data class UserDashboardResponse(
    val kpis: List<DashboardKpi>? = null,
)

/**
 * One dashboard KPI from the backend.
 * [key] identifies the card. [en] and [bn] are titles. [value] stays a string
 * so counts, `00:00`, and `0.00` can all be shown as returned.
 */
data class DashboardKpi(
    val key: String? = null,
    val en: String? = null,
    val bn: String? = null,
    val value: String? = null,
)
