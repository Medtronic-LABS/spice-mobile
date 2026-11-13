package org.medtroniclabs.uhis.ui.membersearch.model

import org.medtroniclabs.uhis.data.model.ChipViewItemModel
import org.medtroniclabs.uhis.model.services.ServiceStaticFilter

/**
 * Search and filter state for member search.
 *
 * Drives both the filter UI and the paging query (local Room + optional remote API).
 */
data class MemberSearchParams(
    val staticFilter: ServiceStaticFilter = ServiceStaticFilter.ALL_MEMBERS,
    val searchInput: String? = null,
    val isOnline: Boolean = false,
    val isSiteBasedSearch: Boolean = true,
    val filterSk: Long = -1L,
    val filterBySs: List<ChipViewItemModel> = emptyList(),
    val filterBySubVillages: List<ChipViewItemModel> = emptyList(),
    val allowNullHousehold: Boolean = true,
    val skScopeSsIds: List<Long> = emptyList(),
    val qrCode: String? = null,
    val filterByUpazila: ChipViewItemModel? = null,
    val filterByUnion: ChipViewItemModel? = null,
    val locationScopeSubVillageIds: List<Long> = emptyList(),
) {
    /** SS ids applied to the Room query, including SK-only fallback. */
    val effectiveSsIds: List<Long>
        get() {
            val fromChips = filterBySs.mapNotNull { it.id }
            if (fromChips.isNotEmpty()) return fromChips
            if (filterSk != -1L) return skScopeSsIds
            return emptyList()
        }

    /** Sub-village ids applied to the Room query, including the FO Upazila/Union fallback. */
    val effectiveSubVillageIds: List<Long>
        get() = filterBySubVillages.mapNotNull { it.id }.ifEmpty { locationScopeSubVillageIds }

    /** Number of active filter dimensions (SK, SS, Upazila, Union, sub-village). */
    val activeFilterCount: Int
        get() {
            var count = 0
            if (filterSk != -1L) count++
            if (filterBySs.isNotEmpty()) count++
            if (filterByUpazila != null) count++
            if (filterByUnion != null) count++
            if (filterBySubVillages.isNotEmpty()) count++
            return count
        }
}
