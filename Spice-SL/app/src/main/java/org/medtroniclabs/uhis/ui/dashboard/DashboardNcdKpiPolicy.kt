package org.medtroniclabs.uhis.ui.dashboard

/**
 * Decides which NCD KPI cards the in-app dashboard shows, based on whether the user's
 * health facility is NCD-360 (see [org.medtroniclabs.uhis.repo.MetaRepository.isNCD360Enabled]).
 *
 * NCD-360 facilities offer full facility linkage (referral to UHC, follow-up), so every NCD KPI
 * is shown. Non-NCD 360 facilities only provide community-level NCD services, so only
 * "Total NCD Services" and "NCD Referred" are shown; Linked to Care, NCD Screening and
 * NCD Follow-up Assessment are hidden. Applies to SK, PO and FO alike.
 */
internal object DashboardNcdKpiPolicy {
    /** NCD KPI cards shown in a Non-NCD 360 facility. */
    val NON_NCD_360_VISIBLE_CARDS: Set<String> = setOf(
        DashboardConstants.CARD_TOTAL_NCD_SERVICES,
        DashboardConstants.CARD_NCD_REFERRED_FOLLOWUP,
    )

    fun isNcdCardVisible(
        cardKey: String,
        isNcd360Facility: Boolean,
    ): Boolean = isNcd360Facility || cardKey in NON_NCD_360_VISIBLE_CARDS

    fun filterNcdCards(
        cards: List<DashboardCardItem>,
        isNcd360Facility: Boolean,
    ): List<DashboardCardItem> = cards.filter { isNcdCardVisible(it.key, isNcd360Facility) }
}
