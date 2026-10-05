package org.medtroniclabs.uhis.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = EntitiesName.DISTRICT_ENTITY)
data class DistrictEntity(
    @PrimaryKey
    val id: Long,
    val name: String,
    val code: String? = null,
    val divisionId: Long? = null,
    val countryId: Long,
)
