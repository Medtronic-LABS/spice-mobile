package org.medtroniclabs.uhis.ui.transfer.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.ImmutableList
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.ui.components.SpiceBottomActionBar
import org.medtroniclabs.uhis.ui.components.SpiceDropdownField
import org.medtroniclabs.uhis.ui.components.SpiceScreenScaffold
import org.medtroniclabs.uhis.ui.components.SpiceScrollableColumn
import org.medtroniclabs.uhis.ui.components.SpiceSectionHeader
import org.medtroniclabs.uhis.ui.theme.SpiceTextStyles
import org.medtroniclabs.uhis.ui.transfer.model.TransferMember
import org.medtroniclabs.uhis.ui.transfer.model.TransferService

/**
 * Member chosen for a member transfer.
 * Transfer checks a sole member first and warns that the household will be archived.
 * Otherwise, a household head with others remaining must pick a new head before Select Destination.
 * Neither sheet writes to the database.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberTransferMemberDetailsScreen(
    member: TransferMember,
    replacementCandidates: ImmutableList<String>,
    needsHeadReassignment: Boolean,
    onTransfer: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var showArchiveSheet by remember { mutableStateOf(false) }
    var showReassignSheet by remember { mutableStateOf(false) }
    var selectedNewHead by remember { mutableStateOf<String?>(null) }
    val archiveSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val reassignSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    SpiceScreenScaffold(
        title = stringResource(R.string.transfer_member_details),
        onBack = onBack,
        topBarContentPadding = detailsTopBarContentPadding,
        topBarTitlePadding = detailsTopBarTitlePadding,
        bottomBar = {
            SpiceBottomActionBar(
                text = stringResource(R.string.transfer),
                onClick = {
                    when {
                        member.totalInHousehold <= 1 -> {
                            showArchiveSheet = true
                        }

                        needsHeadReassignment -> {
                            selectedNewHead = null
                            showReassignSheet = true
                        }

                        else -> {
                            onTransfer()
                        }
                    }
                },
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
    if (showArchiveSheet) {
        ModalBottomSheet(
            onDismissRequest = { showArchiveSheet = false },
            sheetState = archiveSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            ArchiveWarningSheet(
                memberName = member.name,
                householdName = member.householdName,
                onCancel = { showArchiveSheet = false },
                onContinue = {
                    showArchiveSheet = false
                    onTransfer()
                },
            )
        }
    }
    // Bottom sheet shown only when Transfer is tapped for a household head with other members left.
    if (showReassignSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showReassignSheet = false
                selectedNewHead = null
            },
            sheetState = reassignSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            HeadReassignmentSheet(
                memberName = member.name,
                candidates = replacementCandidates,
                selectedNewHead = selectedNewHead,
                onSelected = { name -> selectedNewHead = name },
                onCancel = {
                    showReassignSheet = false
                    selectedNewHead = null
                },
                onContinue = {
                    val newHead = selectedNewHead ?: return@HeadReassignmentSheet
                    Toast
                        .makeText(
                            context,
                            context.getString(R.string.transfer_head_reassign_success, newHead),
                            Toast.LENGTH_SHORT,
                        ).show()
                    showReassignSheet = false
                    onTransfer()
                },
            )
        }
    }
}

/**
 * Warns that transferring the only member archives the source household.
 * Cancel stays on Member Details. Archive and Continue opens Select Destination
 * and does not archive anything yet.
 */
@Composable
private fun ArchiveWarningSheet(
    memberName: String,
    householdName: String,
    onCancel: () -> Unit,
    onContinue: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colorResource(R.color.Background_Color1)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_archive_household),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.transfer_archive_title),
            style = SpiceTextStyles.CardTitle.copy(fontSize = 16.sp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = archiveWarningMessage(memberName, householdName),
            style = SpiceTextStyles.CardRow.copy(fontSize = 13.sp, lineHeight = 20.sp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.transfer_archive_on_confirm),
            style = SpiceTextStyles.CardRow.copy(fontSize = 13.sp, lineHeight = 20.sp),
        )
        Spacer(modifier = Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = onCancel,
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .border(1.dp, MaterialTheme.colorScheme.primary, DetailsActionButtonShape),
                shape = DetailsActionButtonShape,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                contentPadding = detailsButtonContentPadding,
            ) {
                Text(text = stringResource(R.string.cancel), style = SpiceTextStyles.Button)
            }
            Button(
                onClick = onContinue,
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                shape = DetailsActionButtonShape,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
            ) {
                Text(
                    text = stringResource(R.string.transfer_archive_and_continue),
                    style = SpiceTextStyles.Button,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun archiveWarningMessage(
    memberName: String,
    householdName: String,
) = buildAnnotatedString {
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
        append(memberName)
    }
    append(" ")
    append(stringResource(R.string.transfer_archive_only_member_mid))
    append(" ")
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
        append(householdName)
    }
    append(stringResource(R.string.transfer_archive_only_member_end))
}

/**
 * Asks the user to pick a new household head before Select Destination.
 * Continue stays disabled until [selectedNewHead] is set. Does not write to the database.
 */
@Composable
private fun HeadReassignmentSheet(
    memberName: String,
    candidates: ImmutableList<String>,
    selectedNewHead: String?,
    onSelected: (String) -> Unit,
    onCancel: () -> Unit,
    onContinue: () -> Unit,
) {
    val placeholder = stringResource(R.string.transfer_select_member)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_warning),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(36.dp),
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.transfer_head_reassign_title),
            style = SpiceTextStyles.CardTitle.copy(fontSize = 16.sp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.transfer_head_reassign_message, memberName),
            style = SpiceTextStyles.CardRow.copy(fontSize = 13.sp),
        )
        Spacer(modifier = Modifier.height(18.dp))
        SpiceDropdownField(
            label = stringResource(R.string.transfer_new_household_head),
            placeholder = placeholder,
            selected = selectedNewHead,
            options = candidates,
            onSelected = onSelected,
            contentPadding = detailsDropdownContentPadding,
            required = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = onCancel,
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .border(1.dp, MaterialTheme.colorScheme.primary, DetailsActionButtonShape),
                shape = DetailsActionButtonShape,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                contentPadding = detailsButtonContentPadding,
            ) {
                Text(text = stringResource(R.string.cancel), style = SpiceTextStyles.Button)
            }
            Button(
                onClick = onContinue,
                enabled = selectedNewHead != null,
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                shape = DetailsActionButtonShape,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = colorResource(R.color.button_disabled),
                    ),
                contentPadding = detailsButtonContentPadding,
            ) {
                Text(text = stringResource(R.string.transfer_reassign_continue), style = SpiceTextStyles.Button)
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
                            text = stringResource(R.string.external_member),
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
            leftLabel = stringResource(R.string.mobile_number),
            leftValue = member.mobile,
            rightLabel = stringResource(R.string.transfer_nid),
            rightValue = member.nid,
        )
        DetailRow(
            leftLabel = stringResource(R.string.household_head),
            leftValue = member.householdHead,
            rightLabel = stringResource(R.string.registration_date),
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
private val DetailsActionButtonShape = RoundedCornerShape(4.dp)
private val detailsCardContentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
private val detailsDropdownContentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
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
