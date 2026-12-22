package org.medtroniclabs.uhis.workflow

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** E4-5 (UHIS-3221): what the registry makes of a manifest, and what it does without one. */
class WorkflowRegistryTest {
    @Test
    fun coldStartRestoresConfiguredChildScheduleBeforeItIsRead() =
        runBlocking {
            var reads = 0
            val manifest = """{"slug":"rmnch","roles":{},"dashboard":{},
            "rules":{"childVisitSchedule":[{"fromMonth":0,"toMonth":6,"nextAtMonth":7}]}}"""
            repeat(2) {
                WorkflowRegistry.ensureLoaded {
                    reads++
                    listOf("rmnch" to manifest) to true
                }
            }
            assertEquals(1, reads)
            assertEquals(7, VisitRules.childVisitSchedule().single().nextAtMonth)
        }

    @Test
    fun coldStartWithNoEnabledManifestsDoesNotOfferBuiltInListFilters() =
        runBlocking {
            WorkflowRegistry.ensureLoaded { emptyList<Pair<String?, String?>>() to true }
            assertEquals(
                listOf(org.medtroniclabs.uhis.model.services.ServiceStaticFilter.ALL_MEMBERS),
                org.medtroniclabs.uhis.ui.services.ServiceFilterGating.forMemberSearch(
                    WorkflowRegistry.enabledCapabilities(),
                    WorkflowRegistry.usesManifests(),
                ),
            )
        }

    @Test
    fun configRefreshWinsOverAnOlderColdStartRead() =
        runBlocking {
            val reading = CompletableDeferred<Unit>()
            val release = CompletableDeferred<Unit>()
            val restore = async {
                WorkflowRegistry.ensureLoaded {
                    reading.complete(Unit)
                    release.await()
                    listOf("ncd" to ncd) to true
                }
            }
            reading.await()
            WorkflowRegistry.refresh(emptyList(), manifestsProvided = true)
            release.complete(Unit)
            restore.await()
            assertTrue(WorkflowRegistry.usesManifests())
            assertFalse(WorkflowRegistry.isEnabled("ncd"))
        }

    private val ncd =
        """{"slug":"ncd","roles":{"tile":["SK","NURSE","FUTURE_ROLE"],"dashboard":["SK"],"listFilters":[]},
           "dashboard":{"group":"NCD","cardIds":["a","b"]},"listFilters":["NCD_SERVICES"],"futureKey":{"x":1}}"""

    @After
    fun reset() = WorkflowRegistry.clear()

    @Test
    fun parsesRolesCardsAndFiltersAndIgnoresUnknownRolesAndKeys() {
        val caps = WorkflowRegistry.parse(ncd)!!

        assertEquals("ncd", caps.slug)
        assertEquals(setOf(WorkflowRole.SK, WorkflowRole.NURSE), caps.tileRoles)
        assertEquals(setOf(WorkflowRole.SK), caps.dashboardRoles)
        assertTrue(caps.listFilterRoles.isEmpty())
        assertEquals("NCD", caps.dashboardGroup)
        assertEquals(listOf("a", "b"), caps.dashboardCardIds)
        assertEquals(listOf("NCD_SERVICES"), caps.listFilters)
    }

    @Test
    fun absentOrBrokenManifestIsNull() {
        assertNull(WorkflowRegistry.parse(null))
        assertNull(WorkflowRegistry.parse(""))
        assertNull(WorkflowRegistry.parse("not json"))
        assertNull(WorkflowRegistry.parse("""{"slug":"x"}"""))
    }

    @Test
    fun workflowWithoutManifestIsEnabledWithNoCapabilities() {
        assertFalse(WorkflowRegistry.isLoaded)
        WorkflowRegistry.refresh(listOf("ncd" to ncd, "Other_Services" to null))

        assertTrue(WorkflowRegistry.isLoaded)
        assertTrue(WorkflowRegistry.isEnabled("NCD"))
        assertTrue(WorkflowRegistry.isEnabled("other_services"))
        assertNull(WorkflowRegistry.capabilities("other_services"))
        assertFalse(WorkflowRegistry.isEnabled("cataract"))
    }

    @Test
    fun refreshReplacesThePreviousState() {
        WorkflowRegistry.refresh(listOf("ncd" to ncd))
        WorkflowRegistry.refresh(listOf("eye_care" to null))

        assertFalse(WorkflowRegistry.isEnabled("ncd"))
        assertNull(WorkflowRegistry.capabilities("ncd"))
        assertTrue(WorkflowRegistry.isEnabled("eye_care"))
    }

    @Test
    fun manifestListSentButEmpty_meansManifestModeWithNothingEnabled() {
        WorkflowRegistry.refresh(emptyList(), manifestsProvided = true)

        assertTrue(WorkflowRegistry.usesManifests())
        assertTrue(WorkflowRegistry.enabledCapabilities().isEmpty())
    }

    @Test
    fun noManifestListFromServer_staysInLegacyMode() {
        WorkflowRegistry.refresh(listOf("ncd" to null))

        assertFalse(WorkflowRegistry.usesManifests())
    }

    @Test
    fun aUsableManifestTurnsManifestModeOn_evenWhenTheCallerCouldNotSay() {
        WorkflowRegistry.refresh(listOf("ncd" to ncd))

        assertTrue(WorkflowRegistry.usesManifests())
    }

    @Test
    fun notLoadedIsNotManifestMode() {
        assertFalse(WorkflowRegistry.usesManifests())
    }
}
