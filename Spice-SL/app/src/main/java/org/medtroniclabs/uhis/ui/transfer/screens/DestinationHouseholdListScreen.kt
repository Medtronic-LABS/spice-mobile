package org.medtroniclabs.uhis.ui.transfer.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.ui.components.SpiceClickableCard
import org.medtroniclabs.uhis.ui.components.SpiceDropdownField
import org.medtroniclabs.uhis.ui.components.SpiceInfoBanner
import org.medtroniclabs.uhis.ui.components.SpiceScreenScaffold
import org.medtroniclabs.uhis.ui.components.SpiceSectionHeader
import org.medtroniclabs.uhis.ui.components.SpiceStepProgressIndicator
import org.medtroniclabs.uhis.ui.theme.SpiceTextStyles
import org.medtroniclabs.uhis.ui.transfer.model.DestinationHousehold
import org.medtroniclabs.uhis.ui.transfer.viewmodel.TransferViewModel

private val destinationTopBarContentPadding = PaddingValues(horizontal = 12.dp)
private val destinationTopBarTitlePadding = PaddingValues(horizontal = 48.dp)
private val destinationScreenContentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 30.dp)
private val destinationDropdownContentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
private val destinationBannerContentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
private val destinationBannerIconModifier = Modifier.padding(top = 1.dp).size(16.dp)
private val destinationCardShape = RoundedCornerShape(16.dp)

/**
 * Catchment households the selected member can move into.
 * Village and SS narrow the list already loaded for this screen.
 */
@Composable
fun DestinationHouseholdListScreen(
    viewModel: TransferViewModel,
    onHouseholdSelected: (String) -> Unit,
    onBack: () -> Unit,
) {
    DestinationHouseholdListContent(
        village = viewModel.villageFilter,
        ssName = viewModel.ssFilter,
        villages = viewModel.destinationVillages,
        ssNames = viewModel.destinationSsNames,
        households = viewModel.visibleDestinations,
        selectedId = viewModel.selectedDestination?.id,
        onVillageChange = viewModel::updateVillageFilter,
        onSsChange = viewModel::updateSsFilter,
        onHouseholdClick = onHouseholdSelected,
        onBack = onBack,
    )
}

@Composable
internal fun DestinationHouseholdListContent(
    village: String?,
    ssName: String?,
    villages: List<String>,
    ssNames: List<String>,
    households: List<DestinationHousehold>,
    selectedId: String?,
    onVillageChange: (String?) -> Unit,
    onSsChange: (String?) -> Unit,
    onHouseholdClick: (String) -> Unit,
    onBack: () -> Unit,
) {
    SpiceScreenScaffold(
        title = stringResource(R.string.transfer_select_destination),
        onBack = onBack,
        topBarContentPadding = destinationTopBarContentPadding,
        topBarTitlePadding = destinationTopBarTitlePadding,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(destinationScreenContentPadding),
        ) {
            SpiceStepProgressIndicator(totalSteps = 5, currentStep = 4)
            Spacer(modifier = Modifier.height(20.dp))
            SpiceInfoBanner(
                text = catchmentBanner(),
                iconRes = R.drawable.ic_form_info,
                contentPadding = destinationBannerContentPadding,
                iconModifier = destinationBannerIconModifier,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FilterDropdown(
                    label = stringResource(R.string.ss_name),
                    placeholder = stringResource(R.string.transfer_all_ss),
                    selected = ssName,
                    options = ssNames,
                    onSelected = onSsChange,
                    modifier = Modifier.weight(1f),
                )
                FilterDropdown(
                    label = stringResource(R.string.village),
                    placeholder = stringResource(R.string.transfer_all_villages),
                    selected = village,
                    options = villages,
                    onSelected = onVillageChange,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            SpiceSectionHeader(text = stringResource(R.string.transfer_households_in_catchment))
            Spacer(modifier = Modifier.height(10.dp))
            if (households.isEmpty()) {
                DestinationEmptyState(message = stringResource(R.string.transfer_no_households_filters))
            } else {
                LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    items(households, key = { it.id }) { household ->
                        DestinationCard(
                            selected = household.id == selectedId,
                            onClick = { onHouseholdClick(household.id) },
                        ) {
                            Text(text = household.familyName, style = SpiceTextStyles.CardTitle)
                            BoldLine(
                                label = stringResource(R.string.transfer_head_number_prefix),
                                value = household.head,
                            )
                            Text(text = household.number, style = SpiceTextStyles.CardRow)
                            BoldLine(
                                label = stringResource(R.string.transfer_village_prefix),
                                value = household.village,
                            )
                            BoldLine(
                                label = stringResource(R.string.transfer_ss_members_prefix, household.ss),
                                value = household.total.toString(),
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterDropdown(
    label: String,
    placeholder: String,
    selected: String?,
    options: List<String>,
    onSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val choices = listOf(placeholder) + options
    SpiceDropdownField(
        label = label,
        placeholder = placeholder,
        selected = selected ?: placeholder,
        options = choices,
        onSelected = { value -> onSelected(value.takeUnless { it == placeholder }) },
        contentPadding = destinationDropdownContentPadding,
        modifier = modifier,
    )
}

@Composable
private fun DestinationCard(
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else colorResource(R.color.transparent)
    SpiceClickableCard(
        onClick = onClick,
        modifier = Modifier.border(2.dp, borderColor, destinationCardShape),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            content = content,
        )
    }
}

@Composable
private fun BoldLine(
    label: String,
    value: String,
) {
    Text(
        text =
            buildAnnotatedString {
                append(label)
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) {
                    append(value)
                }
            },
        style = SpiceTextStyles.CardRow,
    )
}

@Composable
private fun DestinationEmptyState(message: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search_blue),
            contentDescription = stringResource(R.string.search),
            tint = colorResource(R.color.disabled_text_color),
            modifier = Modifier.size(42.dp),
        )
        Text(text = message, style = SpiceTextStyles.CardRow, textAlign = TextAlign.Center)
    }
}

@Composable
private fun catchmentBanner() =
    buildAnnotatedString {
        append(stringResource(R.string.transfer_catchment_prefix))
        append("\u00A0")
        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) {
            append(stringResource(R.string.transfer_catchment_emphasis))
        }
        append("\u00A0")
        append(stringResource(R.string.transfer_catchment_suffix))
    }
