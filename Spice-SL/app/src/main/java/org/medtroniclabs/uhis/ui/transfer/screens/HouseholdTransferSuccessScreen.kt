package org.medtroniclabs.uhis.ui.transfer.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.ui.transfer.navigation.HouseholdTransferSuccessRoute

/**
 * Confirmation shown after a household transfer is accepted.
 */
@Composable
fun HouseholdTransferSuccessScreen(
    result: HouseholdTransferSuccessRoute,
    onDone: () -> Unit,
) {
    val memberLabel = pluralStringResource(R.plurals.transfer_member_count, result.memberCount, result.memberCount)
    TransferSuccessLayout(
        title = stringResource(R.string.transfer_household_transferred),
        message = stringResource(
            R.string.transfer_household_success_message,
            result.familyName,
            memberLabel,
            result.villageName,
        ),
        onDone = onDone,
    ) {
        TransferSummaryCard {
            TransferSummaryPair(
                leftLabel = stringResource(R.string.household),
                leftValue = result.familyName,
                rightLabel = stringResource(R.string.transfer_new_household_no),
                rightValue = result.newNumber,
            )
            TransferSummaryPair(
                leftLabel = stringResource(R.string.transfer_destination_village),
                leftValue = result.villageName,
            )
            TransferSummaryPair(
                leftLabel = stringResource(R.string.transfer_members_moved),
                leftValue = CommonUtils.formatCountForCurrentLocale(result.memberCount),
                rightLabel = stringResource(R.string.transfer_source_number, result.sourceNumber),
                rightValue = stringResource(R.string.transfer_vacant),
            )
        }
    }
}
