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
    TELE_SUPPORT(R.string.tele_support),
}

/**
 * Programme groups offered in the chip row: NCDs and Tele Support for a CHCP, every group for an SK.
 */
internal fun dashboardProgrammeGroupsFor(isChcp: Boolean): List<DashboardProgrammeGroup> =
    if (isChcp) {
        listOf(DashboardProgrammeGroup.NCD, DashboardProgrammeGroup.TELE_SUPPORT)
    } else {
        DashboardProgrammeGroup.entries
    }

/**
 * Builds the Services KPI rows for the selected programme group.
 *
 * All shows every non-empty programme under a section heading, in the order
 * RMNCH, NCDs, EYE, CD, Tele Support. A single programme shows only its cards.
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
internal fun DashboardProgrammeGroups(
    groups: List<DashboardProgrammeGroup>,
    selectedGroup: DashboardProgrammeGroup,
    onGroupSelected: (DashboardProgrammeGroup) -> Unit,
) {
    dashboardChoiceRow(
        items = groups,
        selectedItem = selectedGroup,
        labelRes = { group -> group.labelRes },
        onItemSelected = onGroupSelected,
    )
}
