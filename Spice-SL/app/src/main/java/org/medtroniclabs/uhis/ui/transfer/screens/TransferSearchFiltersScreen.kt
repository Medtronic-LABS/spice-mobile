package org.medtroniclabs.uhis.ui.transfer.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.toImmutableList
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.ui.components.SpiceDropdownField
import org.medtroniclabs.uhis.ui.components.SpiceSectionHeader
import org.medtroniclabs.uhis.ui.transfer.model.AgeRangeFilter
import org.medtroniclabs.uhis.ui.transfer.model.GenderFilter
import org.medtroniclabs.uhis.ui.transfer.model.SearchLocation
import org.medtroniclabs.uhis.ui.transfer.navigation.MemberResults
import org.medtroniclabs.uhis.ui.transfer.viewmodel.TransferSearchFiltersViewModel

/**
 * Which transfer opens the shared search filters screen.
 * Member search adds gender and age. Household search collects location only.
 */
enum class TransferSearchKind {
    MEMBER,
    HOUSEHOLD,
}

/**
 * Search filters for member and household transfer.
 * Each flow keeps its own destination, so this screen is opened twice with a different [kind].
 */
@Composable
fun TransferSearchFiltersScreen(
    kind: TransferSearchKind,
    onBack: () -> Unit,
    onHouseholdResults: (SearchLocation) -> Unit = {},
    onMemberResults: (MemberResults) -> Unit = {},
    viewModel: TransferSearchFiltersViewModel = hiltViewModel(),
) {
    val memberSearch = kind == TransferSearchKind.MEMBER
    val geoOptionsState by viewModel.geoOptionsState.collectAsStateWithLifecycle()
    TransferSearchFiltersLayout(
        title = stringResource(if (memberSearch) R.string.transfer_member_title else R.string.transfer_household_title),
        sectionTitle =
            stringResource(
                if (memberSearch) R.string.transfer_search_source_member else R.string.transfer_search_source_household,
            ),
        totalSteps = if (memberSearch) MEMBER_FLOW_STEPS else HOUSEHOLD_FLOW_STEPS,
        geo = viewModel.geo,
        geoOptionsState = geoOptionsState,
        onDivisionSelected = viewModel::selectDivision,
        onDistrictSelected = viewModel::selectDistrict,
        onUpazilaSelected = viewModel::selectUpazila,
        onUnionSelected = viewModel::selectUnion,
        onVillageSelected = viewModel::selectVillage,
        onRetryGeoOptions = viewModel::retryGeoOptions,
        onSearch = {
            viewModel.validateSearch()
            if (viewModel.geo.isComplete) {
                if (memberSearch) {
                    viewModel.memberResults()?.let(onMemberResults)
                } else {
                    viewModel.searchLocation()?.let(onHouseholdResults)
                }
            }
        },
        onBack = onBack,
        belowGeo = {
            if (memberSearch) {
                MemberOptionalFilters(viewModel)
            }
        },
    )
}

@Composable
private fun MemberOptionalFilters(viewModel: TransferSearchFiltersViewModel) {
    val genderFilter by viewModel.genderFilter.collectAsStateWithLifecycle()
    val ageRangeFilter by viewModel.ageRangeFilter.collectAsStateWithLifecycle()
    Spacer(modifier = Modifier.height(18.dp))
    SpiceSectionHeader(text = stringResource(R.string.transfer_optional_filters))
    Spacer(modifier = Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SpiceDropdownField(
            label = stringResource(R.string.gender),
            placeholder = stringResource(R.string.transfer_any),
            selected = genderFilter,
            options = genderFilterOptions,
            onSelected = viewModel::updateGenderFilter,
            contentPadding = memberFiltersDropdownContentPadding,
            modifier = Modifier.weight(1f),
            optionLabel = { stringResource(it.labelRes) },
        )
        SpiceDropdownField(
            label = stringResource(R.string.transfer_age_range),
            placeholder = stringResource(R.string.transfer_any),
            selected = ageRangeFilter,
            options = ageRangeFilterOptions,
            onSelected = viewModel::updateAgeRangeFilter,
            contentPadding = memberFiltersDropdownContentPadding,
            modifier = Modifier.weight(1f),
            optionLabel = { stringResource(it.labelRes) },
        )
    }
}

private const val MEMBER_FLOW_STEPS = 5
internal const val HOUSEHOLD_FLOW_STEPS = 4

private val genderFilterOptions = GenderFilter.entries.toImmutableList()
private val ageRangeFilterOptions = AgeRangeFilter.entries.toImmutableList()
