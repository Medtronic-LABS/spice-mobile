package org.medtroniclabs.uhis.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.ui.theme.SpiceTextStyles

private val CardShape = RoundedCornerShape(16.dp)
private val BannerShape = RoundedCornerShape(4.dp)

@Composable
fun SpiceClickableCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        onClick = onClick,
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = modifier.fillMaxWidth(),
        content = content,
    )
}

@Composable
fun SpiceInfoBanner(
    text: String,
    @DrawableRes iconRes: Int,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.primary,
) {
    SpiceInfoBanner(
        text = AnnotatedString(text),
        iconRes = iconRes,
        contentPadding = contentPadding,
        modifier = modifier,
        iconModifier = iconModifier,
        iconTint = iconTint,
    )
}

@Composable
fun SpiceInfoBanner(
    text: AnnotatedString,
    @DrawableRes iconRes: Int,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.primary,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(colorResource(R.color.bg_peer_notification_card), BannerShape)
                .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = iconTint,
            modifier = iconModifier,
        )
        Text(
            text = text,
            style = SpiceTextStyles.Banner,
            modifier = Modifier.weight(1f),
        )
    }
}
