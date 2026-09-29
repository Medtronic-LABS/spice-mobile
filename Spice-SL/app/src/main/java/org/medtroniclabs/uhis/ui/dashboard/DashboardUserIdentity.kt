package org.medtroniclabs.uhis.ui.dashboard

/**
 * Name and login id shown on the in-app dashboard footer.
 */
data class DashboardUserIdentity(
    val fullName: String,
    val userId: String,
)

/**
 * Builds the dashboard footer identity from authenticated profile fields.
 *
 * Full name joins first, middle, and last name. User ID is the login username,
 * or the phone number when the username is blank.
 */
fun dashboardUserIdentity(
    firstName: String?,
    middleName: String?,
    lastName: String?,
    username: String?,
    phoneNumber: String?,
): DashboardUserIdentity? {
    val fullName = listOfNotNull(firstName, middleName, lastName)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString(" ")
    val userId = username?.trim()?.takeIf { it.isNotEmpty() }
        ?: phoneNumber?.trim().orEmpty()
    if (fullName.isEmpty() && userId.isEmpty()) return null
    return DashboardUserIdentity(fullName = fullName, userId = userId)
}
