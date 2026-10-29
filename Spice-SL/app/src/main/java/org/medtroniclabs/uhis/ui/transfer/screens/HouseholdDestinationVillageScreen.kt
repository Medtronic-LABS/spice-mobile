package org.medtroniclabs.uhis.ui.transfer.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.ImmutableList
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.ui.components.SpiceBottomActionBar
import org.medtroniclabs.uhis.ui.components.SpiceClickableCard
import org.medtroniclabs.uhis.ui.components.SpiceInfoBanner
import org.medtroniclabs.uhis.ui.components.SpiceScreenScaffold
import org.medtroniclabs.uhis.ui.components.SpiceSectionHeader
import org.medtroniclabs.uhis.ui.components.SpiceStepProgressIndicator
import org.medtroniclabs.uhis.ui.theme.SpiceTextStyles
import org.medtroniclabs.uhis.ui.transfer.model.DestinationVillageOption
import org.medtroniclabs.uhis.ui.transfer.model.HouseholdTransferOutcome
import org.medtroniclabs.uhis.ui.transfer.viewmodel.HouseholdDestinationVillageViewModel

private val destinationTopBarContentPadding = PaddingValues(horizontal = 12.dp)
private val destinationTopBarTitlePadding = PaddingValues(horizontal = 48.dp)
private val destinationScreenContentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 30.dp)
private val destinationBannerContentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
private val destinationButtonContentPadding = PaddingValues(horizontal = 30.dp, vertical = 10.dp)
private val destinationButtonContainerPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
private val destinationButtonModifier =
    Modifier
        .fillMaxWidth()
        .padding(destinationButtonContainerPadding)
        .heightIn(min = 48.dp)

/**
 * Catchment villages the household can move to. Continue stays disabled until a village is selected.
 * Loads [householdId] and leaves the screen when that load fails.
 */
@Composable
fun HouseholdDestinationVillageScreen(
    viewModel: HouseholdDestinationVillageViewModel,
    householdId: Long,
    onConfirmed: (HouseholdTransferOutcome) -> Unit,
    onBack: () -> Unit,
) {
    val loadFailed by viewModel.loadFailed.collectAsStateWithLifecycle()
    val household by viewModel.household.collectAsStateWithLifecycle()
    val selected by viewModel.selectedDestination.collectAsStateWithLifecycle()
    val villages by viewModel.destinationVillages.collectAsStateWithLifecycle()
    var showConfirm by remember { mutableStateOf(false) }
    LaunchedEffect(householdId) { viewModel.load(householdId) }
    if (loadFailed) {
        LaunchedEffect(Unit) { onBack() }
    } else {
        HouseholdDestinationContent(
            villages = villages,
            selectedId = selected?.id,
            canContinue = selected != null,
            onVillageSelected = viewModel::selectDestination,
            onContinue = { showConfirm = true },
            onBack = onBack,
        )
        val shownHousehold = household
        val shownVillage = selected
        if (showConfirm && shownHousehold != null && shownVillage != null) {
            HouseholdConfirmSheet(
                memberCount = shownHousehold.totalRegisteredMembers,
                familyName = shownHousehold.name,
                villageName = shownVillage.name,
                onConfirm = {
                    showConfirm = false
                    val result = viewModel.confirmTransfer()
                    if (result != null) {
                        onConfirmed(result)
                    }
                },
                onDismiss = { showConfirm = false },
            )
        }
    }
}

@Composable
private fun HouseholdDestinationContent(
    villages: ImmutableList<DestinationVillageOption>,
    selectedId: Long?,
    canContinue: Boolean,
    onVillageSelected: (DestinationVillageOption) -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit,
) {
    SpiceScreenScaffold(
        title = stringResource(R.string.transfer_select_destination),
        onBack = onBack,
        topBarContentPadding = destinationTopBarContentPadding,
        topBarTitlePadding = destinationTopBarTitlePadding,
        bottomBar = {
            SpiceBottomActionBar(
                text = stringResource(R.string.transfer_continue),
                onClick = onContinue,
                enabled = canContinue,
                buttonContentPadding = destinationButtonContentPadding,
                buttonModifier = destinationButtonModifier,
            )
        },
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(destinationScreenContentPadding)) {
            SpiceStepProgressIndicator(totalSteps = HOUSEHOLD_FLOW_STEPS, currentStep = 4)
            Spacer(modifier = Modifier.height(20.dp))
            SpiceInfoBanner(
                text = stringResource(R.string.transfer_destination_banner),
                iconRes = R.drawable.ic_form_info,
                contentPadding = destinationBannerContentPadding,
            )
            Spacer(modifier = Modifier.height(16.dp))
            SpiceSectionHeader(text = stringResource(R.string.transfer_destination_villages))
            Spacer(modifier = Modifier.height(10.dp))
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(villages, key = { it.id }) { village ->
                    VillageCard(
                        village = village,
                        selected = village.id == selectedId,
                        onClick = { onVillageSelected(village) },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun VillageCard(
    village: DestinationVillageOption,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    SpiceClickableCard(
        onClick = onClick,
        modifier = if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = village.villageName, style = SpiceTextStyles.CardTitle)
            Text(
                text = stringResource(R.string.transfer_sub_village_prefix, village.name),
                style = SpiceTextStyles.CardRow,
            )
            Text(
                text = stringResource(
                    R.string.transfer_ss_prefix,
                    village.ssName ?: stringResource(R.string.transfer_sk_not_assigned),
                ),
                style = SpiceTextStyles.CardRow,
            )
            Text(
                text = stringResource(
                    R.string.transfer_existing_households,
                    CommonUtils.formatCountForCurrentLocale(village.householdCount),
                ),
                style = SpiceTextStyles.CardRow,
            )
        }
    }
}

/**
 * Bottom sheet that confirms the whole household is moving to the chosen village.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HouseholdConfirmSheet(
    memberCount: Int,
    familyName: String,
    villageName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val countLabel = pluralStringResource(R.plurals.transfer_member_count, memberCount, memberCount)
    val message = buildAnnotatedString {
        append(stringResource(R.string.transfer_household_confirm_lead))
        append(" ")
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(countLabel) }
        append(" (")
        append(familyName)
        append(") ")
        append(stringResource(R.string.transfer_household_confirm_to))
        append(" ")
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(villageName) }
        append("? ")
        append(stringResource(R.string.transfer_household_confirm_warning))
    }
    val buttonShape = RoundedCornerShape(10.dp)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colorResource(R.color.white),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, top = 24.dp, end = 20.dp, bottom = 26.dp),
        ) {
            DangerMark()
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.transfer_household_confirm_title),
                color = colorResource(R.color.counselling_row_title),
                style = SpiceTextStyles.CardTitle.copy(fontSize = 15.5.sp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                color = colorResource(R.color.blue_gray),
                style = SpiceTextStyles.CardRow.copy(fontSize = 12.5.sp, lineHeight = 20.sp),
            )
            Spacer(modifier = Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = buttonShape,
                    border = BorderStroke(1.5.dp, colorResource(R.color.border_gray)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colorResource(R.color.white),
                        contentColor = colorResource(R.color.blue_gray),
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        style = SpiceTextStyles.Button.copy(fontSize = 13.5.sp),
                    )
                }
                Button(
                    onClick = onConfirm,
                    shape = buttonShape,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorResource(R.color.notification_red),
                        contentColor = colorResource(R.color.white),
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.confirm),
                        style = SpiceTextStyles.Button.copy(fontSize = 13.5.sp),
                    )
                }
            }
        }
    }
}

/**
 * Red circle with an exclamation mark, shown at the top of the confirm sheet.
 */
@Composable
private fun DangerMark() {
    val red = colorResource(R.color.notification_red)
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(colorResource(R.color.epi_missed_secondary)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val scale = size.minDimension / 24f
            val stroke = Stroke(width = 2f * scale, cap = StrokeCap.Round)
            drawCircle(color = red, radius = 9f * scale, style = stroke)
            drawLine(
                color = red,
                start = Offset(12f * scale, 8f * scale),
                end = Offset(12f * scale, 13f * scale),
                strokeWidth = 2f * scale,
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = red,
                radius = 1.15f * scale,
                center = Offset(12f * scale, 16.5f * scale),
            )
        }
    }
}
