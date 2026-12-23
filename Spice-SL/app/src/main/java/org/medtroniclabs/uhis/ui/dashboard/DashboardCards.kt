package org.medtroniclabs.uhis.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import org.medtroniclabs.uhis.R

data class DashboardCardItem(
    val key: String,
    val title: String,
    // Card UI shows text. Tele Support can send `00:00` or `0.00`.
    val count: String,
)

sealed class DashboardRow {
    data class Heading(
        val title: String,
    ) : DashboardRow()

    data class Card(
        val item: DashboardCardItem,
    ) : DashboardRow()
}

/**
 * Renders the dashboard KPI list, including section headings when All is selected.
 */
@Composable
internal fun dashboardCardList(
    rows: List<DashboardRow>,
    showPlaceholderCount: Boolean,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen._8sdp)),
    ) {
        rows.forEach { row ->
            when (row) {
                is DashboardRow.Heading -> {
                    dashboardSectionHeading(row.title)
                }

                is DashboardRow.Card -> {
                    dashboardKpiCard(
                        title = row.item.title,
                        // Placeholder mode is used while FO filters are open.
                        // Otherwise show the card text as stored.
                        count = if (showPlaceholderCount) {
                            "0"
                        } else {
                            row.item.count
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun dashboardSectionHeading(title: String) {
    Text(
        text = title,
        color = colorResource(R.color.navy_blue),
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(
            start = dimensionResource(R.dimen._4sdp),
            top = dimensionResource(R.dimen._4sdp),
        ),
    )
}

@Composable
private fun dashboardKpiCard(
    title: String,
    count: String,
) {
    val shape = RoundedCornerShape(dimensionResource(R.dimen._8sdp))
    val countColor = colorResource(R.color.purple)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .shadow(elevation = dimensionResource(R.dimen._2sdp), shape = shape)
            .clip(shape)
            .background(colorResource(R.color.white))
            .border(
                width = dimensionResource(R.dimen._1sdp),
                color = colorResource(R.color.divider_color),
                shape = shape,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(dimensionResource(R.dimen._20sdp))
                .fillMaxHeight()
                .background(countColor),
        )
        Text(
            text = title,
            color = colorResource(R.color.house_hold_title),
            fontSize = 18.sp,
            modifier = Modifier
                .weight(1f)
                .padding(dimensionResource(R.dimen._12sdp)),
        )
        Box(
            modifier = Modifier
                .width(dimensionResource(R.dimen._72sdp))
                .fillMaxHeight()
                .background(countColor)
                .padding(
                    horizontal = dimensionResource(R.dimen._8sdp),
                    vertical = dimensionResource(R.dimen._14sdp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = count,
                color = colorResource(R.color.white),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        }
    }
}
