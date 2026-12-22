package org.medtroniclabs.uhis.data.registration

data class UserDashboardRequest(
    val sortField: String? = null,
    val customDate: CustomDateModel? = null,
    val tenantId: Long,
    val userId: String,
    val shasthyaShebikaId: Long? = null,
    /**
     * Tele Support patient category, such as `OVERDUE` or `SCREENED`.
     * Null means All categories combined.
     */
    val followUpType: String? = null,
)

data class CustomDateModel(val startDate: String? = null, val endDate: String? = null)
