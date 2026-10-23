package org.medtroniclabs.uhis.ui.transfer.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import org.medtroniclabs.uhis.ui.transfer.model.TransferMemberSample
import org.medtroniclabs.uhis.ui.transfer.screens.MemberDetailsScreen
import org.medtroniclabs.uhis.ui.transfer.screens.MemberSearchFiltersScreen
import org.medtroniclabs.uhis.ui.transfer.screens.TransferLandingScreen

/**
 * Transfer feature graph. New Transfer screens are registered here. Other features expose
 * their own `xxxGraph()` extension the same way, so the host never grows.
 *
 * Each screen owns its ViewModel, so the graph only wires navigation.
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
                onSearchSuccess = navController::navigateToMemberDetails,
            )
        }

        composable<MemberDetails> {
            MemberDetailsScreen(
                member = TransferMemberSample.shirinAktar,
                onTransfer = { },
                onBack = navController::popBackStack,
            )
        }
    }
}
