package org.medtroniclabs.uhis.data

import org.medtroniclabs.uhis.db.entity.CulturesEntity

data class LoginResponse(
    val firstName: String?,
    val lastName: String?,
    val username: String?,
    val isActive: Boolean,
    val roles: List<UserRole>?,
    val id: Long,
    val authorization: String?,
    var deviceInfoId: Long?,
    val countryCode: String?,
    val country: CountryModel,
    val currentDate: Long,
    var timezone: TimeZoneModel? = null,
    var tenantId: Long,
    var cultureId: Long? = null,
    var culture: CulturesEntity? = null,
    val organizations: ArrayList<OrganizationModel>? = null,
    val isSuperUser: Boolean,
    val isTermsAndConditionsAccepted: Boolean? = null,
    val suiteAccess: List<String>,
    val client: String,
    val phoneNumber: String? = null,
    val resyncDetails: ResyncDetails? = null,
)

/**
 * The user's current remote resync, from the backend's active `user_resync_request` row. Null on
 * the login response when the user has never had one.
 */
data class ResyncDetails(
    val token: String? = null,
    val scope: String? = null,
    val frozen: Boolean? = null,
)

data class TimeZoneModel(
    val id: Long,
    val offset: String? = null,
    val description: String,
)

data class CountryModel(
    val id: Long,
    val name: String,
    val countryCode: String? = null,
    val phoneNumberCode: String? = null,
    val unitMeasurement: String? = null,
    val tenantId: Long? = null,
)

data class OrganizationModel(
    val id: Long,
    val name: String,
)

data class UserRole(
    val id: Int,
    val name: String,
    val level: Int,
    val authority: String,
)
