package org.medtroniclabs.uhis.db.entity

import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

@Entity(tableName = EntitiesName.CHIEF_DOM_ENTITY)
data class ChiefDomEntity(
    @PrimaryKey
    val id: Long,
    val name: String,
    val code: String? = null,
    val districtId: Long,
) {
    /**
     * True for the Nurse's own upazila (the upazila of the default health facility) in user-data.
     * Only read while saving user-data, so it is not a column.
     */
    @Ignore
    @SerializedName("isDefault")
    var isDefault: Boolean? = false
}

/**
 * Picks the Nurse's own upazila from the user-data chiefdoms: the one flagged isDefault,
 * else the first (an older backend sends only the own upazila and no flag).
 */
internal fun resolveDefaultChiefdom(chiefdoms: List<ChiefDomEntity>): ChiefDomEntity? =
    chiefdoms.firstOrNull { it.isDefault == true } ?: chiefdoms.firstOrNull()
