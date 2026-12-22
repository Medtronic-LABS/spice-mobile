package org.medtroniclabs.uhis.workflow

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The `tile` block of a workflow manifest: published names per language and sub-module.
 */
class TileMetadataTest {
    private fun parse(json: String) = TileMetadata.parse(JsonParser.parseString(json))

    private val rmnch =
        """{"labels":{"en":"Maternal and Child Health","bn":"মা ও শিশু স্বাস্থ্য"},"iconKey":"rmnch",
           "subModules":{"ANC":{"labels":{"en":"Antenatal Care","bn":"প্রসবপূর্ব সেবা"},"iconKey":"antenatal_care"},
                         "PNC":{"labels":{"en":"Postnatal Care"}}}}"""

    @Test
    fun picksTheNameForTheUsersLanguage() {
        val anc = parse(rmnch)!!.look("anc")!!

        assertEquals("Antenatal Care", anc.label(translate = false))
        assertEquals("প্রসবপূর্ব সেবা", anc.label(translate = true))
        assertEquals("antenatal_care", anc.iconKey)
    }

    @Test
    fun missingBanglaFallsBackToEnglish() {
        assertEquals("Postnatal Care", parse(rmnch)!!.look("pncMother")!!.label(translate = true))
        assertEquals("Eye", parse("""{"labels":{"en":"Eye","bn":"  "}}""")!!.look(null)!!.label(translate = true))
    }

    @Test
    fun subModuleKeysMatchWhateverTheSpelling() {
        val tile = parse("""{"subModules":{"childhoodVisit":{"labels":{"en":"Child"}},"pncMother":{"labels":{"en":"Mother"}}}}""")!!

        assertEquals("Child", tile.look("pncChild")!!.label(translate = false))
        assertEquals("Mother", tile.look("PNC")!!.label(translate = false))
    }

    @Test
    fun undescribedSubModuleDoesNotTakeTheWorkflowName() {
        assertNull(parse(rmnch)!!.look("pncChild"))
        assertEquals("Maternal and Child Health", parse(rmnch)!!.look(null)!!.label(translate = false))
    }

    @Test
    fun malformedPartsAreSkipped() {
        assertNull(TileMetadata.parse(null))
        assertNull(parse("\"text\""))
        assertNull(parse("""{"labels":"text"}""")!!.look(null)!!.label(translate = false))
        assertNull(parse("""{"labels":{"en":null,"bn":5}}""")!!.look(null)!!.label(translate = true))
        assertNull(parse("""{"subModules":{"anc":"text"}}""")!!.look("anc"))
    }

    @Test
    fun badTileDoesNotDiscardTheManifest() {
        val manifest = """{"slug":"ncd","roles":{"tile":["SK"],"dashboard":[],"listFilters":[]},"tile":["bad"]}"""
        val capabilities = WorkflowRegistry.parse(manifest)

        assertNotNull(capabilities)
        assertNull(capabilities!!.tile)
        assertEquals(setOf(WorkflowRole.SK), capabilities.tileRoles)
    }
}
