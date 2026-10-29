package org.medtroniclabs.uhis.ui.transfer.navigation

import androidx.navigation.NavController
import org.medtroniclabs.uhis.ui.transfer.model.HouseholdTransferOutcome
import org.medtroniclabs.uhis.ui.transfer.model.SearchLocation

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
 * Opens member results for the region, gender, and age range chosen on the search screen.
 */
fun NavController.navigateToMemberResults(results: MemberResults) {
    navigate(results) {
        launchSingleTop = true
    }
}

/**
 * Opens the member details screen for the member chosen from the results.
 *
 * The destination is a type-safe `@Serializable` object, so no route string is built by hand.
 */
fun NavController.navigateToMemberTransferMemberDetails() {
    navigate(MemberTransferMemberDetails) {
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
fun NavController.navigateToMemberTransferHouseholdDetails(householdId: Long) {
    navigate(MemberTransferHouseholdDetails(householdId)) {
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

/**
 * Opens household location filters from the Transfer landing screen.
 */
fun NavController.navigateToHouseholdSearchFilters() {
    navigate(HouseholdSearchFilters) {
        launchSingleTop = true
    }
}

/**
 * Opens the household list for the region chosen on the filters screen.
 */
fun NavController.navigateToHouseholdResults(location: SearchLocation) {
    navigate(HouseholdResults(location)) {
        launchSingleTop = true
    }
}

/**
 * Opens details for the household chosen from the results list.
 */
fun NavController.navigateToHouseholdTransferHouseholdDetails(householdId: Long) {
    navigate(HouseholdTransferHouseholdDetails(householdId)) {
        launchSingleTop = true
    }
}

/**
 * Opens catchment villages the household can move to.
 */
fun NavController.navigateToHouseholdDestinationVillage(householdId: Long) {
    navigate(HouseholdDestinationVillage(householdId)) {
        launchSingleTop = true
    }
}

/**
 * Opens the household transfer success screen and clears the search flow behind it.
 */
fun NavController.navigateToHouseholdTransferSuccess(result: HouseholdTransferOutcome) {
    navigate(
        HouseholdTransferSuccessRoute(
            familyName = result.familyName,
            memberCount = result.memberCount,
            newNumber = result.newNumber,
            villageName = result.villageName,
            sourceNumber = result.sourceNumber,
        ),
    ) {
        popUpTo<HouseholdSearchFilters> { inclusive = true }
        launchSingleTop = true
    }
}
