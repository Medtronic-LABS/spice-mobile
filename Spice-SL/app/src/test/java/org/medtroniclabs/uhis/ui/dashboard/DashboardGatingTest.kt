package org.medtroniclabs.uhis.ui.dashboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medtroniclabs.uhis.workflow.WorkflowCapabilities
import org.medtroniclabs.uhis.workflow.WorkflowRole

/**
 * Pins today's dashboard card rules (extracted from `DashboardFragment` with no behaviour change).
 * The expected values below restate the original `shouldShow*` rules independently of [DashboardGating],
 * so an accidental change to either shows up here.
 */
class DashboardGatingTest {
    private val rmnch = listOf(
        DashboardConstants.CARD_PREGNANT_WOMEN_REGISTRATION,
        DashboardConstants.CARD_ANC,
        DashboardConstants.CARD_PW_REGISTERED_WITHIN_3_MONTHS_ANC,
        DashboardConstants.CARD_ANC_3_PLUS,
        DashboardConstants.CARD_PREGNANCY_OUTCOME,
        DashboardConstants.CARD_PNC_WITHIN_72_HOURS,
        DashboardConstants.CARD_PNC_AFTER_72_HOURS,
        DashboardConstants.CARD_HIGH_RISK_PREGNANT_WOMEN,
        DashboardConstants.CARD_CHILD_VISIT,
        DashboardConstants.CARD_HOUSEHOLD_REGISTERED,
        DashboardConstants.CARD_FAMILY_PLANNING,
    )
    private val ncd = listOf(
        DashboardConstants.CARD_NCD_SCREENING,
        DashboardConstants.CARD_NCD_REFERRED_FOLLOWUP,
        DashboardConstants.CARD_NCD_FOLLOW_UP_ASSESSMENT,
        DashboardConstants.CARD_TOTAL_NCD_SERVICES,
        DashboardConstants.CARD_LINKED_TO_CARE,
    )
    private val eye = listOf(
        DashboardConstants.CARD_TOTAL_EYE_SCREENING,
        DashboardConstants.CARD_TOTAL_PRESBYOPIA_POSITIVE,
        DashboardConstants.CARD_GLASSES_SOLD,
    )
    private val skEye = listOf(
        DashboardConstants.CARD_PRESBYOPIA_POSITIVE_NCD,
        DashboardConstants.CARD_PRESBYOPIA_POSITIVE_EYE_CARE_ONLY,
    )
    private val cataract = listOf(
        DashboardConstants.CARD_CATARACT_SCREENING,
        DashboardConstants.CARD_CATARACT_IDENTIFIED,
        DashboardConstants.CARD_NCD_IN_CATARACT_CAMP,
        DashboardConstants.CARD_REFERRED_FOR_OPERATION,
    )
    private val communicable = listOf(DashboardConstants.CARD_OTHER_SERVICES)
    private val teleSupport = listOf(
        DashboardConstants.CARD_TELE_TOTAL_CALLS,
        DashboardConstants.CARD_TELE_SUCCESSFUL_CALLS,
        DashboardConstants.CARD_TELE_UNSUCCESSFUL_CALLS,
        DashboardConstants.CARD_TELE_AVG_CALL_DURATION,
        DashboardConstants.CARD_TELE_TOTAL_L2C,
    )

    private fun context(
        isSk: Boolean = false,
        isFoOrPo: Boolean = false,
        workflows: Set<String> = emptySet(),
        ncd360: Boolean = true,
        isChcp: Boolean = false,
    ) = DashboardGateContext(isSk, isFoOrPo, workflows, ncd360, isChcp)

    private fun manifest(
        cardIds: List<String>,
        roles: Set<WorkflowRole> = WorkflowRole.entries.toSet(),
    ) = WorkflowCapabilities(
        slug = "ncd",
        tileRoles = roles,
        dashboardRoles = roles,
        listFilterRoles = emptySet(),
        dashboardGroup = "NCD",
        dashboardCardIds = cardIds,
        listFilters = emptyList(),
    )

    private fun visible(
        cards: List<String>,
        context: DashboardGateContext,
    ) = cards.filter { DashboardGating.isCardVisible(it, context) }

    @Test
    fun sk_seesRmnchAndCommunicableDiseaseCards_regardlessOfWorkflows() {
        val sk = context(isSk = true)
        assertEquals(rmnch, visible(rmnch, sk))
        assertEquals(communicable, visible(communicable, sk))
        // with no NCD / eye / cataract workflow ticked, none of those cards show
        assertEquals(emptyList<String>(), visible(ncd + eye + cataract, sk))
    }

    @Test
    fun sk_seesNcdEyeCataractCardsOnlyWhenTheWorkflowIsTicked() {
        assertEquals(ncd, visible(ncd, context(isSk = true, workflows = setOf("ncd"))))
        assertEquals(eye, visible(eye, context(isSk = true, workflows = setOf("eye_care"))))
        assertEquals(cataract, visible(cataract, context(isSk = true, workflows = setOf("cataract"))))
        // ticking one workflow does not open another
        assertEquals(emptyList<String>(), visible(eye + cataract, context(isSk = true, workflows = setOf("ncd"))))
    }

    @Test
    fun foOrPo_seesNcdEyeCataractCards_evenWithNoWorkflowTicked_andNeverRmnch() {
        val foPo = context(isFoOrPo = true)
        assertEquals(ncd + eye + cataract, visible(ncd + eye + cataract, foPo))
        assertEquals(emptyList<String>(), visible(rmnch + communicable, foPo))
        // an FO/PO who is also flagged SK still gets the FO/PO view
        assertEquals(emptyList<String>(), visible(rmnch + communicable, context(isSk = true, isFoOrPo = true)))
    }

    @Test
    fun chcpAndNurse_seeOnlyTheCardsOfTickedWorkflows() {
        val none = context()
        assertEquals(emptyList<String>(), visible(rmnch + communicable + ncd + eye + cataract, none))
        val all = context(workflows = setOf("ncd", "eye_care", "cataract"))
        assertEquals(ncd + eye + cataract, visible(rmnch + communicable + ncd + eye + cataract, all))
    }

    @Test
    fun presbyopiaSourceSplitCards_showOnlyForSkWithEyeCare() {
        assertEquals(skEye, visible(skEye, context(isSk = true, workflows = setOf("eye_care"))))
        assertEquals(emptyList<String>(), visible(skEye, context(isSk = true)))
        assertEquals(emptyList<String>(), visible(skEye, context(isFoOrPo = true)))
        assertEquals(emptyList<String>(), visible(skEye, context(workflows = setOf("eye_care"))))
    }

    @Test
    fun teleSupportCards_withoutManifests_showForSkAndChcpOnly() {
        assertEquals(teleSupport, visible(teleSupport, context(isSk = true)))
        assertEquals(teleSupport, visible(teleSupport, context(isChcp = true)))
        assertEquals(emptyList<String>(), visible(teleSupport, context(isFoOrPo = true)))
        assertEquals(emptyList<String>(), visible(teleSupport, context(isSk = true, isFoOrPo = true)))
        // neither SK, FO/PO nor CHCP: a nurse
        assertEquals(emptyList<String>(), visible(teleSupport, context()))
    }

    @Test
    fun teleSupportCards_withManifests_showOnlyWhenListedAndStillOnlyForSkAndChcp() {
        val listed = listOf(manifest(teleSupport.take(3)))
        assertEquals(teleSupport.take(3), visible(teleSupport, context(isSk = true).copy(capabilities = listed, manifestsEnabled = true)))
        assertEquals(teleSupport.take(3), visible(teleSupport, context(isChcp = true).copy(capabilities = listed, manifestsEnabled = true)))
        assertEquals(emptyList<String>(), visible(teleSupport, context(isFoOrPo = true).copy(capabilities = listed, manifestsEnabled = true)))
        assertEquals(emptyList<String>(), visible(teleSupport, context().copy(capabilities = listed, manifestsEnabled = true)))

        val notListed = listOf(manifest(ncd))
        assertEquals(emptyList<String>(), visible(teleSupport, context(isSk = true).copy(capabilities = notListed, manifestsEnabled = true)))
        val skOnly = listOf(manifest(teleSupport, setOf(WorkflowRole.SK)))
        assertEquals(emptyList<String>(), visible(teleSupport, context(isChcp = true).copy(capabilities = skOnly, manifestsEnabled = true)))
    }

    @Test
    fun workflowSlugs_areMatchedCaseInsensitivelyAgainstLowercasedNames() {
        assertTrue(DashboardGating.showNcdKpis(context(workflows = setOf("ncd"))))
        assertFalse(DashboardGating.showNcdKpis(context(workflows = setOf("NCD_360"))))
    }

    @Test
    fun nonNcd360Facility_showsOnlyTotalNcdServicesAndNcdReferred_forEveryone() {
        val expected = listOf(DashboardConstants.CARD_NCD_REFERRED_FOLLOWUP, DashboardConstants.CARD_TOTAL_NCD_SERVICES)
        assertEquals(expected, visible(ncd, context(isSk = true, workflows = setOf("ncd"), ncd360 = false)))
        assertEquals(expected, visible(ncd, context(isFoOrPo = true, ncd360 = false)))
        assertEquals(ncd, visible(ncd, context(isFoOrPo = true, ncd360 = true)))
    }

    @Test
    fun everyRoleAndWorkflowCombination_matchesTheOriginalRules() {
        for (isSk in listOf(true, false)) {
            for (isFoOrPo in listOf(true, false)) {
                for (hasNcd in listOf(true, false)) {
                    for (hasEye in listOf(true, false)) {
                        for (hasCataract in listOf(true, false)) {
                            val workflows = buildSet {
                                if (hasNcd) add("ncd")
                                if (hasEye) add("eye_care")
                                if (hasCataract) add("cataract")
                            }
                            val c = context(isSk, isFoOrPo, workflows)
                            val skRmnch = isSk && !isFoOrPo
                            assertEquals(skRmnch, DashboardGating.showSkRmnchKpis(c))
                            assertEquals(isFoOrPo || hasNcd, DashboardGating.showNcdKpis(c))
                            assertEquals(isFoOrPo || hasEye, DashboardGating.showEyeCareKpis(c))
                            assertEquals(isFoOrPo || hasCataract, DashboardGating.showCataractKpis(c))
                            assertEquals(skRmnch, visible(rmnch + communicable, c).size == rmnch.size + communicable.size)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun everyKnownCardKeyIsClassified_andUnknownKeysAreHidden() {
        val classified = rmnch + ncd + eye + skEye + cataract + communicable + teleSupport
        assertEquals(classified.toSet(), DashboardGating.GATED_CARDS)
        assertFalse(DashboardGating.isCardVisible("not_a_card", context(isSk = true, isFoOrPo = true)))
        // demographic cards are not workflow-owned and are not handled by this gate
        assertFalse(DashboardGating.isCardVisible(DashboardConstants.CARD_TOTAL_HOUSEHOLD, context(isSk = true)))
    }

    @Test
    fun manifestsOnButEveryWorkflowOff_showsNoWorkflowCardsForAnyRole() {
        val allCards = rmnch + ncd + eye + cataract + communicable + teleSupport
        listOf(
            DashboardGateContext(
                isSk = true,
                isFoOrPo = false,
                workflowSlugsLower = emptySet(),
                isNcd360Facility = true,
                manifestsEnabled = true,
            ),
            DashboardGateContext(
                isSk = false,
                isFoOrPo = true,
                workflowSlugsLower = emptySet(),
                isNcd360Facility = true,
                manifestsEnabled = true,
            ),
            DashboardGateContext(
                isSk = false,
                isFoOrPo = false,
                workflowSlugsLower = emptySet(),
                isNcd360Facility = true,
                isChcp = true,
                manifestsEnabled = true,
            ),
            DashboardGateContext(
                isSk = false,
                isFoOrPo = false,
                workflowSlugsLower = emptySet(),
                isNcd360Facility = true,
                manifestsEnabled = true,
            ),
        ).forEach { assertEquals(emptyList<String>(), visible(allCards, it)) }
    }

    @Test
    fun noManifestsFromServer_stillUsesTheBuiltInRulesWhenNothingIsEnabled() {
        val sk =
            DashboardGateContext(
                isSk = true,
                isFoOrPo = false,
                workflowSlugsLower = emptySet(),
                isNcd360Facility = true,
                manifestsEnabled = false,
            )

        assertEquals(rmnch, visible(rmnch, sk))
    }
}
