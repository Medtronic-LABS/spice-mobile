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
import org.medtroniclabs.uhis.ui.transfer.screens.DestinationHouseholdDetailsScreen
import org.medtroniclabs.uhis.ui.transfer.screens.DestinationHouseholdListScreen
import org.medtroniclabs.uhis.ui.transfer.screens.MemberDetailsScreen
import org.medtroniclabs.uhis.ui.transfer.screens.MemberResultsScreen
import org.medtroniclabs.uhis.ui.transfer.screens.MemberSearchFiltersScreen
import org.medtroniclabs.uhis.ui.transfer.screens.TransferLandingScreen
import org.medtroniclabs.uhis.ui.transfer.viewmodel.TransferViewModel

/**
 * Transfer feature graph. New Transfer screens are registered here. Other features expose
 * their own `xxxGraph()` extension the same way, so the host never grows.
 *
 * Member search, results, member details, destination selection, and household details share one
 * [TransferViewModel] owned by the search filters destination, so the chosen member and household
 * stay available.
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
                    onTransfer = {
                        viewModel.clearDestinationFilters()
                        navController.navigateToDestinationHouseholds()
                    },
                    onBack = navController::popBackStack,
                )
            }
        }

        composable<DestinationHouseholdList> { entry ->
            val viewModel = entry.memberSearchViewModel(navController)
            DestinationHouseholdListScreen(
                viewModel = viewModel,
                onHouseholdSelected = { householdId ->
                    viewModel.selectDestination(householdId)
                    navController.navigateToDestinationHouseholdDetails()
                },
                onBack = navController::popBackStack,
            )
        }

        composable<DestinationHouseholdDetails> { entry ->
            val viewModel = entry.memberSearchViewModel(navController)
            if (viewModel.selectedDestination == null) {
                LaunchedEffect(Unit) { navController.popBackStack() }
            } else {
                DestinationHouseholdDetailsScreen(onBack = navController::popBackStack)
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
