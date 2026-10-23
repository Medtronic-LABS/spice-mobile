package org.medtroniclabs.uhis.ui.transfer.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.ui.components.SpiceClickableCard
import org.medtroniclabs.uhis.ui.components.SpiceInfoBanner
import org.medtroniclabs.uhis.ui.components.SpiceScreenScaffold
import org.medtroniclabs.uhis.ui.components.SpiceScrollableColumn
import org.medtroniclabs.uhis.ui.components.SpiceSectionHeader
import org.medtroniclabs.uhis.ui.theme.SpiceTextStyles

@Composable
fun TransferLandingScreen(
    onMemberTransfer: () -> Unit,
    onHouseholdTransfer: () -> Unit,
    onBack: () -> Unit,
) {
    SpiceScreenScaffold(
        title = stringResource(R.string.transfer),
        onBack = onBack,
        topBarContentPadding = landingTopBarContentPadding,
        topBarTitlePadding = landingTopBarTitlePadding,
    ) {
        SpiceScrollableColumn(contentPadding = landingScreenContentPadding) {
            SpiceInfoBanner(
                text = stringResource(R.string.transfer_offline_notice),
                iconRes = R.drawable.ic_form_info,
                contentPadding = landingBannerContentPadding,
                iconModifier = landingBannerIconModifier,
            )
            Spacer(modifier = Modifier.height(16.dp))
            SpiceSectionHeader(text = stringResource(R.string.transfer_choose_type))
            Spacer(modifier = Modifier.height(10.dp))
            TransferTypeCard(
                iconRes = R.drawable.ic_tr_member_transfer,
                iconBackground = colorResource(R.color.bg_peer_notification_card),
                iconTint = MaterialTheme.colorScheme.primary,
                title = stringResource(R.string.transfer_member_title),
                description = stringResource(R.string.transfer_member_desc),
                onClick = onMemberTransfer,
            )
            Spacer(modifier = Modifier.height(10.dp))
            TransferTypeCard(
                iconRes = R.drawable.ic_tr_household_transfer,
                iconBackground = colorResource(R.color.epi_upcoming_secondary),
                iconTint = MaterialTheme.colorScheme.secondary,
                title = stringResource(R.string.transfer_household_title),
                description = stringResource(R.string.transfer_household_desc),
                onClick = onHouseholdTransfer,
            )
        }
    }
}

@Composable
private fun TransferTypeCard(
    @DrawableRes iconRes: Int,
    iconBackground: Color,
    iconTint: Color,
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    SpiceClickableCard(
        onClick = onClick,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier.size(46.dp).background(iconBackground, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = SpiceTextStyles.CardTitle)
                Spacer(modifier = Modifier.height(3.dp))
                Text(text = description, style = SpiceTextStyles.CardRow)
            }
            Icon(
                painter = painterResource(R.drawable.ic_arrow_forward_gray),
                contentDescription = null,
                tint = colorResource(R.color.disabled_text_color),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

private val landingBannerIconModifier = Modifier.padding(top = 1.dp).size(16.dp)
private val landingTopBarContentPadding = PaddingValues(horizontal = 12.dp)
private val landingTopBarTitlePadding = PaddingValues(horizontal = 48.dp)
private val landingScreenContentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 30.dp)
private val landingBannerContentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
