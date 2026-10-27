package org.medtroniclabs.uhis.ui.transfer.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.ui.transfer.viewmodel.MemberTransferHouseholdDetailsViewModel

/**
 * Destination household for a member transfer.
 * Loads [householdId] and shows that [memberName] will be added. Leaves the screen when the load fails.
 */
@Composable
fun MemberTransferHouseHoldDetailsScreen(
    viewModel: MemberTransferHouseholdDetailsViewModel,
    householdId: Long,
    memberName: String,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
) {
    HouseholdDetailsBody(
        householdId = householdId,
        loadFailed = viewModel.loadFailed,
        household = viewModel.household,
        members = viewModel.members,
        onLoad = viewModel::load,
        memberName = memberName,
        onConfirm = onConfirm,
        onBack = onBack,
        actionLabel = stringResource(R.string.transfer_confirm_transfer),
        showAddedMemberNote = true,
    )
}
