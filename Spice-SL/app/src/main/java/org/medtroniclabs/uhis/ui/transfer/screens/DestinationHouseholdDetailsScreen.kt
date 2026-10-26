package org.medtroniclabs.uhis.ui.transfer.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.ui.components.SpiceScreenScaffold

private val householdDetailsTopBarContentPadding = PaddingValues(horizontal = 12.dp)
private val householdDetailsTopBarTitlePadding = PaddingValues(horizontal = 48.dp)

/**
 * Household chosen on Select Destination.
 * The body stays empty until household details are added.
 */
@Composable
fun DestinationHouseholdDetailsScreen(onBack: () -> Unit) {
    SpiceScreenScaffold(
        title = stringResource(R.string.household_details),
        onBack = onBack,
        topBarContentPadding = householdDetailsTopBarContentPadding,
        topBarTitlePadding = householdDetailsTopBarTitlePadding,
    ) {}
}
