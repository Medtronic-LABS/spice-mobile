package org.medtroniclabs.uhis.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import org.medtroniclabs.uhis.R

internal enum class DashboardTab {
    SERVICES,
    DEMOGRAPHIC,
}

@Composable
internal fun dashboardTabs(
    selectedTab: DashboardTab,
    onTabSelected: (DashboardTab) -> Unit,
) {
    val tabs = DashboardTab.entries
    val cornerRadius = dimensionResource(R.dimen.single_selection_radius)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colorResource(R.color.primary_medium_blue_bg))
            .padding(
                start = dimensionResource(R.dimen._10sdp),
                top = dimensionResource(R.dimen._15sdp),
                end = dimensionResource(R.dimen._10sdp),
            ),
    ) {
        tabs.forEachIndexed { index, tab ->
            val isSelected = tab == selectedTab
            val shape = dashboardTabShape(index, tabs.lastIndex, cornerRadius)
            Text(
                text = stringResource(
                    if (tab == DashboardTab.SERVICES) R.string.services else R.string.demographic,
                ),
                color = colorResource(if (isSelected) R.color.white else R.color.secondary_black),
                fontSize = 14.sp,
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(colorResource(if (isSelected) R.color.purple else R.color.white))
                    .then(
                        if (isSelected) {
                            Modifier
                        } else {
                            Modifier.border(
                                width = dimensionResource(R.dimen._1sdp),
                                color = colorResource(R.color.edittext_stroke),
                                shape = shape,
                            )
                        },
                    ).selectable(
                        selected = isSelected,
                        onClick = { onTabSelected(tab) },
                        role = Role.Tab,
                    ).padding(dimensionResource(R.dimen._12sdp)),
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun dashboardTabShape(
    index: Int,
    lastIndex: Int,
    cornerRadius: Dp,
): Shape =
    when (index) {
        0 -> RoundedCornerShape(
            topStart = cornerRadius,
            bottomStart = cornerRadius,
        )

        lastIndex -> RoundedCornerShape(
            topEnd = cornerRadius,
            bottomEnd = cornerRadius,
        )

        else -> RectangleShape
    }
