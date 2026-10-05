package org.medtroniclabs.uhis.ui.dashboard

import androidx.compose.runtime.Composable
import org.medtroniclabs.uhis.R

internal enum class DashboardProgrammeGroup(
    val labelRes: Int,
) {
    ALL(R.string.dashboard_programme_all),
    RMNCH(R.string.dashboard_programme_rmnch),
    NCD(R.string.dashboard_programme_ncds),
    EYE(R.string.dashboard_programme_eye),
    CD(R.string.dashboard_programme_cd),
}

/**
 * Builds the Services KPI rows for the selected programme group.
 *
 * All shows every non-empty programme under a section heading, in the order
 * RMNCH, NCDs, EYE, CD. A single programme shows only its cards.
 */
internal fun dashboardRowsForSelection(
    selected: DashboardProgrammeGroup,
    cardsByGroup: Map<DashboardProgrammeGroup, List<DashboardCardItem>>,
    headingTitle: (DashboardProgrammeGroup) -> String,
): List<DashboardRow> {
    val groups =
        if (selected == DashboardProgrammeGroup.ALL) {
            DashboardProgrammeGroup.entries.filter { it != DashboardProgrammeGroup.ALL }
        } else {
            listOf(selected)
        }
    return buildList {
        for (group in groups) {
            val cards = cardsByGroup[group].orEmpty()
            if (cards.isEmpty()) continue
            if (selected == DashboardProgrammeGroup.ALL) {
                add(DashboardRow.Heading(headingTitle(group)))
            }
            cards.forEach { add(DashboardRow.Card(it)) }
        }
    }
}

@Composable
internal fun dashboardProgrammeGroups(
    selectedGroup: DashboardProgrammeGroup,
    onGroupSelected: (DashboardProgrammeGroup) -> Unit,
) {
    dashboardChoiceRow(
        items = DashboardProgrammeGroup.entries,
        selectedItem = selectedGroup,
        labelRes = { group -> group.labelRes },
        onItemSelected = onGroupSelected,
    )
}
