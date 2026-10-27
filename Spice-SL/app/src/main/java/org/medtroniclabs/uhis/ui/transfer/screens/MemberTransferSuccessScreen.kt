package org.medtroniclabs.uhis.ui.transfer.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.db.response.HouseHoldEntityWithLastActivity
import org.medtroniclabs.uhis.ui.components.SpiceBottomActionBar
import org.medtroniclabs.uhis.ui.components.SpiceInfoBanner
import org.medtroniclabs.uhis.ui.components.SpiceScreenScaffold
import org.medtroniclabs.uhis.ui.components.SpiceScrollableColumn
import org.medtroniclabs.uhis.ui.theme.SpiceTextStyles
import org.medtroniclabs.uhis.ui.transfer.model.TransferMember

/**
 * Shown after Confirm Transfer. Uses the member already chosen and the destination household.
 */
@Composable
fun MemberTransferSuccessScreen(
    member: TransferMember,
    household: HouseHoldEntityWithLastActivity,
    assignedSk: String,
    onDone: () -> Unit,
    onBack: () -> Unit,
) {
    val skName =
        if (assignedSk.isBlank()) {
            ""
        } else {
            stringResource(R.string.transfer_sk_you, assignedSk)
        }
    val skAndSs =
        listOf(skName, household.shasthyaShebikaName)
            .filter { value -> value.isNotBlank() }
            .joinToString(" / ")
    SpiceScreenScaffold(
        title = stringResource(R.string.transfer_successful),
        onBack = onBack,
        topBarContentPadding = successTopBarContentPadding,
        topBarTitlePadding = successTopBarTitlePadding,
        bottomBar = {
            SpiceBottomActionBar(
                text = stringResource(R.string.done),
                onClick = onDone,
                buttonContentPadding = successButtonContentPadding,
                buttonModifier = successButtonModifier,
            )
        },
    ) {
        SpiceScrollableColumn(contentPadding = successScreenContentPadding) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_checked),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(90.dp),
                )
                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text =
                        stringResource(
                            R.string.transfer_member_success_message,
                            member.name,
                            household.name,
                            household.subVillageName,
                        ),
                    style = SpiceTextStyles.CardRow.copy(fontSize = 13.sp),
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            SuccessCard {
                SuccessRow(
                    leftLabel = stringResource(R.string.transfer_member_label),
                    leftValue = member.name,
                    rightLabel = stringResource(R.string.transfer_new_household),
                    rightValue = household.name,
                )
                Spacer(modifier = Modifier.height(14.dp))
                SuccessRow(
                    leftLabel = stringResource(R.string.transfer_new_sk_ss),
                    leftValue = skAndSs,
                    rightLabel = stringResource(R.string.transfer_destination_village),
                    rightValue = household.subVillageName,
                )
                if (member.totalInHousehold <= 1) {
                    Spacer(modifier = Modifier.height(14.dp))
                    SpiceInfoBanner(
                        text = archivedNote(member.name),
                        iconRes = R.drawable.ic_form_info,
                        contentPadding = successBannerContentPadding,
                        iconModifier = successBannerIconModifier,
                    )
                }
            }
        }
    }
}

@Composable
private fun SuccessCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = SuccessCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(successCardContentPadding), content = content)
    }
}

@Composable
private fun SuccessRow(
    leftLabel: String,
    leftValue: String,
    rightLabel: String,
    rightValue: String,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SuccessCell(label = leftLabel, value = leftValue, modifier = Modifier.weight(1f))
        SuccessCell(label = rightLabel, value = rightValue, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun SuccessCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(text = label, style = SpiceTextStyles.CardRow.copy(fontWeight = FontWeight.Medium))
        Spacer(modifier = Modifier.height(3.dp))
        Text(text = value, style = SpiceTextStyles.CardTitle.copy(fontSize = 12.5.sp))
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

private val SuccessCardShape = RoundedCornerShape(16.dp)
private val successCardContentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
private val successBannerContentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
private val successBannerIconModifier = Modifier.padding(top = 1.dp).size(16.dp)
private val successTopBarContentPadding = PaddingValues(horizontal = 12.dp)
private val successTopBarTitlePadding = PaddingValues(horizontal = 48.dp)
private val successScreenContentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 30.dp)
private val successButtonContentPadding = PaddingValues(horizontal = 30.dp, vertical = 10.dp)
private val successButtonContainerPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
private val successButtonModifier =
    Modifier
        .fillMaxWidth()
        .padding(successButtonContainerPadding)
        .heightIn(min = 48.dp)
