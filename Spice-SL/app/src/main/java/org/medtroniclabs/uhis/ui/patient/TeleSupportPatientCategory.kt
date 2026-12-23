package org.medtroniclabs.uhis.ui.patient

import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.formgeneration.config.DefinedParams as ConfigDefinedParams

/**
 * Tele Support patient categories shared by the Online Dashboard filter
 * and Advanced Search tabs.
 *
 * [labelRes] is the visible text. [apiValue] is sent as `followUpType`.
 * All uses null so dashboard counts every category combined.
 * [tabType] is the Advanced Search tab key. Missed Visit uses a space
 * there (`MISSED VISIT`) because that list already expects that key.
 * All has no list tab.
 */
enum class TeleSupportPatientCategory(
    val labelRes: Int,
    val apiValue: String?,
    val tabType: String?,
) {
    ALL(R.string.dashboard_programme_all, null, null),
    OVERDUE(R.string.overdue, DefinedParams.OVERDUE, ConfigDefinedParams.OVERDUE),
    MISSED_VISIT(R.string.missed_visit, DefinedParams.MISSEDVISIT, ConfigDefinedParams.MISSED_VISIT),
    LTF(R.string.ltf, DefinedParams.LTF, ConfigDefinedParams.LTF),
    SCREENING(R.string.screening, DefinedParams.SCREENED, ConfigDefinedParams.SCREENED),
    ;

    companion object {
        /**
         * Maps a chip API value back to a category. Unknown or null becomes All.
         */
        fun fromApiValue(apiValue: String?): TeleSupportPatientCategory = entries.firstOrNull { it.apiValue == apiValue } ?: ALL

        /**
         * Maps an Advanced Search tab key to a category. Unknown becomes null.
         */
        fun fromTabType(tabType: String?): TeleSupportPatientCategory? = entries.firstOrNull { it.tabType != null && it.tabType == tabType }

        /**
         * Advanced Search Tele Support tabs. Screening is first when included.
         * All is not a list tab.
         */
        fun listTabs(includeScreening: Boolean): List<TeleSupportPatientCategory> =
            if (includeScreening) {
                listOf(SCREENING, OVERDUE, MISSED_VISIT, LTF)
            } else {
                listOf(OVERDUE, MISSED_VISIT, LTF)
            }
    }
}
