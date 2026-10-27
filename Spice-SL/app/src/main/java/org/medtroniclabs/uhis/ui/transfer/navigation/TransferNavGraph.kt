package org.medtroniclabs.uhis.ui.transfer.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute
import org.medtroniclabs.uhis.ui.household.viewmodel.HouseholdListViewModel
import org.medtroniclabs.uhis.ui.transfer.model.TransferMemberCatalog
import org.medtroniclabs.uhis.ui.transfer.screens.DestinationHouseholdListScreen
import org.medtroniclabs.uhis.ui.transfer.screens.HouseholdDestinationVillageScreen
import org.medtroniclabs.uhis.ui.transfer.screens.HouseholdResultsScreen
import org.medtroniclabs.uhis.ui.transfer.screens.HouseholdTransferDetailsScreen
import org.medtroniclabs.uhis.ui.transfer.screens.HouseholdTransferSuccessScreen
import org.medtroniclabs.uhis.ui.transfer.screens.MemberResultsScreen
import org.medtroniclabs.uhis.ui.transfer.screens.MemberTransferHouseHoldDetailsScreen
import org.medtroniclabs.uhis.ui.transfer.screens.MemberTransferMemberDetailsScreen
import org.medtroniclabs.uhis.ui.transfer.screens.MemberTransferSuccessScreen
import org.medtroniclabs.uhis.ui.transfer.screens.TransferLandingScreen
import org.medtroniclabs.uhis.ui.transfer.screens.TransferSearchFiltersScreen
import org.medtroniclabs.uhis.ui.transfer.screens.TransferSearchKind
import org.medtroniclabs.uhis.ui.transfer.viewmodel.HouseholdResultsViewModel
import org.medtroniclabs.uhis.ui.transfer.viewmodel.HouseholdTransferHouseholdDetailsViewModel
import org.medtroniclabs.uhis.ui.transfer.viewmodel.MemberResultsViewModel
import org.medtroniclabs.uhis.ui.transfer.viewmodel.MemberTransferHouseholdDetailsViewModel
import org.medtroniclabs.uhis.ui.transfer.viewmodel.MemberTransferMemberDetailsViewModel
import org.medtroniclabs.uhis.ui.transfer.viewmodel.TransferSearchFiltersViewModel

/**
 * Transfer feature graph. New Transfer screens are registered here. Other features expose
 * their own `xxxGraph()` extension the same way, so the host never grows.
 *
 * Member and household search both open [TransferSearchFiltersScreen]. The route decides which
 * flow it is, so gender and age stay on member search only. A later screen reads the previous
 * screen's view model while that screen stays on the back stack. Household details and the
 * destination village receive the household id carried on the route and load it themselves.
 *
 * Select Destination uses the existing [HouseholdListViewModel]. That already loads every SS
 * for the logged-in user, loads sub-villages only after an SS is chosen, and reads households
 * with [org.medtroniclabs.uhis.repo.HouseHoldRepository.getFilteredHouseholdsLiveData]. The
 * village list stays empty until an SS is selected, and clearing the SS clears the village.
 *
 * The tapped household id is passed on the [MemberTransferHouseholdDetails] route. The details
 * screen loads that household through [MemberTransferHouseholdDetailsViewModel]. Confirm does not
 * save the transfer. The success screen reads the household already loaded by that details
 * view model, which is still on the back stack.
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
                onHouseholdTransfer = { runWhenOnline { navController.navigateToHouseholdSearchFilters() } },
                onBack = onFinish,
            )
        }

        composable<MemberSearchFilters> {
            TransferSearchFiltersScreen(
                kind = TransferSearchKind.MEMBER,
                onBack = navController::popBackStack,
                onSearchSuccess = navController::navigateToMemberResults,
            )
        }

        composable<MemberResults> { entry ->
            val filtersViewModel = entry.backStackViewModel<MemberSearchFilters, TransferSearchFiltersViewModel>(navController)
            val memberResults by filtersViewModel.memberResults.collectAsStateWithLifecycle()
            MemberResultsScreen(
                viewModel = hiltViewModel(),
                members = memberResults,
                onMemberSelected = navController::navigateToMemberTransferMemberDetails,
                onBack = navController::popBackStack,
            )
        }

        composable<MemberTransferMemberDetails> { entry ->
            val resultsViewModel = entry.backStackViewModel<MemberResults, MemberResultsViewModel>(navController)
            val viewModel = hiltViewModel<MemberTransferMemberDetailsViewModel>()
            val selected by resultsViewModel.selectedMember.collectAsStateWithLifecycle()
            val selectedMember = selected
            if (selectedMember == null) {
                LaunchedEffect(Unit) { navController.popBackStack() }
            } else {
                LaunchedEffect(selectedMember) { viewModel.show(selectedMember) }
                MemberTransferMemberDetailsScreen(
                    member = selectedMember,
                    replacementCandidates =
                        TransferMemberCatalog
                            .remainingHouseholdMembers(selectedMember)
                            .map { other -> other.name },
                    needsHeadReassignment = selectedMember.isHouseholdHead && selectedMember.totalInHousehold > 1,
                    onTransfer = navController::navigateToDestinationHouseholds,
                    onBack = navController::popBackStack,
                )
            }
        }

        composable<DestinationHouseholdList> {
            DestinationHouseholdListScreen(
                viewModel = hiltViewModel<HouseholdListViewModel>(),
                onHouseholdSelected = navController::navigateToMemberTransferHouseholdDetails,
                onBack = navController::popBackStack,
            )
        }

        composable<MemberTransferHouseholdDetails> { entry ->
            val memberViewModel = entry.backStackViewModel<MemberTransferMemberDetails, MemberTransferMemberDetailsViewModel>(navController)
            val member by memberViewModel.member.collectAsStateWithLifecycle()
            MemberTransferHouseHoldDetailsScreen(
                viewModel = hiltViewModel<MemberTransferHouseholdDetailsViewModel>(),
                householdId = entry.toRoute<MemberTransferHouseholdDetails>().householdId,
                memberName = member?.name.orEmpty(),
                onConfirm = navController::navigateToMemberTransferSuccess,
                onBack = navController::popBackStack,
            )
        }

        // Details stays under this screen, so the household loaded there is reused. Nothing is saved.
        composable<MemberTransferSuccess> { entry ->
            val memberViewModel = entry.backStackViewModel<MemberTransferMemberDetails, MemberTransferMemberDetailsViewModel>(navController)
            val detailsViewModel = entry.backStackViewModel<MemberTransferHouseholdDetails, MemberTransferHouseholdDetailsViewModel>(navController)
            val member by memberViewModel.member.collectAsStateWithLifecycle()
            val household by detailsViewModel.household.collectAsStateWithLifecycle()
            val shownMember = member
            val shownHousehold = household
            if (shownMember == null || shownHousehold == null) {
                LaunchedEffect(Unit) { navController.popBackStack() }
            } else {
                MemberTransferSuccessScreen(
                    member = shownMember,
                    household = shownHousehold,
                    onDone = navController::finishMemberTransfer,
                )
            }
        }

        composable<HouseholdSearchFilters> {
            TransferSearchFiltersScreen(
                kind = TransferSearchKind.HOUSEHOLD,
                onBack = navController::popBackStack,
                onSearchSuccess = navController::navigateToHouseholdResults,
            )
        }

        composable<HouseholdResults> {
            val viewModel = hiltViewModel<HouseholdResultsViewModel>()
            HouseholdResultsScreen(
                viewModel = viewModel,
                onHouseholdSelected = { household ->
                    navController.navigateToHouseholdTransferHouseholdDetails(household.id)
                },
                onBack = navController::popBackStack,
            )
        }

        composable<HouseholdTransferHouseholdDetails> { entry ->
            val householdId = entry.toRoute<HouseholdTransferHouseholdDetails>().householdId
            HouseholdTransferDetailsScreen(
                viewModel = hiltViewModel<HouseholdTransferHouseholdDetailsViewModel>(),
                householdId = householdId,
                onConfirm = { navController.navigateToHouseholdDestinationVillage(householdId) },
                onBack = navController::popBackStack,
            )
        }

        composable<HouseholdDestinationVillage> { entry ->
            val householdId = entry.toRoute<HouseholdDestinationVillage>().householdId
            HouseholdDestinationVillageScreen(
                viewModel = hiltViewModel(),
                householdId = householdId,
                onConfirmed = navController::navigateToHouseholdTransferSuccess,
                onBack = navController::popBackStack,
            )
        }

        composable<HouseholdTransferSuccessRoute> { entry ->
            HouseholdTransferSuccessScreen(
                result = entry.toRoute(),
                onDone = onFinish,
            )
        }
    }
}

@Composable
private inline fun <reified T : Any, reified VM : ViewModel> NavBackStackEntry.backStackViewModel(navController: NavController): VM {
    val owner =
        remember(this) {
            navController.getBackStackEntry<T>()
        }
    return hiltViewModel(owner)
}
