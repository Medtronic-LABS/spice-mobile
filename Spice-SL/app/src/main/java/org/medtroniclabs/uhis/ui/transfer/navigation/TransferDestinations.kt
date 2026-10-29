package org.medtroniclabs.uhis.ui.transfer.navigation

import kotlinx.serialization.Serializable
import org.medtroniclabs.uhis.ui.transfer.model.AgeRangeFilter
import org.medtroniclabs.uhis.ui.transfer.model.GenderFilter
import org.medtroniclabs.uhis.ui.transfer.model.SearchLocation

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
 * Members returned for the region, gender, and age range chosen on Member Transfer search.
 */
@Serializable
data class MemberResults(
    val location: SearchLocation,
    val gender: GenderFilter,
    val ageRange: AgeRangeFilter,
)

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
 * Households for the region chosen on Household Transfer search.
 */
@Serializable
data class HouseholdResults(
    val location: SearchLocation,
)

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
