package org.medtroniclabs.uhis.ui.transfer.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.data.offlinesync.model.HouseholdMemberWithTb
import org.medtroniclabs.uhis.db.response.HouseHoldEntityWithLastActivity
import org.medtroniclabs.uhis.ui.components.SpiceBottomActionBar
import org.medtroniclabs.uhis.ui.components.SpiceInfoBanner
import org.medtroniclabs.uhis.ui.components.SpiceScreenScaffold
import org.medtroniclabs.uhis.ui.components.SpiceScrollableColumn
import org.medtroniclabs.uhis.ui.components.SpiceSectionHeader
import org.medtroniclabs.uhis.ui.theme.SpiceTextStyles

private val householdDetailsTopBarContentPadding = PaddingValues(horizontal = 12.dp)
private val householdDetailsTopBarTitlePadding = PaddingValues(horizontal = 48.dp)
private val householdDetailsScreenContentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 30.dp)
private val householdDetailsCardContentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
private val householdDetailsBannerContentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
private val householdDetailsBannerIconModifier = Modifier.padding(top = 1.dp).size(16.dp)
private val householdDetailsButtonContentPadding = PaddingValues(horizontal = 30.dp, vertical = 10.dp)
private val householdDetailsButtonContainerPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
private val householdDetailsCardShape = RoundedCornerShape(16.dp)
private val householdDetailsButtonModifier =
    Modifier
        .fillMaxWidth()
        .padding(householdDetailsButtonContainerPadding)
        .heightIn(min = 48.dp)

/**
 * Read-only destination household and its current members, before Confirm Transfer.
 */
@Composable
fun DestinationHouseholdDetailsScreen(
    household: HouseHoldEntityWithLastActivity?,
    members: List<HouseholdMemberWithTb>,
    memberName: String,
    assignedSk: String,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
) {
    SpiceScreenScaffold(
        title = stringResource(R.string.household_details),
        onBack = onBack,
        topBarContentPadding = householdDetailsTopBarContentPadding,
        topBarTitlePadding = householdDetailsTopBarTitlePadding,
        bottomBar = {
            if (household != null) {
                SpiceBottomActionBar(
                    text = stringResource(R.string.transfer_confirm_transfer),
                    onClick = onConfirm,
                    buttonContentPadding = householdDetailsButtonContentPadding,
                    buttonModifier = householdDetailsButtonModifier,
                )
            }
        },
    ) {
        if (household != null) {
            SpiceScrollableColumn(contentPadding = householdDetailsScreenContentPadding) {
                DetailsCard {
                    HouseholdHeader(household)
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = colorResource(R.color.divider_color))
                    Spacer(modifier = Modifier.height(16.dp))
                    HouseholdDetailGrid(household, members, assignedSk)
                }
                Spacer(modifier = Modifier.height(16.dp))
                SpiceSectionHeader(text = stringResource(R.string.transfer_current_members))
                Spacer(modifier = Modifier.height(10.dp))
                DetailsCard {
                    members.forEachIndexed { index, member ->
                        MemberRow(member)
                        if (index < members.lastIndex) {
                            HorizontalDivider(color = colorResource(R.color.divider_color))
                        }
                    }
                    if (members.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    SpiceInfoBanner(
                        text = addedMemberBanner(memberName),
                        iconRes = R.drawable.ic_form_info,
                        contentPadding = householdDetailsBannerContentPadding,
                        iconModifier = householdDetailsBannerIconModifier,
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = householdDetailsCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(householdDetailsCardContentPadding), content = content)
    }
}

@Composable
private fun HouseholdHeader(household: HouseHoldEntityWithLastActivity) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initials(household.name),
                style =
                    SpiceTextStyles.CardTitle.copy(
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    ),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = household.name, style = SpiceTextStyles.CardTitle.copy(fontSize = 16.5.sp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = placeLine(household.subVillageName, household.householdNo.orEmpty()),
                style = SpiceTextStyles.CardRow,
            )
        }
    }
}

@Composable
private fun HouseholdDetailGrid(
    household: HouseHoldEntityWithLastActivity,
    members: List<HouseholdMemberWithTb>,
    assignedSk: String,
) {
    val skName =
        if (assignedSk.isBlank()) {
            ""
        } else {
            stringResource(R.string.transfer_sk_you, assignedSk)
        }
    val headName = members.firstOrNull { member -> member.isHouseholdHead }?.name.orEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        DetailRow(
            leftLabel = stringResource(R.string.household_head),
            leftValue = headName,
            rightLabel = stringResource(R.string.transfer_assigned_sk),
            rightValue = skName,
        )
        DetailRow(
            leftLabel = stringResource(R.string.transfer_assigned_ss),
            leftValue = household.shasthyaShebikaName,
            rightLabel = stringResource(R.string.transfer_total_members),
            rightValue = members.size.toString(),
        )
    }
}

@Composable
private fun DetailRow(
    leftLabel: String,
    leftValue: String,
    rightLabel: String,
    rightValue: String,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        DetailCell(label = leftLabel, value = leftValue, modifier = Modifier.weight(1f))
        DetailCell(label = rightLabel, value = rightValue, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun DetailCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = SpiceTextStyles.CardRow.copy(fontWeight = FontWeight.Medium),
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = SpiceTextStyles.CardTitle.copy(fontSize = 12.5.sp),
        )
    }
}

@Composable
private fun MemberRow(member: HouseholdMemberWithTb) {
    val name =
        if (member.isHouseholdHead) {
            stringResource(R.string.transfer_member_is_head, member.name)
        } else {
            member.name
        }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colorResource(R.color.bg_peer_notification_card)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initials(member.name),
                style = SpiceTextStyles.CardTitle.copy(fontSize = 12.sp, color = MaterialTheme.colorScheme.primary),
            )
        }
        Text(text = name, style = SpiceTextStyles.CardTitle.copy(fontSize = 13.sp))
    }
}

@Composable
private fun addedMemberBanner(memberName: String) =
    buildAnnotatedString {
        if (memberName.isNotBlank()) {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                append(memberName)
            }
            append(" ")
        }
        append(stringResource(R.string.transfer_member_will_be_added))
    }

private fun initials(name: String): String =
    name
        .split(" ")
        .mapNotNull { part -> part.firstOrNull()?.uppercase() }
        .take(2)
        .joinToString("")

private fun placeLine(
    village: String,
    number: String,
): String = listOf(village, number).filter { part -> part.isNotBlank() }.joinToString(" · ")
