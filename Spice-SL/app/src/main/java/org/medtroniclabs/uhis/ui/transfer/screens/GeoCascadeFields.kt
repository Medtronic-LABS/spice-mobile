package org.medtroniclabs.uhis.ui.transfer.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.ui.components.SpiceDropdownField
import org.medtroniclabs.uhis.ui.transfer.viewmodel.GeoFilterState

/**
 * Division through village dropdowns shared by member and household search.
 */
@Composable
internal fun GeoCascadeFields(state: GeoFilterState) {
    val division by state.division.collectAsStateWithLifecycle()
    val district by state.district.collectAsStateWithLifecycle()
    val upazila by state.upazila.collectAsStateWithLifecycle()
    val union by state.union.collectAsStateWithLifecycle()
    val village by state.village.collectAsStateWithLifecycle()
    val showErrors by state.showErrors.collectAsStateWithLifecycle()
    val districts by state.districts.collectAsStateWithLifecycle()
    val upazilas by state.upazilas.collectAsStateWithLifecycle()
    val unions by state.unions.collectAsStateWithLifecycle()
    val villages by state.villages.collectAsStateWithLifecycle()
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LocationFilterDropdown(
            label = stringResource(R.string.division),
            placeholder = stringResource(R.string.transfer_select_division),
            selected = division,
            options = state.divisions,
            onSelected = state::selectDivision,
            showError = showErrors,
        )
        LocationFilterDropdown(
            label = stringResource(R.string.district),
            placeholder = stringResource(R.string.transfer_select_district),
            selected = district,
            options = districts,
            onSelected = state::selectDistrict,
            showError = showErrors && division != null,
        )
        LocationFilterDropdown(
            label = stringResource(R.string.upazila),
            placeholder = stringResource(R.string.transfer_select_upazila),
            selected = upazila,
            options = upazilas,
            onSelected = state::selectUpazila,
            showError = showErrors && district != null,
        )
        LocationFilterDropdown(
            label = stringResource(R.string.union),
            placeholder = stringResource(R.string.transfer_select_union_ward),
            selected = union,
            options = unions,
            onSelected = state::selectUnion,
            showError = showErrors && upazila != null,
        )
        LocationFilterDropdown(
            label = stringResource(R.string.transfer_village_locality),
            placeholder = stringResource(R.string.transfer_select_village),
            selected = village,
            options = villages,
            onSelected = state::selectVillage,
            showError = showErrors && union != null,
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
