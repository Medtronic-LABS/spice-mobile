package org.medtroniclabs.uhis.ui.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH
import org.medtroniclabs.uhis.workflow.TileLook
import org.medtroniclabs.uhis.workflow.WorkflowRegistry

/**
 * Label and icon of each workflow tile, looked up by workflow slug instead of a `when` in each screen. A workflow
 * the registry knows but this table does not gets the generic tile and keeps the label the server sent.
 *
 * A name or icon published in the workflow's manifest wins over the built-in one here.
 */
internal object WorkflowTiles {
    data class Tile(
        @StringRes val label: Int?,
        @DrawableRes val icon: Int,
    )

    private val GENERIC = Tile(label = null, icon = R.drawable.ic_general)

    private val TILES =
        mapOf(
            MenuConstants.FP_MENU_ID to Tile(R.string.family_planning, R.drawable.ic_family_planning),
            MenuConstants.PREGNANT_WOMEN_PROFILE to Tile(R.string.pregnant_women_profile, R.drawable.ic_rmnch_tool),
            MenuConstants.PREGNANCY_OUTCOME to Tile(R.string.pregnancy_outcome, R.drawable.ic_po_pnc),
            MenuConstants.NCD_MENU_ID to Tile(R.string.ncd, R.drawable.ic_ncd_tool),
            MenuConstants.EYE_CARE_MENU_ID to Tile(R.string.eye_care, R.drawable.ic_eye_care),
            MenuConstants.CATARACT_MENU_ID to Tile(R.string.cataract, R.drawable.ic_cataract),
            MenuConstants.OTHER_SERVICES to Tile(R.string.other_services, R.drawable.ic_general_screener_tool),
        ).mapKeys { it.key.lowercase() }

    /**
     * The `iconKey` values a manifest may name. An icon is a drawable in the app, so any other key is ignored.
     */
    private val ICONS =
        mapOf(
            MenuConstants.RMNCH_MENU_ID to R.drawable.ic_rmnch_tool,
            RMNCH.ANC to R.drawable.ic_rmnch_tool,
            "antenatal_care" to R.drawable.ic_rmnch_tool,
            RMNCH.PNC to R.drawable.ic_po_pnc,
            "postnatal_care" to R.drawable.ic_po_pnc,
            RMNCH.ChildHoodVisit to R.drawable.ic_child_health,
            "child_health" to R.drawable.ic_child_health,
            MenuConstants.FP_MENU_ID to R.drawable.ic_family_planning,
            MenuConstants.PREGNANT_WOMEN_PROFILE to R.drawable.ic_rmnch_tool,
            MenuConstants.PREGNANCY_OUTCOME to R.drawable.ic_po_pnc,
            MenuConstants.NCD_MENU_ID to R.drawable.ic_ncd_tool,
            MenuConstants.EYE_CARE_MENU_ID to R.drawable.ic_eye_care,
            MenuConstants.CATARACT_MENU_ID to R.drawable.ic_cataract,
            MenuConstants.OTHER_SERVICES to R.drawable.ic_general_screener_tool,
        ).mapKeys { it.key.lowercase() }

    /** The RMNCH tile is one tile whose label and icon follow the sub-module of the active workflow. */
    private fun rmnch(subModule: String?): Tile =
        when (subModule) {
            RMNCH.ANC -> Tile(R.string.anc, R.drawable.ic_rmnch_tool)
            RMNCH.PNC -> Tile(R.string.pnc, R.drawable.ic_po_pnc)
            RMNCH.ChildHoodVisit -> Tile(R.string.child_health, R.drawable.ic_child_health)
            else -> Tile(R.string.child_health, R.drawable.ic_rmnch_tool)
        }

    /** Null for a menu id that is not a workflow at all (household, dashboard and so on). */
    fun tile(
        slug: String,
        subModule: String?,
    ): Tile? {
        val builtIn = when {
            slug.equals(MenuConstants.RMNCH_MENU_ID, ignoreCase = true) -> rmnch(subModule)
            else -> TILES[slug.lowercase()] ?: GENERIC.takeIf { WorkflowRegistry.isEnabled(slug) }
        }
        val publishedIcon = publishedLook(slug, subModule)?.iconKey?.let { ICONS[it.lowercase()] }
        return if (publishedIcon == null) builtIn else builtIn?.copy(icon = publishedIcon)
    }

    /**
     * The name the server published for this tile in the user's language, or null to keep the built-in one.
     */
    fun publishedLabel(
        slug: String,
        subModule: String?,
        translate: Boolean,
    ): String? = publishedLook(slug, subModule)?.label(translate)

    /**
     * Only the RMNCH tile is split by sub-module; every other workflow has one name.
     */
    private fun publishedLook(
        slug: String,
        subModule: String?,
    ): TileLook? =
        WorkflowRegistry
            .capabilities(slug)
            ?.tile
            ?.look(subModule?.takeIf { slug.equals(MenuConstants.RMNCH_MENU_ID, ignoreCase = true) })
}
