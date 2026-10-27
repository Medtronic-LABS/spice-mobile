package org.medtroniclabs.uhis.ui.transfer.navigation

import kotlinx.serialization.Serializable

// Type-safe destinations of the Transfer feature. A destination that needs arguments becomes a
// `data class` (for example `data class MemberResults(val memberId: String)`), so no route
// strings are built or parsed by hand.

/** Nested graph that contains every Transfer destination. */
@Serializable
data object TransferGraph

@Serializable
data object TransferLanding

@Serializable
data object MemberSearchFilters

@Serializable
data object MemberResults

@Serializable
data object MemberDetails

@Serializable
data object DestinationHouseholdList

@Serializable
data class DestinationHouseholdDetails(
    val householdId: Long,
)

@Serializable
data object MemberTransferSuccess
