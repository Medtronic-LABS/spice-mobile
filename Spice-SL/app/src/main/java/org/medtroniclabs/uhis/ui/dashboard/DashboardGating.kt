package org.medtroniclabs.uhis.ui.dashboard

import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.workflow.WorkflowCapabilities
import org.medtroniclabs.uhis.workflow.WorkflowRole

/**
 * Everything the dashboard needs to decide which cards a user sees, as plain data so the rules can be
 * unit tested on the JVM.
 *
 * @property isSk the user is a Shasthya Kormi
 * @property isFoOrPo the user is a Field or Program Organizer
 * @property workflowSlugsLower clinical workflow slugs from forms sync, lowercased
 * @property isNcd360Facility the user's health facility is NCD-360 (see [DashboardNcdKpiPolicy])
 * @property isChcp the user is a Community Health Care Provider
 * @property capabilities manifests of the enabled workflows
 * @property manifestsEnabled the server sends manifests, so [capabilities] decides every card, and an empty list
 *   means no workflow is enabled and no workflow-owned card shows. False keeps the built-in rules below (an older
 *   server). Defaults to "any manifest present", which is the behaviour before the flag existed.
 */
internal data class DashboardGateContext(
    val isSk: Boolean,
    val isFoOrPo: Boolean,
    val workflowSlugsLower: Set<String>,
    val isNcd360Facility: Boolean,
    val isChcp: Boolean = false,
    val capabilities: List<WorkflowCapabilities> = emptyList(),
    val manifestsEnabled: Boolean = capabilities.isNotEmpty(),
)

/**
 * Which dashboard cards a user sees.
 *
 * With manifests (E4-6): a card shows when an enabled workflow's manifest lists the card and the user's role on
 * the dashboard surface. Unticking a workflow therefore hides its cards. NCD cards are further trimmed by
 * [DashboardNcdKpiPolicy]. Demographic cards are not workflow-owned and are not gated here.
 *
 * Without manifests (an older server), the built-in rules: RMNCH and Communicable Disease cards are for SKs only (never FO/PO). NCD, eye and cataract cards
 * show for FO/PO regardless, and for everyone else only when the facility has that workflow. Tele Support cards
 * are for SKs and CHCPs. NCD cards are further trimmed by [DashboardNcdKpiPolicy]. Demographic cards are not
 * workflow-owned and are not gated here.
 */
internal object DashboardGating {
    private val RMNCH_CARDS = setOf(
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

    private val NCD_CARDS = setOf(
        DashboardConstants.CARD_NCD_SCREENING,
        DashboardConstants.CARD_NCD_REFERRED_FOLLOWUP,
        DashboardConstants.CARD_NCD_FOLLOW_UP_ASSESSMENT,
        DashboardConstants.CARD_TOTAL_NCD_SERVICES,
        DashboardConstants.CARD_LINKED_TO_CARE,
    )

    private val EYE_CARDS = setOf(
        DashboardConstants.CARD_TOTAL_EYE_SCREENING,
        DashboardConstants.CARD_TOTAL_PRESBYOPIA_POSITIVE,
        DashboardConstants.CARD_GLASSES_SOLD,
    )

    /**
     * Presbyopia split by source: eye cards shown to SKs only. A manifest's dashboard roles are per workflow,
     * so this restriction is applied on top of them as well.
     */
    private val SK_EYE_CARDS = setOf(
        DashboardConstants.CARD_PRESBYOPIA_POSITIVE_NCD,
        DashboardConstants.CARD_PRESBYOPIA_POSITIVE_EYE_CARE_ONLY,
    )

    private val CATARACT_CARDS = setOf(
        DashboardConstants.CARD_CATARACT_SCREENING,
        DashboardConstants.CARD_CATARACT_IDENTIFIED,
        DashboardConstants.CARD_NCD_IN_CATARACT_CAMP,
        DashboardConstants.CARD_REFERRED_FOR_OPERATION,
    )

    private val COMMUNICABLE_DISEASE_CARDS = setOf(DashboardConstants.CARD_OTHER_SERVICES)

    /**
     * The user's own follow-up calls, shown to SKs and CHCPs only. Like [SK_EYE_CARDS], this restriction is
     * applied on top of a manifest's dashboard roles.
     */
    private val TELE_SUPPORT_CARDS = setOf(
        DashboardConstants.CARD_TELE_TOTAL_CALLS,
        DashboardConstants.CARD_TELE_SUCCESSFUL_CALLS,
        DashboardConstants.CARD_TELE_UNSUCCESSFUL_CALLS,
        DashboardConstants.CARD_TELE_AVG_CALL_DURATION,
        DashboardConstants.CARD_TELE_TOTAL_L2C,
    )

    /** Every card key this object gates; a card outside this set is not shown. */
    val GATED_CARDS: Set<String> =
        RMNCH_CARDS + NCD_CARDS + EYE_CARDS + SK_EYE_CARDS + CATARACT_CARDS + COMMUNICABLE_DISEASE_CARDS +
            TELE_SUPPORT_CARDS

    /** RMNCH tabs, programme groups and cards are the SK view; FO/PO get the other programmes only. */
    fun showSkRmnchKpis(context: DashboardGateContext): Boolean = context.isSk && !context.isFoOrPo

    /** Tele Support tab and cards: SK and CHCP, never FO/PO. */
    fun showTeleSupportKpis(context: DashboardGateContext): Boolean = (context.isSk || context.isChcp) && !context.isFoOrPo

    fun showNcdKpis(context: DashboardGateContext): Boolean = context.isFoOrPo || hasWorkflow(context, MenuConstants.NCD_MENU_ID)

    fun showEyeCareKpis(context: DashboardGateContext): Boolean = context.isFoOrPo || hasWorkflow(context, MenuConstants.EYE_CARE_MENU_ID)

    fun showCataractKpis(context: DashboardGateContext): Boolean = context.isFoOrPo || hasWorkflow(context, MenuConstants.CATARACT_MENU_ID)

    /** Whether the card with [cardKey] is shown. */
    fun isCardVisible(
        cardKey: String,
        context: DashboardGateContext,
    ): Boolean =
        if (context.manifestsEnabled) {
            isCardVisibleByManifest(cardKey, context)
        } else {
            isCardVisibleByBuiltInRules(cardKey, context)
        }

    private fun isCardVisibleByManifest(
        cardKey: String,
        context: DashboardGateContext,
    ): Boolean {
        val role = WorkflowRole.of(context.isSk, context.isFoOrPo, context.isChcp)
        val owned = context.capabilities.any { cardKey in it.dashboardCardIds && role in it.dashboardRoles }
        return owned &&
            (cardKey !in NCD_CARDS || DashboardNcdKpiPolicy.isNcdCardVisible(cardKey, context.isNcd360Facility)) &&
            (cardKey !in SK_EYE_CARDS || context.isSk) &&
            (cardKey !in TELE_SUPPORT_CARDS || showTeleSupportKpis(context))
    }

    private fun isCardVisibleByBuiltInRules(
        cardKey: String,
        context: DashboardGateContext,
    ): Boolean =
        when (cardKey) {
            in RMNCH_CARDS, in COMMUNICABLE_DISEASE_CARDS -> showSkRmnchKpis(context)
            in NCD_CARDS -> showNcdKpis(context) && DashboardNcdKpiPolicy.isNcdCardVisible(cardKey, context.isNcd360Facility)
            in EYE_CARDS -> showEyeCareKpis(context)
            in SK_EYE_CARDS -> showEyeCareKpis(context) && context.isSk
            in CATARACT_CARDS -> showCataractKpis(context)
            in TELE_SUPPORT_CARDS -> showTeleSupportKpis(context)
            else -> false
        }

    private fun hasWorkflow(
        context: DashboardGateContext,
        slug: String,
    ): Boolean = context.workflowSlugsLower.contains(slug.lowercase())
}
