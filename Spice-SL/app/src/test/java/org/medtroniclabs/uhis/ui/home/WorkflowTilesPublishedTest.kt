package org.medtroniclabs.uhis.ui.home

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.workflow.WorkflowRegistry

/**
 * Which published name and icon each tile takes from its manifest.
 */
class WorkflowTilesPublishedTest {
    private fun manifest(
        slug: String,
        tile: String,
    ) = """{"slug":"$slug","roles":{"tile":["SK"],"dashboard":[],"listFilters":[]},"tile":$tile}"""

    @After
    fun reset() = WorkflowRegistry.clear()

    @Test
    fun workflowTileUsesThePublishedNameEvenWithASubModule() {
        WorkflowRegistry.refresh(listOf("ncd" to manifest("ncd", """{"labels":{"en":"Chronic disease"}}""")))

        assertEquals("Chronic disease", WorkflowTiles.publishedLabel("ncd", "anything", translate = false))
    }

    @Test
    fun rmnchTileFollowsItsSubModule() {
        val tile = """{"labels":{"en":"RMNCH"},"subModules":{"anc":{"labels":{"en":"Antenatal"},"iconKey":"postnatal_care"}}}"""
        WorkflowRegistry.refresh(listOf("rmnch" to manifest("rmnch", tile)))

        assertEquals("Antenatal", WorkflowTiles.publishedLabel("rmnch", "anc", translate = false))
        assertNull(WorkflowTiles.publishedLabel("rmnch", "pncMother", translate = false))
        assertEquals(R.drawable.ic_po_pnc, WorkflowTiles.tile("rmnch", "anc")!!.icon)
    }

    @Test
    fun unpublishedTileKeepsItsBuiltInNameAndIcon() {
        WorkflowRegistry.refresh(listOf("ncd" to manifest("ncd", """{"iconKey":"not_an_icon"}""")))

        assertNull(WorkflowTiles.publishedLabel("ncd", null, translate = true))
        assertEquals(R.string.ncd, WorkflowTiles.tile("ncd", null)!!.label)
        assertEquals(R.drawable.ic_ncd_tool, WorkflowTiles.tile("ncd", null)!!.icon)
    }

    @Test
    fun refreshUsesNewNamesAndIconsWithoutKeepingRemovedTranslations() {
        WorkflowRegistry.refresh(
            listOf("ncd" to manifest("ncd", """{"labels":{"en":"Old name","bn":"পুরাতন নাম"},"iconKey":"eye_care"}""")),
        )
        assertEquals("পুরাতন নাম", WorkflowTiles.publishedLabel("ncd", null, translate = true))
        assertEquals(R.drawable.ic_eye_care, WorkflowTiles.tile("ncd", null)!!.icon)

        WorkflowRegistry.refresh(
            listOf("ncd" to manifest("ncd", """{"labels":{"en":"New name","bn":" "}}""")),
        )

        assertEquals("New name", WorkflowTiles.publishedLabel("ncd", null, translate = false))
        assertEquals("New name", WorkflowTiles.publishedLabel("ncd", null, translate = true))
        assertEquals(R.drawable.ic_ncd_tool, WorkflowTiles.tile("ncd", null)!!.icon)
    }
}
