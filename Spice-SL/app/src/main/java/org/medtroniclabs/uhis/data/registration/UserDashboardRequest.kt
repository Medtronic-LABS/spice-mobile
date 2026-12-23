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
    /**
     * Upazila ids for HE or TC. Nurse omits this field.
     * Null when no location filter is applied, meaning all assigned Upazilas.
     * One selected Upazila sends that id. TC Division-only or District-only
     * sends the assigned Upazila ids under that Division or District.
     */
    val upazilaIds: List<Long>? = null,
)

data class CustomDateModel(val startDate: String? = null, val endDate: String? = null)
