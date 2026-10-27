package org.medtroniclabs.uhis.ui.transfer.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.ui.transfer.viewmodel.HouseholdTransferHouseholdDetailsViewModel

/**
 * Household being transferred.
 * Loads [householdId] and continues to the destination village. Leaves the screen when the load fails.
 */
@Composable
fun HouseholdTransferDetailsScreen(
    viewModel: HouseholdTransferHouseholdDetailsViewModel,
    householdId: Long,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
) {
    HouseholdDetailsBody(
        householdId = householdId,
        loadFailed = viewModel.loadFailed,
        household = viewModel.household,
        members = viewModel.members,
        onLoad = viewModel::load,
        memberName = "",
        onConfirm = onConfirm,
        onBack = onBack,
        actionLabel = stringResource(R.string.transfer),
        showAddedMemberNote = false,
    )
}
