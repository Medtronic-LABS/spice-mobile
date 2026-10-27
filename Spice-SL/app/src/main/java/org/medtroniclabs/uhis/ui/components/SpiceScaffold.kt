package org.medtroniclabs.uhis.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.ui.theme.SpiceTextStyles

private val StepShape = RoundedCornerShape(2.dp)
private val ActionButtonShape = RoundedCornerShape(4.dp)

@Composable
fun SpiceScreenScaffold(
    title: String,
    onBack: () -> Unit,
    topBarContentPadding: PaddingValues,
    topBarTitlePadding: PaddingValues,
    modifier: Modifier = Modifier,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .imePadding(),
    ) {
        SpiceTopAppBar(
            title = title,
            onBack = onBack,
            contentPadding = topBarContentPadding,
            titlePadding = topBarTitlePadding,
        )
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) { content() }
        if (bottomBar != null) {
            bottomBar()
        } else {
            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}

@Composable
private fun SpiceTopAppBar(
    title: String,
    onBack: () -> Unit,
    contentPadding: PaddingValues,
    titlePadding: PaddingValues,
) {
    Surface(color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier =
                Modifier
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .height(56.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_back_arrow),
                contentDescription = stringResource(R.string.arrow_back),
                tint = Color.Unspecified,
                modifier =
                    Modifier
                        .align(Alignment.CenterStart)
                        .wrapContentSize(align = Alignment.CenterStart, unbounded = true)
                        .clickable(role = Role.Button, onClick = onBack)
                        .padding(
                            horizontal = dimensionResource(R.dimen._20sdp),
                            vertical = dimensionResource(R.dimen._20sdp),
                        ).size(
                            width = dimensionResource(R.dimen._14sdp),
                            height = dimensionResource(R.dimen._18sdp),
                        ),
            )
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onPrimary,
                style = SpiceTextStyles.TopBarTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .align(Alignment.Center)
                        .padding(contentPadding)
                        .padding(titlePadding)
                        .semantics { heading() },
            )
        }
    }
}

@Composable
fun SpiceStepProgressIndicator(
    totalSteps: Int,
    currentStep: Int,
    modifier: Modifier = Modifier,
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = colorResource(R.color.edittext_stroke)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(totalSteps) { index ->
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(StepShape)
                        .background(if (index < currentStep) activeColor else inactiveColor),
            )
        }
    }
}

@Composable
fun SpiceSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = remember(text) { text.uppercase() },
        style = SpiceTextStyles.SectionLabel,
        modifier = modifier.semantics { heading() },
    )
}

@Composable
fun SpiceBottomActionBar(
    text: String,
    onClick: () -> Unit,
    buttonContentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    buttonModifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Surface(color = MaterialTheme.colorScheme.surface, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            HorizontalDivider(color = colorResource(R.color.divider_color))
            Button(
                onClick = onClick,
                enabled = enabled,
                modifier = buttonModifier,
                shape = ActionButtonShape,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = colorResource(R.color.button_disabled),
                    ),
                contentPadding = buttonContentPadding,
            ) {
                Text(text = text, style = SpiceTextStyles.Button)
            }
        }
    }
}

@Composable
fun SpiceScrollableColumn(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding),
        content = content,
    )
}
