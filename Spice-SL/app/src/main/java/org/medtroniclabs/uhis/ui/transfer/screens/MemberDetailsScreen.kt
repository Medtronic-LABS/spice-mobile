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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.ui.components.SpiceBottomActionBar
import org.medtroniclabs.uhis.ui.components.SpiceScreenScaffold
import org.medtroniclabs.uhis.ui.components.SpiceScrollableColumn
import org.medtroniclabs.uhis.ui.components.SpiceSectionHeader
import org.medtroniclabs.uhis.ui.theme.SpiceTextStyles
import org.medtroniclabs.uhis.ui.transfer.model.TransferMember
import org.medtroniclabs.uhis.ui.transfer.model.TransferService

@Composable
fun MemberDetailsScreen(
    member: TransferMember,
    onTransfer: () -> Unit,
    onBack: () -> Unit,
) {
    SpiceScreenScaffold(
        title = stringResource(R.string.transfer_member_details),
        onBack = onBack,
        topBarContentPadding = detailsTopBarContentPadding,
        topBarTitlePadding = detailsTopBarTitlePadding,
        bottomBar = {
            SpiceBottomActionBar(
                text = stringResource(R.string.transfer),
                onClick = onTransfer,
                buttonContentPadding = detailsButtonContentPadding,
                buttonModifier = detailsButtonModifier,
            )
        },
    ) {
        SpiceScrollableColumn(contentPadding = detailsScreenContentPadding) {
            DetailsCard {
                MemberHeader(member)
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = colorResource(R.color.divider_color))
                Spacer(modifier = Modifier.height(16.dp))
                MemberDetailGrid(member)
            }
            Spacer(modifier = Modifier.height(16.dp))
            SpiceSectionHeader(text = stringResource(R.string.transfer_services_summary))
            Spacer(modifier = Modifier.height(10.dp))
            DetailsCard {
                member.services.forEachIndexed { index, service ->
                    ServiceRow(service)
                    if (index < member.services.lastIndex) {
                        HorizontalDivider(color = colorResource(R.color.divider_color))
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = DetailsCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(detailsCardContentPadding), content = content)
    }
}

@Composable
private fun MemberHeader(member: TransferMember) {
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
                text = initials(member.name),
                style =
                    SpiceTextStyles.CardTitle.copy(
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    ),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = member.name, style = SpiceTextStyles.CardTitle.copy(fontSize = 16.5.sp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.transfer_member_subtitle, member.gender, member.age, member.village),
                style = SpiceTextStyles.CardRow,
            )
            if (member.isExternal || member.isHouseholdHead) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (member.isExternal) {
                        DetailBadge(
                            text = stringResource(R.string.transfer_external_member_badge),
                            background = colorResource(R.color.epi_upcoming_secondary),
                            contentColor = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    if (member.isHouseholdHead) {
                        DetailBadge(
                            text = stringResource(R.string.transfer_household_head_badge),
                            background = colorResource(R.color.bg_peer_notification_card),
                            contentColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberDetailGrid(member: TransferMember) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        DetailRow(
            leftLabel = stringResource(R.string.transfer_mobile_number),
            leftValue = member.mobile,
            rightLabel = stringResource(R.string.transfer_nid),
            rightValue = member.nid,
        )
        DetailRow(
            leftLabel = stringResource(R.string.transfer_household_head),
            leftValue = member.householdHead,
            rightLabel = stringResource(R.string.transfer_registration_date),
            rightValue = member.registrationDate,
        )
        DetailRow(
            leftLabel = stringResource(R.string.transfer_current_village),
            leftValue = member.village,
            rightLabel = stringResource(R.string.transfer_current_sk),
            rightValue = member.sk,
        )
        DetailRow(
            leftLabel = stringResource(R.string.transfer_current_ss),
            leftValue = member.ss,
            rightLabel = stringResource(R.string.transfer_total_in_household),
            rightValue = member.totalInHousehold.toString(),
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
private fun DetailBadge(
    text: String,
    background: Color,
    contentColor: Color,
) {
    Text(
        text = text,
        style = SpiceTextStyles.CardTitle.copy(fontSize = 9.5.sp, color = contentColor),
        modifier =
            Modifier
                .clip(DetailsBadgeShape)
                .background(background)
                .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
private fun ServiceRow(service: TransferService) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = service.name, style = SpiceTextStyles.CardTitle.copy(fontSize = 12.sp))
            Text(text = service.date, style = SpiceTextStyles.CardRow.copy(fontSize = 10.5.sp))
        }
        DetailBadge(
            text = service.status,
            background = colorResource(R.color.epi_vaccinated_secondary),
            contentColor = colorResource(R.color.secondary_green_color),
        )
    }
}

private fun initials(name: String): String =
    name
        .split(" ")
        .mapNotNull { part -> part.firstOrNull()?.uppercase() }
        .take(2)
        .joinToString("")

private val DetailsCardShape = RoundedCornerShape(16.dp)
private val DetailsBadgeShape = RoundedCornerShape(7.dp)
private val detailsCardContentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
private val detailsTopBarContentPadding = PaddingValues(horizontal = 12.dp)
private val detailsTopBarTitlePadding = PaddingValues(horizontal = 48.dp)
private val detailsScreenContentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 30.dp)
private val detailsButtonContentPadding = PaddingValues(horizontal = 30.dp, vertical = 10.dp)
private val detailsButtonContainerPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
private val detailsButtonModifier =
    Modifier
        .fillMaxWidth()
        .padding(detailsButtonContainerPadding)
        .heightIn(min = 48.dp)
