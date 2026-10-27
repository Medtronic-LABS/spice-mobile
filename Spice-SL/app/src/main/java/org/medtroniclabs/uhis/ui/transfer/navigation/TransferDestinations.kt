package org.medtroniclabs.uhis.ui.transfer.navigation

import kotlinx.serialization.Serializable

// Type-safe destinations of the Transfer feature. A destination that needs arguments becomes a
// `data class` (for example `data class MemberResults(val memberId: String)`), so no route
// strings are built or parsed by hand.

/**
 * Nested graph that contains every Transfer destination.
 */
@Serializable
data object TransferGraph

/**
 * Opens Member Transfer or Household Transfer.
 */
@Serializable
data object TransferLanding

/**
 * Member Transfer search. Location, and optional gender and age.
 */
@Serializable
data object MemberSearchFilters

/**
 * Members returned for the village chosen on Member Transfer search.
 */
@Serializable
data object MemberResults

/**
 * Member chosen for Member Transfer.
 */
@Serializable
data object MemberTransferMemberDetails

/**
 * Households the selected member can move into.
 */
@Serializable
data object DestinationHouseholdList

/**
 * Destination household for Member Transfer.
 */
@Serializable
data class MemberTransferHouseholdDetails(
    val householdId: Long,
)

/**
 * Member Transfer finished. Done returns to the landing screen.
 */
@Serializable
data object MemberTransferSuccess

/**
 * Household Transfer search. Location only.
 */
@Serializable
data object HouseholdSearchFilters

/**
 * Households on the device for Household Transfer.
 */
@Serializable
data object HouseholdResults

/**
 * Household chosen for Household Transfer.
 */
@Serializable
data class HouseholdTransferHouseholdDetails(
    val householdId: Long,
)

/**
 * Village the household can move to.
 */
@Serializable
data class HouseholdDestinationVillage(
    val householdId: Long,
)

/**
 * Household Transfer finished. Done closes Transfer.
 */
@Serializable
data class HouseholdTransferSuccessRoute(
    val familyName: String,
    val memberCount: Int,
    val newNumber: String,
    val villageName: String,
    val sourceNumber: String,
)
