package org.medtroniclabs.uhis.ui.transfer.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.ui.components.SpiceBottomActionBar
import org.medtroniclabs.uhis.ui.components.SpiceDropdownField
import org.medtroniclabs.uhis.ui.components.SpiceScreenScaffold
import org.medtroniclabs.uhis.ui.components.SpiceScrollableColumn
import org.medtroniclabs.uhis.ui.components.SpiceSectionHeader
import org.medtroniclabs.uhis.ui.components.SpiceStepProgressIndicator
import org.medtroniclabs.uhis.ui.transfer.model.AgeRangeFilter
import org.medtroniclabs.uhis.ui.transfer.model.GenderFilter
import org.medtroniclabs.uhis.ui.transfer.viewmodel.GeoFilterState
import org.medtroniclabs.uhis.ui.transfer.viewmodel.TransferViewModel

/**
 * Stateful entry point. The ViewModel is scoped to this destination's back stack entry, so it
 * is created when the screen is opened and cleared when it is popped.
 */
@Composable
fun MemberSearchFiltersScreen(
    onBack: () -> Unit,
    onSearchSuccess: () -> Unit,
    viewModel: TransferViewModel = hiltViewModel(),
) {
    MemberSearchFiltersContent(
        geo = viewModel.memberGeo,
        gender = viewModel.genderFilter,
        onGenderChange = viewModel::updateGenderFilter,
        ageRange = viewModel.ageRangeFilter,
        onAgeRangeChange = viewModel::updateAgeRangeFilter,
        onSearch = {
            viewModel.validateMemberSearch()
            if (viewModel.memberGeo.isComplete) {
                viewModel.searchMembers()
                onSearchSuccess()
            }
        },
        onBack = onBack,
    )
}

@Composable
internal fun MemberSearchFiltersContent(
    geo: GeoFilterState,
    gender: GenderFilter,
    onGenderChange: (GenderFilter) -> Unit,
    ageRange: AgeRangeFilter,
    onAgeRangeChange: (AgeRangeFilter) -> Unit,
    onSearch: () -> Unit,
    onBack: () -> Unit,
) {
    SpiceScreenScaffold(
        title = stringResource(R.string.transfer_member_title),
        onBack = onBack,
        topBarContentPadding = memberFiltersTopBarContentPadding,
        topBarTitlePadding = memberFiltersTopBarTitlePadding,
        bottomBar = {
            SpiceBottomActionBar(
                text = stringResource(R.string.search),
                onClick = onSearch,
                buttonContentPadding = memberFiltersButtonContentPadding,
                buttonModifier = memberFiltersButtonModifier,
            )
        },
    ) {
        SpiceScrollableColumn(contentPadding = memberFiltersScreenContentPadding) {
            SpiceStepProgressIndicator(totalSteps = MEMBER_FLOW_STEPS, currentStep = 1)
            Spacer(modifier = Modifier.height(20.dp))
            SpiceSectionHeader(text = stringResource(R.string.transfer_search_source_member))
            Spacer(modifier = Modifier.height(10.dp))
            GeoCascadeFields(state = geo)
            Spacer(modifier = Modifier.height(18.dp))
            SpiceSectionHeader(text = stringResource(R.string.transfer_optional_filters))
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SpiceDropdownField(
                    label = stringResource(R.string.gender),
                    placeholder = stringResource(R.string.transfer_any),
                    selected = gender,
                    options = GenderFilter.entries,
                    onSelected = onGenderChange,
                    contentPadding = memberFiltersDropdownContentPadding,
                    modifier = Modifier.weight(1f),
                    optionLabel = { stringResource(it.labelRes) },
                )
                SpiceDropdownField(
                    label = stringResource(R.string.transfer_age_range),
                    placeholder = stringResource(R.string.transfer_any),
                    selected = ageRange,
                    options = AgeRangeFilter.entries,
                    onSelected = onAgeRangeChange,
                    contentPadding = memberFiltersDropdownContentPadding,
                    modifier = Modifier.weight(1f),
                    optionLabel = { stringResource(it.labelRes) },
                )
            }
        }
    }
}

@Composable
private fun GeoCascadeFields(state: GeoFilterState) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LocationFilterDropdown(
            label = stringResource(R.string.division),
            placeholder = stringResource(R.string.transfer_select_division),
            selected = state.division,
            options = state.divisions,
            onSelected = state::selectDivision,
            showError = state.showErrors,
        )
        LocationFilterDropdown(
            label = stringResource(R.string.district),
            placeholder = stringResource(R.string.transfer_select_district),
            selected = state.district,
            options = state.districts,
            onSelected = state::selectDistrict,
            showError = state.showErrors && state.division != null,
        )
        LocationFilterDropdown(
            label = stringResource(R.string.upazila),
            placeholder = stringResource(R.string.transfer_select_upazila),
            selected = state.upazila,
            options = state.upazilas,
            onSelected = state::selectUpazila,
            showError = state.showErrors && state.district != null,
        )
        LocationFilterDropdown(
            label = stringResource(R.string.union),
            placeholder = stringResource(R.string.transfer_select_union_ward),
            selected = state.union,
            options = state.unions,
            onSelected = state::selectUnion,
            showError = state.showErrors && state.upazila != null,
        )
        LocationFilterDropdown(
            label = stringResource(R.string.transfer_village_locality),
            placeholder = stringResource(R.string.transfer_select_village),
            selected = state.village,
            options = state.villages,
            onSelected = state::selectVillage,
            showError = state.showErrors && state.union != null,
        )
    }
}

@Composable
private fun LocationFilterDropdown(
    label: String,
    placeholder: String,
    selected: String?,
    options: List<String>,
    onSelected: (String) -> Unit,
    showError: Boolean,
) {
    SpiceDropdownField(
        label = label,
        placeholder = placeholder,
        selected = selected,
        options = options,
        onSelected = onSelected,
        contentPadding = memberFiltersDropdownContentPadding,
        required = true,
        errorText = if (showError && selected == null) "Please select $label" else null,
    )
}

private const val MEMBER_FLOW_STEPS = 5
private val memberFiltersTopBarContentPadding = PaddingValues(horizontal = 12.dp)
private val memberFiltersTopBarTitlePadding = PaddingValues(horizontal = 48.dp)
private val memberFiltersScreenContentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 30.dp)
private val memberFiltersDropdownContentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
private val memberFiltersButtonContainerPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
private val memberFiltersButtonContentPadding = PaddingValues(horizontal = 30.dp, vertical = 10.dp)
private val memberFiltersButtonModifier =
    Modifier
        .fillMaxWidth()
        .padding(memberFiltersButtonContainerPadding)
        .heightIn(min = 48.dp)
