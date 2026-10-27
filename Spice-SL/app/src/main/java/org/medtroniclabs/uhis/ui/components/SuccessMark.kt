package org.medtroniclabs.uhis.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.dp
import org.medtroniclabs.uhis.R

/**
 * Green circle with a check mark, used on success screens.
 */
@Composable
fun SuccessMark() {
    val green = colorResource(R.color.epi_vaccinated_primary)
    Box(
        modifier = Modifier
            .size(90.dp)
            .clip(CircleShape)
            .background(colorResource(R.color.epi_vaccinated_secondary)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(44.dp)) {
            val scale = size.minDimension / 24f
            drawPath(
                path = Path().apply {
                    moveTo(20f * scale, 6f * scale)
                    lineTo(9f * scale, 17f * scale)
                    lineTo(4f * scale, 12f * scale)
                },
                color = green,
                style = Stroke(
                    width = 2.2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}
