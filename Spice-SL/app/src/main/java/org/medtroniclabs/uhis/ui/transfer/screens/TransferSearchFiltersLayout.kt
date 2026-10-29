package org.medtroniclabs.uhis.ui.transfer.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.data.model.SubVillage
import org.medtroniclabs.uhis.db.entity.ChiefDomEntity
import org.medtroniclabs.uhis.db.entity.DistrictEntity
import org.medtroniclabs.uhis.db.entity.DivisionEntity
import org.medtroniclabs.uhis.db.entity.VillageEntity
import org.medtroniclabs.uhis.ui.components.SpiceBottomActionBar
import org.medtroniclabs.uhis.ui.components.SpiceScreenScaffold
import org.medtroniclabs.uhis.ui.components.SpiceScrollableColumn
import org.medtroniclabs.uhis.ui.components.SpiceSectionHeader
import org.medtroniclabs.uhis.ui.components.SpiceStepProgressIndicator
import org.medtroniclabs.uhis.ui.transfer.viewmodel.GeoFilterState
import org.medtroniclabs.uhis.ui.transfer.viewmodel.GeoOptionsLoadState

/**
 * Search step shared by member and household transfer.
 * Location dropdowns are always shown. [belowGeo] holds filters that only one flow needs.
 */
@Composable
internal fun TransferSearchFiltersLayout(
    title: String,
    sectionTitle: String,
    totalSteps: Int,
    geo: GeoFilterState,
    geoOptionsState: GeoOptionsLoadState,
    onDivisionSelected: (DivisionEntity) -> Unit,
    onDistrictSelected: (DistrictEntity) -> Unit,
    onUpazilaSelected: (ChiefDomEntity) -> Unit,
    onUnionSelected: (VillageEntity) -> Unit,
    onVillageSelected: (SubVillage) -> Unit,
    onRetryGeoOptions: () -> Unit,
    onSearch: () -> Unit,
    onBack: () -> Unit,
    belowGeo: @Composable () -> Unit = {},
) {
    SpiceScreenScaffold(
        title = title,
        onBack = onBack,
        topBarContentPadding = searchFiltersTopBarContentPadding,
        topBarTitlePadding = searchFiltersTopBarTitlePadding,
        bottomBar = {
            SpiceBottomActionBar(
                text = stringResource(R.string.search),
                onClick = onSearch,
                buttonContentPadding = searchFiltersButtonContentPadding,
                buttonModifier = searchFiltersButtonModifier,
            )
        },
    ) {
        SpiceScrollableColumn(contentPadding = searchFiltersScreenContentPadding) {
            SpiceStepProgressIndicator(totalSteps = totalSteps, currentStep = 1)
            Spacer(modifier = Modifier.height(20.dp))
            SpiceSectionHeader(text = sectionTitle)
            Spacer(modifier = Modifier.height(10.dp))
            GeoCascadeFields(
                state = geo,
                loadState = geoOptionsState,
                onDivisionSelected = onDivisionSelected,
                onDistrictSelected = onDistrictSelected,
                onUpazilaSelected = onUpazilaSelected,
                onUnionSelected = onUnionSelected,
                onVillageSelected = onVillageSelected,
                onRetry = onRetryGeoOptions,
            )
            belowGeo()
        }
    }
}

internal val memberFiltersDropdownContentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
private val searchFiltersTopBarContentPadding = PaddingValues(horizontal = 12.dp)
private val searchFiltersTopBarTitlePadding = PaddingValues(horizontal = 48.dp)
private val searchFiltersScreenContentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 30.dp)
private val searchFiltersButtonContainerPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
private val searchFiltersButtonContentPadding = PaddingValues(horizontal = 30.dp, vertical = 10.dp)
private val searchFiltersButtonModifier =
    Modifier
        .fillMaxWidth()
        .padding(searchFiltersButtonContainerPadding)
        .heightIn(min = 48.dp)
