package org.medtroniclabs.uhis.ui.transfer.navigation

import androidx.navigation.NavController

// Navigation actions of the Transfer feature. Screens never touch destinations directly: they
// receive callbacks, and TransferNavGraph connects those callbacks to the functions below. That
// keeps every screen free of NavController, so it can be previewed and tested on its own.

/**
 * Opens the member search filters screen from the Transfer landing screen.
 *
 * The destination is a type-safe `@Serializable` object, so no route string is built by hand.
 * If the destination later needs arguments, add them to `MemberSearchFilters` and pass them
 * through this function so callers stay unchanged.
 */
fun NavController.navigateToMemberSearchFilters() {
    navigate(MemberSearchFilters) {
        // Ignore repeated calls while the filters screen is already on top, so a double tap
        // can't push the same screen onto the back stack twice.
        launchSingleTop = true
    }
}

/**
 * Opens the members already returned for the selected village.
 */
fun NavController.navigateToMemberResults() {
    navigate(MemberResults) {
        launchSingleTop = true
    }
}

/**
 * Opens the member details screen for the member chosen from the results.
 *
 * The destination is a type-safe `@Serializable` object, so no route string is built by hand.
 */
fun NavController.navigateToMemberDetails() {
    navigate(MemberDetails) {
        launchSingleTop = true
    }
}

/**
 * Opens catchment households the selected member can move into.
 */
fun NavController.navigateToDestinationHouseholds() {
    navigate(DestinationHouseholdList) {
        launchSingleTop = true
    }
}

/**
 * Opens the household chosen on Select Destination.
 */
fun NavController.navigateToDestinationHouseholdDetails(householdId: Long) {
    navigate(DestinationHouseholdDetails(householdId)) {
        launchSingleTop = true
    }
}

/**
 * Opens the success screen after Confirm Transfer.
 */
fun NavController.navigateToMemberTransferSuccess() {
    navigate(MemberTransferSuccess) {
        launchSingleTop = true
    }
}

/**
 * Returns to the Transfer home screen after Done on the success page.
 */
fun NavController.finishMemberTransfer() {
    popBackStack(TransferLanding, inclusive = false)
}
