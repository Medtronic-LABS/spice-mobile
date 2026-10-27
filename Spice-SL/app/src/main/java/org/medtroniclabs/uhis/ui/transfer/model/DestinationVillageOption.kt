package org.medtroniclabs.uhis.ui.transfer.model

/**
 * A catchment village the household can move to.
 *
 * @param name Sub-village the household moves to. Also used as the destination name.
 * @param villageName Parent village that owns this sub-village.
 * @param ssName Shasthya Shebika linked to this sub-village, when one exists.
 */
data class DestinationVillageOption(
    val id: Long,
    val name: String,
    val villageName: String,
    val ssName: String?,
    val householdCount: Int,
)

/**
 * Values shown after a household transfer is confirmed.
 */
data class HouseholdTransferOutcome(
    val familyName: String,
    val memberCount: Int,
    val newNumber: String,
    val villageName: String,
    val sourceNumber: String,
)
