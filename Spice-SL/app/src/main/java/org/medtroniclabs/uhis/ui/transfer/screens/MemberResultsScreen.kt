package org.medtroniclabs.uhis.ui.transfer.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.ui.components.SpiceScreenScaffold
import org.medtroniclabs.uhis.ui.components.SpiceStepProgressIndicator
import org.medtroniclabs.uhis.ui.theme.SpiceTextStyles
import org.medtroniclabs.uhis.ui.transfer.model.TransferMember
import org.medtroniclabs.uhis.ui.transfer.viewmodel.MemberResultsViewModel

private val resultsTopBarContentPadding = PaddingValues(horizontal = 12.dp)
private val resultsTopBarTitlePadding = PaddingValues(horizontal = 48.dp)
private val resultsScreenContentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 30.dp)

/**
 * Members returned for the village chosen on the search filters screen.
 * Choosing a row opens that member's details.
 */
@Composable
fun MemberResultsScreen(
    viewModel: MemberResultsViewModel,
    onMemberSelected: () -> Unit,
    onBack: () -> Unit,
) {
    val listQuery by viewModel.listQuery.collectAsStateWithLifecycle()
    val members = viewModel.members.collectAsLazyPagingItems()
    MemberResultsContent(
        query = listQuery,
        onQueryChange = viewModel::updateListQuery,
        members = members,
        onMemberClick = { member ->
            viewModel.selectMember(member)
            onMemberSelected()
        },
        onBack = onBack,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemberResultsContent(
    query: String,
    onQueryChange: (String) -> Unit,
    members: LazyPagingItems<TransferMember>,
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
            modifier = Modifier
                .fillMaxSize()
                .padding(resultsScreenContentPadding),
        ) {
            SpiceStepProgressIndicator(totalSteps = 5, currentStep = 2)
            Spacer(modifier = Modifier.height(20.dp))
            TransferInListSearch(
                value = query,
                onValueChange = onQueryChange,
                placeholder = stringResource(R.string.transfer_filter_member),
            )
            Spacer(modifier = Modifier.height(14.dp))
            if (members.itemCount == 0 && members.loadState.refresh is LoadState.Loading) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (members.itemCount == 0) {
                TransferEmptyState(message = stringResource(R.string.transfer_no_members))
            } else {
                LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    itemsIndexed(
                        items = members.itemSnapshotList.items,
                        key = { _, member -> member.id },
                    ) { index, _ ->
                        val member = members[index] ?: return@itemsIndexed
                        TransferResultCard(onClick = { onMemberClick(member) }) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TransferResultName(text = member.name, modifier = Modifier.weight(1f))
                                if (member.isExternal) {
                                    ExternalMemberBadge(text = stringResource(R.string.external_member))
                                }
                            }
                            TransferLabeledValue(
                                label = stringResource(R.string.transfer_household_head_prefix),
                                value = member.householdHead,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                TransferLabeledValue(
                                    label = stringResource(R.string.transfer_ss_label),
                                    value = member.ss,
                                )
                                Text(
                                    text = stringResource(R.string.dot),
                                    style = SpiceTextStyles.CardRow.copy(
                                        color = colorResource(R.color.blue_gray),
                                        fontSize = 12.sp,
                                    ),
                                )
                                TransferLabeledValue(
                                    label = stringResource(R.string.transfer_sk_label),
                                    value = member.sk,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    if (members.loadState.append is LoadState.Loading) {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExternalMemberBadge(text: String) {
    Text(
        text = text,
        color = colorResource(R.color.moderate_risk_color),
        style = SpiceTextStyles.FieldLabel.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(colorResource(R.color.text_bg_color))
            .padding(horizontal = 7.dp, vertical = 3.dp),
    )
}
