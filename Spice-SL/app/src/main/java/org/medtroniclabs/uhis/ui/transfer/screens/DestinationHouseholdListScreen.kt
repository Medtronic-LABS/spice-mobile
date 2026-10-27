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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import org.medtroniclabs.uhis.data.model.ChipViewItemModel
import org.medtroniclabs.uhis.db.response.HouseHoldEntityWithLastActivity
import org.medtroniclabs.uhis.ui.components.SpiceClickableCard
import org.medtroniclabs.uhis.ui.components.SpiceDropdownField
import org.medtroniclabs.uhis.ui.components.SpiceInfoBanner
import org.medtroniclabs.uhis.ui.components.SpiceScreenScaffold
import org.medtroniclabs.uhis.ui.components.SpiceSectionHeader
import org.medtroniclabs.uhis.ui.components.SpiceStepProgressIndicator
import org.medtroniclabs.uhis.ui.household.viewmodel.HouseholdListViewModel
import org.medtroniclabs.uhis.ui.theme.SpiceTextStyles

private val destinationTopBarContentPadding = PaddingValues(horizontal = 12.dp)
private val destinationTopBarTitlePadding = PaddingValues(horizontal = 48.dp)
private val destinationScreenContentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 30.dp)
private val destinationDropdownContentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
private val destinationBannerContentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
private val destinationBannerIconModifier = Modifier.padding(top = 1.dp).size(16.dp)
private val destinationCardShape = RoundedCornerShape(16.dp)

/**
 * Catchment households the selected member can move into.
 * Villages are the sub-villages of the selected SS.
 */
@Composable
fun DestinationHouseholdListScreen(
    viewModel: HouseholdListViewModel,
    onHouseholdSelected: (Long) -> Unit,
    onBack: () -> Unit,
) {
    LaunchedEffect(Unit) {
        viewModel.getShashtyaShebikas()
    }
    val ssOptions by viewModel.shashthyaShebikasLiveData.observeAsState(emptyList())
    val villageOptions by viewModel.subVillagesLiveData.observeAsState(emptyList())
    val households by viewModel.filteredHouseholdsLiveData.observeAsState(emptyList())
    val filter by viewModel.getFilterLiveData().observeAsState()
    val selectedSs = filter?.filterBySs?.firstOrNull()
    val selectedVillage = filter?.filterBySubVillages?.firstOrNull()
    val householdsToShow = households.distinctBy { household -> household.id }
    var selectedId by rememberSaveable { mutableLongStateOf(NO_HOUSEHOLD) }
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
                    selected = selectedSs?.name,
                    options = ssOptions.map { ss -> ss.name },
                    onSelected = { name -> viewModel.selectDestinationSs(ssOptions, name) },
                    modifier = Modifier.weight(1f),
                )
                FilterDropdown(
                    label = stringResource(R.string.village),
                    placeholder = stringResource(R.string.transfer_all_villages),
                    selected = selectedVillage?.name,
                    options = villageOptions.map { village -> village.name },
                    onSelected = { name -> viewModel.selectDestinationVillage(villageOptions, name) },
                    enabled = selectedSs != null,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            SpiceSectionHeader(text = stringResource(R.string.transfer_households_in_catchment))
            Spacer(modifier = Modifier.height(10.dp))
            if (householdsToShow.isEmpty()) {
                DestinationEmptyState(message = stringResource(R.string.transfer_no_households_filters))
            } else {
                LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    items(householdsToShow, key = { it.id }) { household ->
                        DestinationCard(
                            selected = household.id == selectedId,
                            onClick = {
                                selectedId = household.id
                                onHouseholdSelected(household.id)
                            },
                        ) {
                            Text(text = household.name, style = SpiceTextStyles.CardTitle)
                            BoldLine(
                                label = stringResource(R.string.transfer_head_number_prefix),
                                value = household.householdHeadName,
                            )
                            Text(text = household.householdNo.orEmpty(), style = SpiceTextStyles.CardRow)
                            BoldLine(
                                label = stringResource(R.string.transfer_village_prefix),
                                value = household.subVillageName,
                            )
                            BoldLine(
                                label = stringResource(R.string.transfer_ss_members_prefix, household.shasthyaShebikaName),
                                value = household.totalRegisteredMembers.toString(),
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
    enabled: Boolean = true,
) {
    val choices = listOf(placeholder) + options
    SpiceDropdownField(
        label = label,
        placeholder = placeholder,
        selected = selected ?: placeholder,
        options = choices,
        onSelected = { value -> onSelected(value.takeUnless { it == placeholder }) },
        contentPadding = destinationDropdownContentPadding,
        enabled = enabled,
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

/**
 * Loads sub-villages for the chosen SS and clears the previous village.
 * Clearing the SS clears both the village list and the household filter.
 */
private fun HouseholdListViewModel.selectDestinationSs(
    options: List<ChipViewItemModel>,
    name: String?,
) {
    val selected = options.find { ss -> ss.name == name }
    if (selected == null) {
        clearSubVillages()
        setFilterLiveData(ssFilter = emptyList(), subVillagesFilter = emptyList())
    } else {
        clearSubVillages()
        onShashtyaShebikaSelected(listOf(selected))
        setFilterLiveData(ssFilter = listOf(selected), subVillagesFilter = emptyList())
    }
}

/**
 * Keeps households for the sub-village chosen under the current SS.
 */
private fun HouseholdListViewModel.selectDestinationVillage(
    options: List<ChipViewItemModel>,
    name: String?,
) {
    val selected = options.find { village -> village.name == name }
    setFilterLiveData(subVillagesFilter = listOfNotNull(selected))
}

private const val NO_HOUSEHOLD = -1L
