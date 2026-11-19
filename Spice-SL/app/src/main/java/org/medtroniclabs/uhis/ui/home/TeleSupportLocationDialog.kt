package org.medtroniclabs.uhis.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.db.entity.ChiefDomEntity
import org.medtroniclabs.uhis.db.entity.DistrictEntity
import org.medtroniclabs.uhis.db.entity.DivisionEntity
import org.medtroniclabs.uhis.ui.components.SpiceDialogHeader
import org.medtroniclabs.uhis.ui.components.SpiceDropdownField
import org.medtroniclabs.uhis.ui.home.viewmodel.TeleSupportLocationState
import org.medtroniclabs.uhis.ui.theme.SpiceTextStyles

private val DropdownContentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
private val DialogShape = RoundedCornerShape(12.dp)

/**
 * Mandatory location prompt shown when a Health Educator or Tele-counselor taps Tele Support.
 *
 * Health Educator: Upazila only (their single district is implied). Tele-counselor: Division,
 * District then Upazila.
 * Proceed stays disabled until every field is chosen. Tapping outside does not dismiss it; the
 * close icon or back cancels and leaves the user on Home.
 */
@Composable
fun TeleSupportLocationDialog(
    state: TeleSupportLocationState,
    onDivisionSelected: (DivisionEntity) -> Unit,
    onDistrictSelected: (DistrictEntity) -> Unit,
    onUpazilaSelected: (ChiefDomEntity) -> Unit,
    onProceed: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false, usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = DialogShape,
            color = colorResource(R.color.white),
            shadowElevation = 2.dp,
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
        ) {
            Column {
                SpiceDialogHeader(
                    title = stringResource(R.string.tele_support),
                    onClose = onDismiss,
                )
                HorizontalDivider(color = colorResource(R.color.edittext_stroke))
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = stringResource(R.string.tele_support_location_hint),
                        style = SpiceTextStyles.CardRow,
                    )
                    if (state.requiresDivision) {
                        SpiceDropdownField(
                            label = stringResource(R.string.division),
                            placeholder = stringResource(R.string.transfer_select_division),
                            selected = state.division,
                            options = state.divisions,
                            onSelected = onDivisionSelected,
                            contentPadding = DropdownContentPadding,
                            required = true,
                            optionLabel = { it.name },
                        )
                    }
                    if (state.requiresDistrict) {
                        SpiceDropdownField(
                            label = stringResource(R.string.district),
                            placeholder = stringResource(R.string.transfer_select_district),
                            selected = state.district,
                            options = state.districts,
                            onSelected = onDistrictSelected,
                            contentPadding = DropdownContentPadding,
                            required = true,
                            enabled = state.division != null,
                            optionLabel = { it.name },
                        )
                    }
                    SpiceDropdownField(
                        label = stringResource(R.string.upazila),
                        placeholder = stringResource(R.string.transfer_select_upazila),
                        selected = state.upazila,
                        options = state.upazilas,
                        onSelected = onUpazilaSelected,
                        contentPadding = DropdownContentPadding,
                        required = true,
                        enabled = !state.requiresDistrict || state.district != null,
                        optionLabel = { it.name },
                    )
                }
                HorizontalDivider(color = colorResource(R.color.edittext_stroke))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Button(
                        onClick = onProceed,
                        enabled = state.canProceed,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorResource(R.color.cobalt_blue),
                            contentColor = colorResource(R.color.white),
                        ),
                        modifier = Modifier
                            .widthIn(min = 120.dp)
                            .heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.proceed),
                            style = SpiceTextStyles.Button,
                        )
                    }
                }
            }
        }
    }
}
