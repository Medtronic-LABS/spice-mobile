package org.medtroniclabs.uhis.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontWeight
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
    dashboardChoiceRow(
        items = DashboardTab.entries,
        selectedItem = selectedTab,
        labelRes = { tab ->
            if (tab == DashboardTab.SERVICES) R.string.services else R.string.demographic
        },
        onItemSelected = onTabSelected,
    )
}

/**
 * Joined tab bar used by Services / Demographic and the programme groups.
 * The first segment is rounded on the left, the last on the right, and the selected segment is filled.
 * Segments share the row equally while their labels fit. Longer translations keep their full text
 * and the row scrolls horizontally.
 */
@Composable
internal fun <T> dashboardChoiceRow(
    items: List<T>,
    selectedItem: T,
    labelRes: (T) -> Int,
    onItemSelected: (T) -> Unit,
) {
    val cornerRadius = dimensionResource(R.dimen.single_selection_radius)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(colorResource(R.color.primary_medium_blue_bg))
            .padding(
                start = dimensionResource(R.dimen._10sdp),
                top = dimensionResource(R.dimen._15sdp),
                end = dimensionResource(R.dimen._10sdp),
            ),
    ) {
        val minTabWidth = if (items.isEmpty()) maxWidth else maxWidth / items.size
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = item == selectedItem
                val shape = dashboardTabShape(index, items.lastIndex, cornerRadius)
                Text(
                    text = stringResource(labelRes(item)),
                    color = colorResource(if (isSelected) R.color.white else R.color.secondary_black),
                    fontSize = 18.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier
                        .widthIn(min = minTabWidth)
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
                            onClick = { onItemSelected(item) },
                            role = Role.Tab,
                        ).padding(dimensionResource(R.dimen._12sdp)),
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center,
                )
            }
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
