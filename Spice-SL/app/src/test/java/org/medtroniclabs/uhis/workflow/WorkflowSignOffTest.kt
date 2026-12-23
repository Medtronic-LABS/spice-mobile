package org.medtroniclabs.uhis.workflow

import com.google.gson.Gson
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.medtroniclabs.uhis.data.ClinicalWorkflow
import org.medtroniclabs.uhis.repo.WorkflowMenuPolicy
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.dashboard.DashboardGateContext
import org.medtroniclabs.uhis.ui.dashboard.DashboardGating
import org.medtroniclabs.uhis.ui.services.ServiceFilterGating

/**
 * Sign-off for "one switch per workflow" (E4-8, UHIS-3227): on the default setup (every workflow ticked) the
 * manifests change nothing a user can see.
 */
class WorkflowSignOffTest {
    private enum class Role { SK, FO_PO, CHCP, NURSE }

    private val workflows = listOf(
        MenuConstants.RMNCH_MENU_ID,
        MenuConstants.FP_MENU_ID,
        MenuConstants.PREGNANT_WOMEN_PROFILE,
        MenuConstants.PREGNANCY_OUTCOME,
        MenuConstants.NCD_MENU_ID,
        MenuConstants.EYE_CARE_MENU_ID,
        MenuConstants.CATARACT_MENU_ID,
        MenuConstants.OTHER_SERVICES,
    )

    private val seed = JsonParser
        .parseString(javaClass.classLoader!!.getResource("workflow_manifests_seed.json")!!.readText())
        .asJsonObject

    private fun saved(
        role: Role,
        capabilities: Boolean,
    ) = workflows.filter {
        WorkflowMenuPolicy.shouldSave(
            ClinicalWorkflow(id = 1, name = it, moduleType = "ASSESSMENT", workflowName = it, countryId = 1, displayOrder = 1),
            isSk = role == Role.SK,
            isFoOrPo = role == Role.FO_PO,
            isChcp = role == Role.CHCP,
            capabilities = if (capabilities) WorkflowRegistry.parse(seed.get(it).toString()) else null,
        )
    }

    private fun cards(
        role: Role,
        ncd360: Boolean,
        capabilities: Boolean,
    ): List<String> {
        val tiles = saved(role, capabilities)
        val context = DashboardGateContext(
            isSk = role == Role.SK,
            isFoOrPo = role == Role.FO_PO,
            workflowSlugsLower = tiles.map { it.lowercase() }.toSet(),
            isNcd360Facility = ncd360,
            isChcp = role == Role.CHCP,
            capabilities = if (capabilities) tiles.mapNotNull { WorkflowRegistry.parse(seed.get(it).toString()) } else emptyList(),
        )
        return DashboardGating.GATED_CARDS.filter { DashboardGating.isCardVisible(it, context) }.sorted()
    }

    private fun filters(
        role: Role,
        capabilities: Boolean,
    ): Pair<List<String>, List<String>> {
        val caps = if (capabilities) saved(role, true).mapNotNull { WorkflowRegistry.parse(seed.get(it).toString()) } else emptyList()
        val services = when (role) {
            Role.SK, Role.FO_PO -> ServiceFilterGating.forServices(false, isFoPo = role == Role.FO_PO, isSk = role == Role.SK, capabilities = caps)
            else -> emptyList()
        }
        val search = if (role == Role.FO_PO) ServiceFilterGating.forMemberSearch(caps) else emptyList()
        return services.map { it.name } to search.map { it.name }
    }

    @Test
    fun defaultSetupChangesNothingAUserCanSee() {
        val differences = mutableListOf<String>()
        Role.values().forEach { role ->
            if (saved(role, false) != saved(role, true)) differences += "$role tiles"
            listOf(true, false).forEach { ncd360 ->
                if (cards(role, ncd360, false) != cards(role, ncd360, true)) differences += "$role cards ncd360=$ncd360"
            }
            val (builtInServices, builtInSearch) = filters(role, false)
            val (servicesNow, searchNow) = filters(role, true)
            if (builtInServices !=
                servicesNow
            ) {
                differences +=
                    "$role services filters: ${builtInServices - servicesNow.toSet()} removed, ${servicesNow - builtInServices.toSet()} added"
            }
            if (builtInSearch !=
                searchNow
            ) {
                differences +=
                    "$role member search filters: ${builtInSearch - searchNow.toSet()} removed, ${searchNow - builtInSearch.toSet()} added"
            }
        }
        assertEquals(emptyList<String>(), differences)
    }

    @Test
    fun nurseAndChcpHaveNoListFiltersAndTheSameCardsWhereTheyShareAWorkflow() {
        // Both reach the same dashboard; the only difference is a manifest one (Eye care is not a CHCP workflow).
        Role.values().filter { it == Role.CHCP || it == Role.NURSE }.forEach { assertEquals(emptyList<String>() to emptyList<String>(), filters(it, true)) }
        val chcp = cards(Role.CHCP, true, true)
        val nurse = cards(Role.NURSE, true, true)
        // The source-split presbyopia cards are SK-only, so Nurse sees just the eye care totals.
        val eye = listOf("total_eye_screening", "total_presbyopia_positive", "glasses_sold")
        // Tele Support shows the user's own calls, for SK and CHCP only.
        val teleSupport = listOf(
            "tele_total_calls",
            "tele_successful_calls",
            "tele_unsuccessful_calls",
            "tele_avg_call_duration",
            "tele_total_l2c",
        )
        assertEquals(chcp - teleSupport.toSet(), nurse - eye.toSet())
        assertEquals(eye.sorted(), (nurse - chcp.toSet()).sorted())
        assertEquals(teleSupport.sorted(), (chcp - nurse.toSet()).sorted())
    }

    /** What an app from before this work declares for the form-data response (copied from uhis-dev). */
    private data class OldFormResponse(
        val clinicalTools: List<ClinicalWorkflow>? = null,
        val id: Long,
    )

    @Test
    fun anOlderAppIgnoresTheNewManifestField() {
        val json =
            """{"id":1,"clinicalTools":[{"id":4,"name":"RMNCH","moduleType":"ASSESSMENT","workflowName":"rmnch","countryId":1,"displayOrder":1}],
               "workflowManifests":[{"clinicalWorkflowId":4,"manifestVersion":1,"manifest":{"slug":"rmnch"}}]}"""
        val old = Gson().fromJson(json, OldFormResponse::class.java)

        assertEquals(1L, old.id)
        assertNotNull(old.clinicalTools)
        assertEquals("rmnch", old.clinicalTools!!.single().workflowName)
    }
}
