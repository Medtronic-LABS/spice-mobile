package org.medtroniclabs.uhis.ui.transfer.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.ui.components.SpiceBottomActionBar
import org.medtroniclabs.uhis.ui.components.SuccessMark
import org.medtroniclabs.uhis.ui.theme.SpiceTextStyles

private val ResultCardShape = RoundedCornerShape(14.dp)
private val SearchShape = RoundedCornerShape(24.dp)
private val SummaryCardShape = RoundedCornerShape(14.dp)
private val searchContentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
private val successContentPadding = PaddingValues(horizontal = 30.dp, vertical = 30.dp)
private val successCardContentPadding = PaddingValues(16.dp)
private val successButtonContentPadding = PaddingValues(horizontal = 30.dp, vertical = 10.dp)
private val successButtonContainerPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
private val successButtonModifier =
    Modifier
        .fillMaxWidth()
        .padding(successButtonContainerPadding)
        .heightIn(min = 48.dp)

/**
 * Pill search used to filter a list that is already on screen.
 */
@Composable
fun TransferInListSearch(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val stroke = colorResource(R.color.edittext_stroke)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(SearchShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, stroke, SearchShape)
            .padding(searchContentPadding)
            .semantics { contentDescription = placeholder },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search_blue),
            contentDescription = stringResource(R.string.search),
            tint = stroke,
            modifier = Modifier.size(16.dp),
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = SpiceTextStyles.FieldValue.copy(fontSize = 13.sp),
            singleLine = true,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = SpiceTextStyles.FieldValue.copy(fontSize = 13.sp),
                            color = stroke,
                        )
                    }
                    inner()
                }
            },
        )
    }
}

/**
 * White result card: name on the first line, then label and value rows.
 */
@Composable
fun TransferResultCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        onClick = onClick,
        shape = ResultCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, colorResource(R.color.border_gray), ResultCardShape),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = content,
        )
    }
}

/**
 * Result title, in the same deep blue as the prototype name.
 */
@Composable
fun TransferResultName(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = colorResource(R.color.counselling_row_title),
        style = SpiceTextStyles.CardTitle.copy(fontSize = 14.sp),
        modifier = modifier,
    )
}

/**
 * One result row: a muted label and a bold value, with a fixed gap between them.
 */
@Composable
fun TransferLabeledValue(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text = label.trim(), style = resultRowStyle())
        Text(
            text = value,
            color = colorResource(R.color.counselling_row_title),
            style = resultRowStyle().copy(fontWeight = FontWeight.SemiBold),
        )
    }
}

/**
 * Centered empty list, with the search mark above the message.
 */
@Composable
fun TransferEmptyState(
    message: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 50.dp, start = 20.dp, end = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search_blue),
            contentDescription = stringResource(R.string.search),
            tint = colorResource(R.color.disabled_text_color),
            modifier = Modifier.size(54.dp),
        )
        Text(
            text = message,
            color = colorResource(R.color.blue_gray),
            style = SpiceTextStyles.CardRow.copy(fontSize = 13.sp, lineHeight = 20.sp),
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Success page shared by member and household transfer.
 * No top bar: a check, a centered title and message, then the summary, then Done.
 */
@Composable
fun TransferSuccessLayout(
    title: String,
    message: String,
    onDone: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(successContentPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SuccessMark()
                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = title,
                    color = colorResource(R.color.counselling_row_title),
                    style = SpiceTextStyles.CardTitle.copy(fontSize = 18.sp),
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = message,
                    color = colorResource(R.color.blue_gray),
                    style = SpiceTextStyles.CardRow.copy(fontSize = 13.sp, lineHeight = 20.8.sp),
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(18.dp))
                content()
            }
        }
        SpiceBottomActionBar(
            text = stringResource(R.string.done),
            onClick = onDone,
            buttonContentPadding = successButtonContentPadding,
            buttonModifier = successButtonModifier,
        )
    }
}

/**
 * Two-column summary card under a success message.
 */
@Composable
fun TransferSummaryCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = SummaryCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(successCardContentPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
    }
}

/**
 * One row of the success summary.
 * The right cell is omitted when [rightLabel] and [rightValue] are not provided.
 */
@Composable
fun TransferSummaryPair(
    leftLabel: String,
    leftValue: String,
    rightLabel: String? = null,
    rightValue: String? = null,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TransferSummaryCell(label = leftLabel, value = leftValue, modifier = Modifier.weight(1f))
        if (rightLabel != null && rightValue != null) {
            TransferSummaryCell(label = rightLabel, value = rightValue, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun TransferSummaryCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            color = colorResource(R.color.blue_gray),
            style = SpiceTextStyles.CardRow.copy(fontWeight = FontWeight.Medium, fontSize = 11.sp),
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            color = colorResource(R.color.counselling_row_title),
            style = SpiceTextStyles.CardTitle.copy(fontSize = 12.5.sp),
        )
    }
}

@Composable
private fun resultRowStyle() =
    SpiceTextStyles.CardRow.copy(
        color = colorResource(R.color.blue_gray),
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )
