package org.medtroniclabs.uhis.repo

import org.medtroniclabs.uhis.data.ClinicalWorkflow
import org.medtroniclabs.uhis.ui.MenuConstants

/**
 * Applies role-based visibility rules before clinical workflows are persisted locally.
 *
 * Keeping these rules at the persistence boundary prevents unsupported workflows from appearing
 * elsewhere in the app after metadata has been downloaded.
 */
internal object WorkflowMenuPolicy {
    /**
     * Returns whether [clinicalWorkflow] is available to at least one of the user's supplied roles.
     * Role flags are passed in so this policy remains independent of session and preference state.
     */
    fun shouldSave(
        clinicalWorkflow: ClinicalWorkflow,
        isSk: Boolean,
        isFoOrPo: Boolean,
        isChcp: Boolean,
    ): Boolean =
        when {
            // Cataract workflows are restricted to Field/Program Organizers.
            clinicalWorkflow.matches(MenuConstants.CATARACT_MENU_ID) && !isFoOrPo -> false

            // Community Health Care Providers do not receive the Eye Care workflow.
            clinicalWorkflow.matches(MenuConstants.EYE_CARE_MENU_ID) && isChcp -> false

            // RMNCH and Other Services are available only to Shasthya Kormi users.
            (clinicalWorkflow.isRmnch() || clinicalWorkflow.matches(MenuConstants.OTHER_SERVICES)) && !isSk -> false

            else -> true
        }

    private fun ClinicalWorkflow.isRmnch(): Boolean = RMNCH_MENU_IDS.any { matches(it) }

    // A workflow may be represented by its top-level name or by a nested condition category.
    private fun ClinicalWorkflow.matches(menuId: String): Boolean =
        workflowName.equals(menuId, ignoreCase = true) ||
            conditions?.any { it.category.equals(menuId, ignoreCase = true) } == true

    // RMNCH is delivered both as an umbrella workflow and as independently named sub-workflows.
    private val RMNCH_MENU_IDS =
        setOf(
            MenuConstants.RMNCH_MENU_ID,
            MenuConstants.FP_MENU_ID,
            MenuConstants.PREGNANT_WOMEN_PROFILE,
            MenuConstants.PREGNANCY_OUTCOME,
        )
}
