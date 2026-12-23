package org.medtroniclabs.uhis.workflow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medtroniclabs.uhis.data.ClinicalWorkflow
import org.medtroniclabs.uhis.repo.WorkflowMenuPolicy
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.dashboard.DashboardGateContext
import org.medtroniclabs.uhis.ui.dashboard.DashboardGating
import org.medtroniclabs.uhis.ui.services.ServiceFilterGating
import org.medtroniclabs.uhis.workflow.WorkflowRegistry
import java.io.File

/**
 * Regression harness for "one switch per workflow" (E4-2, UHIS-3212). Records, for SK, FO/PO, CHCP and
 * Nurse, against every combination of ticked UHIS workflows, what the handset shows today:
 *
 * - tiles: the workflows [WorkflowMenuPolicy.shouldSave] keeps for the role (the real policy);
 * - dashboard cards: [DashboardGating] given those workflows;
 * - list filters: [ServiceFilterGating] for the role.
 *
 * The result is compared with `workflow_gating_snapshot.txt`, recorded from the code as it was before the
 * manifest work. A later story that changes behaviour on purpose (for example, unticking RMNCH hiding its
 * cards) must show up as a reviewed diff of that file; anything else changing is a regression.
 *
 * To re-record after an intended change: `UPDATE_SNAPSHOT=1 ./gradlew :app:testDevDebugUnitTest --tests
 * "*WorkflowGatingSnapshotTest"`, then review the diff.
 */
class WorkflowGatingSnapshotTest {
    private enum class Role { SK, FO_PO, CHCP, NURSE }

    /** The nine UHIS workflows in the manifest seed minus the three not yet researched (see the Tech Spec appendix). */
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

    private fun tiles(
        role: Role,
        ticked: List<String>,
    ): List<String> =
        ticked.filter {
            WorkflowMenuPolicy.shouldSave(
                ClinicalWorkflow(id = 1, name = it, moduleType = "ASSESSMENT", workflowName = it, countryId = 1, displayOrder = 1),
                isSk = role == Role.SK,
                isFoOrPo = role == Role.FO_PO,
                isChcp = role == Role.CHCP,
            )
        }

    private fun cards(
        role: Role,
        tiles: List<String>,
        ncd360: Boolean = true,
    ): List<String> {
        val context = DashboardGateContext(
            isSk = role == Role.SK,
            isFoOrPo = role == Role.FO_PO,
            workflowSlugsLower = tiles.map { it.lowercase() }.toSet(),
            isNcd360Facility = ncd360,
            isChcp = role == Role.CHCP,
        )
        return DashboardGating.GATED_CARDS.filter { DashboardGating.isCardVisible(it, context) }.sorted()
    }

    /** Only SK (services list) and FO/PO (member search) have a filter dropdown; CHCP hides it and Nurse uses advanced search. */
    private fun filters(role: Role): List<String> =
        when (role) {
            Role.SK -> ServiceFilterGating.forServices(isExternalMember = false, isFoPo = false, isSk = true)
            Role.FO_PO -> ServiceFilterGating.forMemberSearch()
            else -> emptyList()
        }.map { it.name }

    private fun subsets(items: List<String>): List<List<String>> =
        (0 until (1 shl items.size)).map { mask -> items.filterIndexed { i, _ -> mask and (1 shl i) != 0 } }

    private fun snapshot(): String =
        buildString {
            appendLine("# Recorded from the code before the manifest work (E4-2). See WorkflowGatingSnapshotTest.")
            appendLine("# workflows: ${workflows.joinToString(",")}")
            Role.values().forEach { role ->
                val outcomes = LinkedHashMap<String, Int>()
                val lines = mutableListOf<String>()
                subsets(workflows).forEach { ticked ->
                    val tiles = tiles(role, ticked)
                    val outcome = "cards=${cards(role, tiles).joinToString(",")} | filters=${filters(role).joinToString(",")}"
                    val id = outcomes.getOrPut(outcome) { outcomes.size + 1 }
                    lines += "ticked=${ticked.joinToString(",")} -> tiles=${tiles.joinToString(",")} outcome=$id"
                }
                appendLine()
                appendLine("## $role")
                outcomes.forEach { (outcome, id) -> appendLine("outcome $id: $outcome") }
                val allTicked = tiles(role, workflows)
                appendLine("non-NCD-360 facility, everything ticked: cards=${cards(role, allTicked, ncd360 = false).joinToString(",")}")
                lines.forEach { appendLine(it) }
            }
        }

    @Test
    fun matchesTheRecordedSnapshot() {
        val actual = snapshot()
        val file = File("src/test/resources/workflow_gating_snapshot.txt")
        if (System.getenv("UPDATE_SNAPSHOT") == "1") {
            file.writeText(actual)
            return
        }
        val expected = javaClass.classLoader!!.getResource("workflow_gating_snapshot.txt")!!.readText()
        assertEquals("Behaviour differs from the recorded snapshot; re-record only if the change is intended", expected, actual)
    }

    @Test
    fun theRecordingCoversEveryRoleAndEveryCombination() {
        val text = snapshot()
        Role.values().forEach { assertTrue("missing $it", text.contains("## $it")) }
        assertEquals(Role.values().size * (1 shl workflows.size), text.lines().count { it.startsWith("ticked=") })
    }

    @Test
    fun manifestRolesGiveTheSameTilesAsTheBuiltInRules() {
        // E4-5 (UHIS-3221): the seeded manifests (workflow_manifests_seed.json, same as UHIS-3213) must keep every
        // role's tiles exactly as the built-in WorkflowMenuPolicy rules gave them, for every ticked combination.
        val seed = com.google.gson.JsonParser
            .parseString(
                javaClass.classLoader!!.getResource("workflow_manifests_seed.json")!!.readText(),
            ).asJsonObject
        Role.values().forEach { role ->
            subsets(workflows).forEach { ticked ->
                val fromManifest = ticked.filter {
                    WorkflowMenuPolicy.shouldSave(
                        ClinicalWorkflow(id = 1, name = it, moduleType = "ASSESSMENT", workflowName = it, countryId = 1, displayOrder = 1),
                        isSk = role == Role.SK,
                        isFoOrPo = role == Role.FO_PO,
                        isChcp = role == Role.CHCP,
                        capabilities = WorkflowRegistry.parse(seed.get(it).toString()),
                    )
                }
                assertEquals("$role $ticked", tiles(role, ticked), fromManifest)
            }
        }
    }

    private val seed by lazy {
        com.google.gson.JsonParser
            .parseString(javaClass.classLoader!!.getResource("workflow_manifests_seed.json")!!.readText())
            .asJsonObject
    }

    /** E4-6 (UHIS-3224): the cards when the server sent manifests, for the workflows saved as [tiles]. */
    private fun manifestCards(
        role: Role,
        tiles: List<String>,
        ncd360: Boolean = true,
    ): List<String> {
        val context = DashboardGateContext(
            isSk = role == Role.SK,
            isFoOrPo = role == Role.FO_PO,
            workflowSlugsLower = tiles.map { it.lowercase() }.toSet(),
            isNcd360Facility = ncd360,
            isChcp = role == Role.CHCP,
            capabilities = tiles.mapNotNull { WorkflowRegistry.parse(seed.get(it).toString()) },
        )
        return DashboardGating.GATED_CARDS.filter { DashboardGating.isCardVisible(it, context) }.sorted()
    }

    @Test
    fun manifestCardsMatchTheBuiltInRulesWhenEveryWorkflowIsTicked() {
        // The default setup: nothing changes for any role, in an NCD-360 and a non-NCD-360 facility.
        Role.values().forEach { role ->
            listOf(true, false).forEach { ncd360 ->
                val saved = tiles(role, workflows)
                assertEquals("$role ncd360=$ncd360", cards(role, saved, ncd360), manifestCards(role, saved, ncd360))
            }
        }
    }

    @Test
    fun unticking_rmnch_now_hides_the_rmnch_cards_for_sk_but_keeps_the_other_workflows_cards() {
        // The behaviour change on purpose (release note in E4-8). RMNCH owns these cards; family planning, pregnant
        // women registration, pregnancy outcome and other services keep theirs.
        val all = manifestCards(Role.SK, tiles(Role.SK, workflows))
        val withoutRmnch = manifestCards(Role.SK, tiles(Role.SK, workflows - MenuConstants.RMNCH_MENU_ID))
        val rmnchOwned =
            listOf(
                "anc",
                "pw_registered_within_3_months_anc",
                "anc_3_plus",
                "pnc_within_72_hours",
                "pnc_after_72_hours",
                "high_risk_pregnant_women",
                "child_visit",
                "household_registered",
            )
        assertEquals(all.filterNot { it in rmnchOwned }, withoutRmnch)
        assertTrue(rmnchOwned.all { it in all })
        assertTrue("family_planning" in withoutRmnch && "pregnancy_outcome" in withoutRmnch && "other_services" in withoutRmnch)
    }

    @Test
    fun unticking_ncd_now_hides_the_ncd_cards_even_for_fo_po() {
        val withoutNcd = manifestCards(Role.FO_PO, tiles(Role.FO_PO, workflows - MenuConstants.NCD_MENU_ID))
        val ncdOwned = listOf("ncd_screening_first_service", "ncd_referred_followup", "ncd_follow_up_assessment", "total_ncd_services", "linked_to_care")
        assertTrue(withoutNcd.none { it in ncdOwned })
        // The built-in rules showed them regardless.
        assertTrue(cards(Role.FO_PO, tiles(Role.FO_PO, workflows - MenuConstants.NCD_MENU_ID)).any { it == "total_ncd_services" })
    }

    @Test
    fun withNoManifestAtAllTheBuiltInRulesApply() {
        // An older server sends none; so does a facility with nothing ticked. Both keep today's behaviour.
        Role.values().forEach { assertEquals("$it", cards(it, emptyList()), manifestCards(it, emptyList())) }
    }

    private fun capabilitiesOf(tiles: List<String>) = tiles.mapNotNull { WorkflowRegistry.parse(seed.get(it).toString()) }

    private fun servicesFilters(
        role: Role,
        tiles: List<String>,
        external: Boolean = false,
    ) = ServiceFilterGating
        .forServices(external, isFoPo = role == Role.FO_PO, isSk = role == Role.SK, capabilities = capabilitiesOf(tiles))
        .map { it.name }

    private fun legacyServicesFilters(role: Role) = ServiceFilterGating.forServices(false, isFoPo = role == Role.FO_PO, isSk = role == Role.SK).map { it.name }

    @Test
    fun manifestFiltersMatchTheBuiltInRulesWhenEveryWorkflowIsTicked_exceptOtherServicesForFoPo() {
        // E4-7 (UHIS-3225). Product-approved: FO/PO no longer see the Other Services filter, on either screen.
        val sk = tiles(Role.SK, workflows)
        assertEquals(legacyServicesFilters(Role.SK), servicesFilters(Role.SK, sk))
        val foPo = tiles(Role.FO_PO, workflows)
        assertEquals(legacyServicesFilters(Role.FO_PO) - "OTHER_SERVICES", servicesFilters(Role.FO_PO, foPo))
        assertEquals(
            ServiceFilterGating.forMemberSearch().map { it.name } - "OTHER_SERVICES",
            ServiceFilterGating.forMemberSearch(capabilitiesOf(foPo)).map { it.name },
        )
    }

    @Test
    fun unticking_a_workflow_removes_its_filters_and_a_shared_filter_stays_while_any_owner_is_ticked() {
        val noNcd = servicesFilters(Role.SK, tiles(Role.SK, workflows - MenuConstants.NCD_MENU_ID))
        assertTrue("NCD_SERVICES" !in noNcd && "EYE_SCREENING" in noNcd)

        // PREGNANT_WOMEN is listed by RMNCH and by the pregnant women profile.
        val noRmnch = servicesFilters(Role.SK, tiles(Role.SK, workflows - MenuConstants.RMNCH_MENU_ID))
        assertTrue("CHILDREN_UNDER_TWO_YEARS" !in noRmnch && "EXPECTED_DELIVERIES" !in noRmnch)
        assertTrue("PREGNANT_WOMEN" in noRmnch && "FAMILY_PLANNING_COUNSELLING_ELIGIBLE" in noRmnch)
        val noRmnchNoProfile = servicesFilters(
            Role.SK,
            tiles(Role.SK, workflows - MenuConstants.RMNCH_MENU_ID - MenuConstants.PREGNANT_WOMEN_PROFILE),
        )
        assertTrue("PREGNANT_WOMEN" !in noRmnchNoProfile)

        val noCataract = ServiceFilterGating.forMemberSearch(capabilitiesOf(tiles(Role.FO_PO, workflows - MenuConstants.CATARACT_MENU_ID)))
        assertTrue(noCataract.none { it.name == "CATARACT_SCREENING" })
    }

    @Test
    fun allMembersAndExternalMembersAreNeverGatedAndAnExternalMemberScreenOffersNone() {
        val ticked = tiles(Role.SK, listOf(MenuConstants.NCD_MENU_ID))
        assertEquals(listOf("ALL_MEMBERS", "EXTERNAL_MEMBERS", "NCD_SERVICES"), servicesFilters(Role.SK, ticked))
        assertTrue(servicesFilters(Role.SK, tiles(Role.SK, workflows), external = true).isEmpty())
    }

    @Test
    fun withNoManifestTheBuiltInFiltersApply() {
        Role.values().forEach { assertEquals("$it", legacyServicesFilters(it), servicesFilters(it, emptyList())) }
        assertEquals(ServiceFilterGating.forMemberSearch(), ServiceFilterGating.forMemberSearch(emptyList()))
    }
}
