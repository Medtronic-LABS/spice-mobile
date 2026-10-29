package org.medtroniclabs.uhis.ui.transfer.model

import kotlinx.serialization.Serializable

/**
 * Region chosen on member or household search.
 */
@Serializable
data class SearchLocation(
    val divisionId: Long,
    val districtId: Long,
    val upazilaId: Long,
    val unionId: Long,
    val villageId: Long,
)
