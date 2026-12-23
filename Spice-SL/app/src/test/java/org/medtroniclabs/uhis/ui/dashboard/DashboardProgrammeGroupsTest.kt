package org.medtroniclabs.uhis.ui.dashboard

import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardProgrammeGroupsTest {
    private fun card(key: String) = DashboardCardItem(key = key, title = key, count = "1")

    private val cardsByGroup =
        mapOf(
            DashboardProgrammeGroup.RMNCH to listOf(card("anc")),
            DashboardProgrammeGroup.NCD to listOf(card("ncd")),
            DashboardProgrammeGroup.EYE to emptyList(),
            DashboardProgrammeGroup.CD to listOf(card("cd")),
            DashboardProgrammeGroup.TELE_SUPPORT to listOf(card("calls")),
        )

    @Test
    fun allShowsEveryNonEmptyProgrammeUnderHeadingsWithTeleSupportLast() {
        val rows = dashboardRowsForSelection(DashboardProgrammeGroup.ALL, cardsByGroup) { it.name }

        assertEquals(
            listOf(
                DashboardRow.Heading("RMNCH"),
                DashboardRow.Card(card("anc")),
                DashboardRow.Heading("NCD"),
                DashboardRow.Card(card("ncd")),
                DashboardRow.Heading("CD"),
                DashboardRow.Card(card("cd")),
                DashboardRow.Heading("TELE_SUPPORT"),
                DashboardRow.Card(card("calls")),
            ),
            rows,
        )
    }

    @Test
    fun chcpIsOfferedNcdThenTeleSupport() {
        assertEquals(
            listOf(DashboardProgrammeGroup.NCD, DashboardProgrammeGroup.TELE_SUPPORT),
            dashboardProgrammeGroupsFor(isChcp = true),
        )
    }

    @Test
    fun skIsOfferedEveryGroupStartingWithAllAndRmnch() {
        assertEquals(DashboardProgrammeGroup.entries, dashboardProgrammeGroupsFor(isChcp = false))
        assertEquals(DashboardProgrammeGroup.RMNCH, dashboardProgrammeGroupsFor(isChcp = false).first { it != DashboardProgrammeGroup.ALL })
    }

    @Test
    fun teleSupportShowsOnlyItsCardsWithoutHeading() {
        val rows = dashboardRowsForSelection(DashboardProgrammeGroup.TELE_SUPPORT, cardsByGroup) { it.name }

        assertEquals(listOf(DashboardRow.Card(card("calls"))), rows)
    }
}
