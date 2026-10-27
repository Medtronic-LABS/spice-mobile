package org.medtroniclabs.uhis.ui.transfer.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute
import org.medtroniclabs.uhis.ui.household.viewmodel.HouseholdListViewModel
import org.medtroniclabs.uhis.ui.transfer.model.TransferMemberCatalog
import org.medtroniclabs.uhis.ui.transfer.screens.DestinationHouseholdDetailsScreen
import org.medtroniclabs.uhis.ui.transfer.screens.DestinationHouseholdListScreen
import org.medtroniclabs.uhis.ui.transfer.screens.MemberDetailsScreen
import org.medtroniclabs.uhis.ui.transfer.screens.MemberResultsScreen
import org.medtroniclabs.uhis.ui.transfer.screens.MemberSearchFiltersScreen
import org.medtroniclabs.uhis.ui.transfer.screens.MemberTransferSuccessScreen
import org.medtroniclabs.uhis.ui.transfer.screens.TransferLandingScreen
import org.medtroniclabs.uhis.ui.transfer.viewmodel.DestinationHouseholdDetailsViewModel
import org.medtroniclabs.uhis.ui.transfer.viewmodel.TransferViewModel

/**
 * Transfer feature graph. New Transfer screens are registered here. Other features expose
 * their own `xxxGraph()` extension the same way, so the host never grows.
 *
 * Member search stays on one [TransferViewModel], owned by the search filters screen, so the
 * chosen member is still available on the later screens. Destination households are not stored
 * there.
 *
 * Select Destination uses the existing [HouseholdListViewModel]. That already loads every SS
 * for the logged-in user, loads sub-villages only after an SS is chosen, and reads households
 * with [org.medtroniclabs.uhis.repo.HouseHoldRepository.getFilteredHouseholdsLiveData]. The
 * village list stays empty until an SS is selected, and clearing the SS clears the village.
 *
 * The tapped household id is passed on the [DestinationHouseholdDetails] route. A separate
 * [DestinationHouseholdDetailsViewModel] reads that one household and its members from the
 * local database. Confirm does not save the transfer. The success screen reads the household
 * already loaded by that details view model, which is still on the back stack.
 */
fun NavGraphBuilder.transferGraph(
    navController: NavController,
    onFinish: () -> Unit,
    runWhenOnline: (action: () -> Unit) -> Unit,
) {
    navigation<TransferGraph>(startDestination = TransferLanding) {
        composable<TransferLanding> {
            TransferLandingScreen(
                onMemberTransfer = { runWhenOnline { navController.navigateToMemberSearchFilters() } },
                onHouseholdTransfer = { runWhenOnline {} },
                onBack = onFinish,
            )
        }

        composable<MemberSearchFilters> {
            MemberSearchFiltersScreen(
                onBack = navController::popBackStack,
                onSearchSuccess = navController::navigateToMemberResults,
            )
        }

        composable<MemberResults> { entry ->
            MemberResultsScreen(
                viewModel = entry.memberSearchViewModel(navController),
                onMemberSelected = navController::navigateToMemberDetails,
                onBack = navController::popBackStack,
            )
        }

        composable<MemberDetails> { entry ->
            val viewModel = entry.memberSearchViewModel(navController)
            val member = viewModel.selectedMember
            if (member == null) {
                LaunchedEffect(Unit) { navController.popBackStack() }
            } else {
                MemberDetailsScreen(
                    member = member,
                    replacementCandidates =
                        TransferMemberCatalog
                            .remainingHouseholdMembers(member)
                            .map { other -> other.name },
                    needsHeadReassignment = member.isHouseholdHead && member.totalInHousehold > 1,
                    onTransfer = navController::navigateToDestinationHouseholds,
                    onBack = navController::popBackStack,
                )
            }
        }

        // Own view model, scoped to this screen, so destination filters do not sit on TransferViewModel.
        composable<DestinationHouseholdList> {
            DestinationHouseholdListScreen(
                viewModel = hiltViewModel<HouseholdListViewModel>(),
                onHouseholdSelected = navController::navigateToDestinationHouseholdDetails,
                onBack = navController::popBackStack,
            )
        }

        // householdId comes from the route. This screen only loads that household.
        composable<DestinationHouseholdDetails> { entry ->
            val viewModel = entry.memberSearchViewModel(navController)
            val detailsViewModel: DestinationHouseholdDetailsViewModel = hiltViewModel()
            val householdId = entry.toRoute<DestinationHouseholdDetails>().householdId
            LaunchedEffect(householdId) { detailsViewModel.load(householdId) }
            if (detailsViewModel.loadFailed) {
                LaunchedEffect(Unit) { navController.popBackStack() }
            } else {
                DestinationHouseholdDetailsScreen(
                    household = detailsViewModel.household,
                    members = detailsViewModel.members,
                    memberName = viewModel.selectedMember?.name.orEmpty(),
                    assignedSk = detailsViewModel.loggedInSkName(),
                    onConfirm = navController::navigateToMemberTransferSuccess,
                    onBack = navController::popBackStack,
                )
            }
        }

        // Details stays under this screen, so the household loaded there is reused. Nothing is saved.
        composable<MemberTransferSuccess> { entry ->
            val viewModel = entry.memberSearchViewModel(navController)
            val detailsEntry =
                remember(entry) {
                    navController.getBackStackEntry<DestinationHouseholdDetails>()
                }
            val detailsViewModel: DestinationHouseholdDetailsViewModel = hiltViewModel(detailsEntry)
            val member = viewModel.selectedMember
            val household = detailsViewModel.household
            if (member == null || household == null) {
                LaunchedEffect(Unit) { navController.popBackStack() }
            } else {
                MemberTransferSuccessScreen(
                    member = member,
                    household = household,
                    assignedSk = detailsViewModel.loggedInSkName(),
                    onDone = navController::finishMemberTransfer,
                    onBack = navController::popBackStack,
                )
            }
        }
    }
}

@Composable
private fun NavBackStackEntry.memberSearchViewModel(navController: NavController): TransferViewModel {
    val filtersEntry =
        remember(this) {
            navController.getBackStackEntry<MemberSearchFilters>()
        }
    return hiltViewModel(filtersEntry)
}
