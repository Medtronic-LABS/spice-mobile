package org.medtroniclabs.uhis.ui.transfer.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.db.response.HouseHoldEntityWithLastActivity
import org.medtroniclabs.uhis.ui.components.SpiceScreenScaffold
import org.medtroniclabs.uhis.ui.components.SpiceStepProgressIndicator
import org.medtroniclabs.uhis.ui.theme.SpiceTextStyles
import org.medtroniclabs.uhis.ui.transfer.viewmodel.HouseholdResultsViewModel

private val FieldShape = RoundedCornerShape(4.dp)
private val resultsTopBarContentPadding = PaddingValues(horizontal = 12.dp)
private val resultsTopBarTitlePadding = PaddingValues(horizontal = 48.dp)
private val resultsScreenContentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 30.dp)

/**
 * Households stored on the device that match the results search.
 */
@Composable
fun HouseholdResultsScreen(
    viewModel: HouseholdResultsViewModel,
    onHouseholdSelected: (HouseHoldEntityWithLastActivity) -> Unit,
    onBack: () -> Unit,
) {
    val households by viewModel.households.observeAsState(persistentListOf())
    val searchText by viewModel.searchText.collectAsStateWithLifecycle()
    val selectedHouseholdId by viewModel.selectedHouseholdId.collectAsStateWithLifecycle()
    HouseholdResultsContent(
        searchText = searchText,
        onSearchTextChange = viewModel::onSearchTextChange,
        households = households,
        selectedHouseholdId = selectedHouseholdId,
        onHouseholdClick = { household ->
            viewModel.rememberSelectedHousehold(household.id)
            onHouseholdSelected(household)
        },
        onBack = onBack,
    )
}

@Composable
private fun HouseholdResultsContent(
    searchText: String,
    onSearchTextChange: (String) -> Unit,
    households: ImmutableList<HouseHoldEntityWithLastActivity>,
    selectedHouseholdId: Long?,
    onHouseholdClick: (HouseHoldEntityWithLastActivity) -> Unit,
    onBack: () -> Unit,
) {
    SpiceScreenScaffold(
        title = stringResource(R.string.households),
        onBack = onBack,
        topBarContentPadding = resultsTopBarContentPadding,
        topBarTitlePadding = resultsTopBarTitlePadding,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(resultsScreenContentPadding),
        ) {
            SpiceStepProgressIndicator(totalSteps = HOUSEHOLD_FLOW_STEPS, currentStep = 2)
            Spacer(modifier = Modifier.height(20.dp))
            HouseholdSearchField(
                value = searchText,
                onValueChange = onSearchTextChange,
                placeholder = stringResource(R.string.household_name_or_no),
            )
            Spacer(modifier = Modifier.height(14.dp))
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(households, key = { it.id }) { household ->
                    HouseholdResultCard(
                        household = household,
                        selected = household.id == selectedHouseholdId,
                        onClick = { onHouseholdClick(household) },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}

private val HouseholdCardShape = RoundedCornerShape(4.dp)
private val NumberBadgeShape = RoundedCornerShape(4.dp)

/**
 * Household row: family name and number, then head, village, SS, and member count.
 */
@Composable
internal fun HouseholdResultCard(
    household: HouseHoldEntityWithLastActivity,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val emptyValue = stringResource(R.string.separator_double_hyphen)
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        colorResource(R.color.border_gray)
    }
    Card(
        onClick = onClick,
        shape = HouseholdCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, HouseholdCardShape),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = household.name,
                    color = colorResource(R.color.counselling_row_title),
                    style = SpiceTextStyles.CardTitle.copy(fontSize = 16.sp),
                    modifier = Modifier.weight(1f),
                )
                NumberBadge(text = household.householdNo?.takeIf { it.isNotBlank() } ?: emptyValue)
            }
            BoldValue(
                label = stringResource(R.string.transfer_head_number_prefix),
                value = household.householdHeadName?.takeIf { it.isNotBlank() } ?: emptyValue,
            )
            HouseholdMetaLine(
                village = household.subVillageName.takeIf { it.isNotBlank() } ?: emptyValue,
                ss = household.shasthyaShebikaName.takeIf { it.isNotBlank() } ?: emptyValue,
                members = CommonUtils.formatCountForCurrentLocale(household.totalRegisteredMembers),
            )
        }
    }
}

@Composable
private fun NumberBadge(text: String) {
    Text(
        text = text,
        color = colorResource(R.color.cobalt_blue),
        style = SpiceTextStyles.FieldLabel.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
        modifier = Modifier
            .clip(NumberBadgeShape)
            .background(colorResource(R.color.bg_peer_notification_card))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
private fun BoldValue(
    label: String,
    value: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text = label.trim(), style = householdRowStyle())
        Text(
            text = value,
            color = colorResource(R.color.navy_blue),
            style = householdRowStyle().copy(fontWeight = FontWeight.SemiBold),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HouseholdMetaLine(
    village: String,
    ss: String,
    members: String,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        BoldValue(label = stringResource(R.string.transfer_village_prefix), value = village)
        Text(text = stringResource(R.string.dot), style = householdRowStyle())
        BoldValue(label = stringResource(R.string.transfer_ss_label), value = ss)
        Text(text = stringResource(R.string.dot), style = householdRowStyle())
        BoldValue(label = stringResource(R.string.transfer_members_label), value = members)
    }
}

@Composable
private fun householdRowStyle() =
    SpiceTextStyles.CardRow.copy(
        color = colorResource(R.color.blue_gray),
        fontSize = 13.sp,
        lineHeight = 18.sp,
    )

@Composable
private fun HouseholdSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
) {
    val stroke = colorResource(R.color.edittext_stroke)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FieldShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, stroke, FieldShape)
            .padding(memberFiltersDropdownContentPadding)
            .semantics { contentDescription = placeholder },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search_blue),
            contentDescription = stringResource(R.string.search),
            tint = stroke,
            modifier = Modifier.size(18.dp),
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = SpiceTextStyles.FieldValue,
            singleLine = true,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text(text = placeholder, style = SpiceTextStyles.FieldValue, color = stroke)
                    }
                    inner()
                }
            },
        )
    }
}
