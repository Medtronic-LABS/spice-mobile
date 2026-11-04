package org.medtroniclabs.uhis.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.ImmutableList
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.ui.theme.SpiceTextStyles

private val FieldShape = RoundedCornerShape(4.dp)

/**
 * A clickable input field displaying a date selection with a label and calendar icon.
 *
 * @param label The header text displayed above the field.
 * @param date The formatted date string to display inside the field.
 * @param onClick Callback invoked when the user taps on the field.
 * @param modifier Optional [Modifier] for customizing layout behavior.
 */
@Composable
fun DateField(
    label: String,
    date: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            color = colorResource(R.color.table_title),
            fontSize = 16.sp,
        )
        Spacer(modifier = Modifier.size(dimensionResource(R.dimen._8sdp)))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(FieldShape)
                .background(colorResource(R.color.white))
                .border(
                    width = dimensionResource(R.dimen._1sdp),
                    color = colorResource(R.color.edittext_stroke),
                    shape = FieldShape,
                ).clickable(role = Role.Button, onClick = onClick)
                .padding(
                    horizontal = dimensionResource(R.dimen._12sdp),
                    vertical = dimensionResource(R.dimen._10sdp),
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = date,
                color = colorResource(R.color.secondary_black),
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Image(
                painter = painterResource(R.drawable.dashboard_calendar),
                contentDescription = stringResource(R.string.select_date),
                modifier = Modifier.size(dimensionResource(R.dimen._24sdp)),
            )
        }
    }
}

@Composable
fun <T> SpiceDropdownField(
    label: String,
    placeholder: String,
    selected: T?,
    options: ImmutableList<T>,
    onSelected: (T) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    required: Boolean = false,
    enabled: Boolean = true,
    errorText: String? = null,
    optionLabel: @Composable (T) -> String = { it.toString() },
) {
    var expanded by remember { mutableStateOf(false) }
    var fieldWidthPx by remember { mutableIntStateOf(0) }
    val isActive = enabled && options.isNotEmpty()
    val text = selected?.let { optionLabel(it) } ?: placeholder
    val strokeColor = colorResource(R.color.edittext_stroke)
    val disabledColor = colorResource(R.color.disabled_text_color)
    val valueColor =
        when {
            !isActive -> disabledColor
            selected == null -> strokeColor
            else -> MaterialTheme.colorScheme.onSurface
        }
    val surfaceColor = MaterialTheme.colorScheme.surface

    Column(modifier = modifier) {
        Text(
            text =
                buildAnnotatedString {
                    append(label)
                    if (required) withStyle(SpanStyle(color = MaterialTheme.colorScheme.secondary)) { append(" *") }
                },
            style = SpiceTextStyles.FieldLabel,
        )
        Spacer(modifier = Modifier.size(6.dp))
        Box {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .onSizeChanged { fieldWidthPx = it.width }
                        .clip(FieldShape)
                        .background(if (isActive) surfaceColor else colorResource(R.color.edittext_stroke_50t))
                        .border(1.dp, strokeColor, FieldShape)
                        .clickable(enabled = isActive, role = Role.DropdownList) { expanded = true }
                        .padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = text,
                    color = valueColor,
                    style = SpiceTextStyles.FieldValue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_down),
                    contentDescription = null,
                    tint = if (isActive) strokeColor else disabledColor,
                    modifier = Modifier.size(18.dp),
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                shape = FieldShape,
                modifier =
                    Modifier
                        .width(with(LocalDensity.current) { fieldWidthPx.toDp() })
                        .heightIn(max = 280.dp)
                        .background(surfaceColor),
            ) {
                options.forEach { option ->
                    key(option) {
                        DropdownMenuItem(
                            text = { Text(optionLabel(option), style = SpiceTextStyles.FieldValue) },
                            onClick = {
                                expanded = false
                                onSelected(option)
                            },
                        )
                    }
                }
            }
        }
        if (errorText != null) {
            Spacer(modifier = Modifier.size(4.dp))
            Text(
                text = errorText,
                color = colorResource(R.color.text_label_color),
                style = SpiceTextStyles.FieldValue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
