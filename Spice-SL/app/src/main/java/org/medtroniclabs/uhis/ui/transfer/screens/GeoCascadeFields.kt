package org.medtroniclabs.uhis.ui.transfer.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.ImmutableList
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.data.model.SubVillage
import org.medtroniclabs.uhis.db.entity.ChiefDomEntity
import org.medtroniclabs.uhis.db.entity.DistrictEntity
import org.medtroniclabs.uhis.db.entity.DivisionEntity
import org.medtroniclabs.uhis.db.entity.VillageEntity
import org.medtroniclabs.uhis.ui.components.SpiceDropdownField
import org.medtroniclabs.uhis.ui.theme.SpiceTextStyles
import org.medtroniclabs.uhis.ui.transfer.viewmodel.GeoFilterState
import org.medtroniclabs.uhis.ui.transfer.viewmodel.GeoOptionsLevel
import org.medtroniclabs.uhis.ui.transfer.viewmodel.GeoOptionsLoadState

/**
 * Division through village dropdowns shared by member and household search.
 */
@Composable
internal fun GeoCascadeFields(
    state: GeoFilterState,
    loadState: GeoOptionsLoadState,
    onDivisionSelected: (DivisionEntity) -> Unit,
    onDistrictSelected: (DistrictEntity) -> Unit,
    onUpazilaSelected: (ChiefDomEntity) -> Unit,
    onUnionSelected: (VillageEntity) -> Unit,
    onVillageSelected: (SubVillage) -> Unit,
    onRetry: () -> Unit,
) {
    val division by state.division.collectAsStateWithLifecycle()
    val district by state.district.collectAsStateWithLifecycle()
    val upazila by state.upazila.collectAsStateWithLifecycle()
    val union by state.union.collectAsStateWithLifecycle()
    val village by state.village.collectAsStateWithLifecycle()
    val showErrors by state.showErrors.collectAsStateWithLifecycle()
    val divisions by state.divisions.collectAsStateWithLifecycle()
    val districts by state.districts.collectAsStateWithLifecycle()
    val upazilas by state.upazilas.collectAsStateWithLifecycle()
    val unions by state.unions.collectAsStateWithLifecycle()
    val villages by state.villages.collectAsStateWithLifecycle()
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LocationFilterDropdown(
            label = stringResource(R.string.division),
            placeholder = stringResource(R.string.transfer_select_division),
            selected = division,
            options = divisions,
            onSelected = onDivisionSelected,
            enabled = !loadState.isLoading(GeoOptionsLevel.DIVISION),
            showError = showErrors,
            optionLabel = { it.name.orEmpty() },
        )
        LocationOptionsFeedback(loadState, GeoOptionsLevel.DIVISION, onRetry)
        LocationFilterDropdown(
            label = stringResource(R.string.district),
            placeholder = stringResource(R.string.transfer_select_district),
            selected = district,
            options = districts,
            onSelected = onDistrictSelected,
            enabled = division != null && !loadState.isLoading(GeoOptionsLevel.DISTRICT),
            showError = showErrors && division != null,
            optionLabel = { it.name.orEmpty() },
        )
        LocationOptionsFeedback(loadState, GeoOptionsLevel.DISTRICT, onRetry)
        LocationFilterDropdown(
            label = stringResource(R.string.upazila),
            placeholder = stringResource(R.string.transfer_select_upazila),
            selected = upazila,
            options = upazilas,
            onSelected = onUpazilaSelected,
            enabled = district != null && !loadState.isLoading(GeoOptionsLevel.UPAZILA),
            showError = showErrors && district != null,
            optionLabel = { it.name.orEmpty() },
        )
        LocationOptionsFeedback(loadState, GeoOptionsLevel.UPAZILA, onRetry)
        LocationFilterDropdown(
            label = stringResource(R.string.union),
            placeholder = stringResource(R.string.transfer_select_union_ward),
            selected = union,
            options = unions,
            onSelected = onUnionSelected,
            enabled = upazila != null && !loadState.isLoading(GeoOptionsLevel.UNION),
            showError = showErrors && upazila != null,
            optionLabel = { it.name.orEmpty() },
        )
        LocationOptionsFeedback(loadState, GeoOptionsLevel.UNION, onRetry)
        LocationFilterDropdown(
            label = stringResource(R.string.transfer_village_locality),
            placeholder = stringResource(R.string.transfer_select_village),
            selected = village,
            options = villages,
            onSelected = onVillageSelected,
            enabled = union != null && !loadState.isLoading(GeoOptionsLevel.VILLAGE),
            showError = showErrors && union != null,
            optionLabel = { it.name.orEmpty() },
        )
        LocationOptionsFeedback(loadState, GeoOptionsLevel.VILLAGE, onRetry)
    }
}

@Composable
private fun <T> LocationFilterDropdown(
    label: String,
    placeholder: String,
    selected: T?,
    options: ImmutableList<T>,
    onSelected: (T) -> Unit,
    enabled: Boolean,
    showError: Boolean,
    optionLabel: @Composable (T) -> String = { it.toString() },
) {
    SpiceDropdownField(
        label = label,
        placeholder = placeholder,
        selected = selected,
        options = options,
        onSelected = onSelected,
        enabled = enabled,
        contentPadding = memberFiltersDropdownContentPadding,
        required = true,
        errorText = if (showError && selected == null) "Please select $label" else null,
        optionLabel = optionLabel,
    )
}

@Composable
private fun LocationOptionsFeedback(
    loadState: GeoOptionsLoadState,
    level: GeoOptionsLevel,
    onRetry: () -> Unit,
) {
    if (loadState == GeoOptionsLoadState.Loading(level)) {
        LocationOptionsLoading()
    } else if (loadState == GeoOptionsLoadState.Error(level)) {
        LocationOptionsError(onRetry)
    }
}

@Composable
private fun LocationOptionsLoading() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(modifier = Modifier.size(18.dp))
        Text(text = stringResource(R.string.loading), style = SpiceTextStyles.CardRow)
    }
}

@Composable
private fun LocationOptionsError(onRetry: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.something_went_wrong_try_later),
            style = SpiceTextStyles.CardRow,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onRetry) {
            Text(text = stringResource(R.string.retry))
        }
    }
}

private fun GeoOptionsLoadState.isLoading(level: GeoOptionsLevel): Boolean = this is GeoOptionsLoadState.Loading && this.level == level
