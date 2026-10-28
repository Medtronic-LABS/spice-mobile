package org.medtroniclabs.uhis.ui.transfer.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.db.response.HouseHoldEntityWithLastActivity
import org.medtroniclabs.uhis.ui.components.SpiceInfoBanner
import org.medtroniclabs.uhis.ui.transfer.model.TransferMember

private val successBannerContentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
private val successBannerIconModifier = Modifier.padding(top = 1.dp).size(16.dp)

/**
 * Confirmation shown after a member transfer is accepted.
 * Same check, title, and summary card as the household success screen.
 */
@Composable
fun MemberTransferSuccessScreen(
    member: TransferMember,
    household: HouseHoldEntityWithLastActivity,
    onDone: () -> Unit,
) {
    val skAndSs = household.shasthyaShebikaName
    TransferSuccessLayout(
        title = stringResource(R.string.transfer_successful),
        message = stringResource(
            R.string.transfer_member_success_message,
            member.name,
            household.name,
            household.subVillageName,
        ),
        onDone = onDone,
    ) {
        TransferSummaryCard {
            TransferSummaryPair(
                leftLabel = stringResource(R.string.transfer_member_label),
                leftValue = member.name,
                rightLabel = stringResource(R.string.transfer_new_household),
                rightValue = household.name,
            )
            TransferSummaryPair(
                leftLabel = stringResource(R.string.transfer_new_sk_ss),
                leftValue = skAndSs,
                rightLabel = stringResource(R.string.transfer_destination_village),
                rightValue = household.subVillageName,
            )
            if (member.totalInHousehold <= 1) {
                SpiceInfoBanner(
                    text = archivedNote(member.name),
                    iconRes = R.drawable.ic_archive_household,
                    contentPadding = successBannerContentPadding,
                    iconModifier = successBannerIconModifier,
                    iconTint = Color.Unspecified,
                )
            }
        }
    }
}

@Composable
private fun archivedNote(memberName: String) =
    buildAnnotatedString {
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append(memberName)
        }
        append(" ")
        append(stringResource(R.string.transfer_last_member_archived))
    }
