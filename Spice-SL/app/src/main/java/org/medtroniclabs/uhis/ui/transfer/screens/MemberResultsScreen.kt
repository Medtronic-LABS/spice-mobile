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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.ui.components.SpiceClickableCard
import org.medtroniclabs.uhis.ui.components.SpiceScreenScaffold
import org.medtroniclabs.uhis.ui.components.SpiceStepProgressIndicator
import org.medtroniclabs.uhis.ui.theme.SpiceTextStyles
import org.medtroniclabs.uhis.ui.transfer.model.TransferMember
import org.medtroniclabs.uhis.ui.transfer.viewmodel.TransferViewModel

private val FieldShape = RoundedCornerShape(4.dp)
private val resultsTopBarContentPadding = PaddingValues(horizontal = 12.dp)
private val resultsTopBarTitlePadding = PaddingValues(horizontal = 48.dp)
private val resultsScreenContentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 30.dp)

/**
 * Members returned for the village chosen on the search filters screen.
 * Choosing a row opens that member's details.
 */
@Composable
fun MemberResultsScreen(
    viewModel: TransferViewModel,
    onMemberSelected: () -> Unit,
    onBack: () -> Unit,
) {
    MemberResultsContent(
        query = viewModel.listQuery,
        onQueryChange = viewModel::updateListQuery,
        members = viewModel.visibleMembers,
        onMemberClick = { member ->
            viewModel.selectMember(member)
            onMemberSelected()
        },
        onBack = onBack,
    )
}

@Composable
internal fun MemberResultsContent(
    query: String,
    onQueryChange: (String) -> Unit,
    members: List<TransferMember>,
    onMemberClick: (TransferMember) -> Unit,
    onBack: () -> Unit,
) {
    SpiceScreenScaffold(
        title = stringResource(R.string.transfer_members_found),
        onBack = onBack,
        topBarContentPadding = resultsTopBarContentPadding,
        topBarTitlePadding = resultsTopBarTitlePadding,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(resultsScreenContentPadding),
        ) {
            SpiceStepProgressIndicator(totalSteps = 5, currentStep = 2)
            Spacer(modifier = Modifier.height(20.dp))
            ResultSearchField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = stringResource(R.string.transfer_filter_member),
            )
            Spacer(modifier = Modifier.height(14.dp))
            if (members.isEmpty()) {
                ResultEmptyState(message = stringResource(R.string.transfer_no_members))
            } else {
                LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    items(members, key = { it.nid }) { member ->
                        ResultCard(onClick = { onMemberClick(member) }) {
                            Row {
                                Text(
                                    text = member.name,
                                    style = SpiceTextStyles.CardTitle,
                                    modifier = Modifier.weight(1f),
                                )
                                if (member.isExternal) {
                                    ResultBadge(text = stringResource(R.string.external_member))
                                }
                            }
                            BoldValue(
                                label = stringResource(R.string.transfer_household_head_prefix),
                                value = member.householdHead,
                            )
                            BoldValue(
                                label = stringResource(R.string.transfer_ss_sk_prefix, member.ss),
                                value = member.sk,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultCard(
    onClick: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    SpiceClickableCard(onClick = onClick) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            content = content,
        )
    }
}

@Composable
private fun BoldValue(
    label: String,
    value: String,
) {
    Text(
        text =
            buildAnnotatedString {
                append(label)
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) {
                    append(value)
                }
            },
        style = SpiceTextStyles.CardRow,
    )
}

@Composable
private fun ResultBadge(text: String) {
    Text(
        text = text,
        color = colorResource(R.color.moderate_risk_color),
        style = SpiceTextStyles.FieldLabel.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
        modifier =
            Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(colorResource(R.color.text_bg_color))
                .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
private fun ResultSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
) {
    val stroke = colorResource(R.color.edittext_stroke)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(FieldShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, stroke, FieldShape)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .semantics { contentDescription = placeholder },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search_blue),
            contentDescription = stringResource(R.string.search),
            tint = stroke,
            modifier = Modifier.size(18.dp),
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = SpiceTextStyles.FieldValue,
            singleLine = true,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text(text = placeholder, style = SpiceTextStyles.FieldValue, color = stroke)
                    }
                    inner()
                }
            },
        )
    }
}

@Composable
private fun ResultEmptyState(message: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search_blue),
            contentDescription = stringResource(R.string.search),
            tint = colorResource(R.color.disabled_text_color),
            modifier = Modifier.size(42.dp),
        )
        Text(text = message, style = SpiceTextStyles.CardRow, textAlign = TextAlign.Center)
    }
}
