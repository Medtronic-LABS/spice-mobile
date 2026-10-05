package org.medtroniclabs.uhis.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = EntitiesName.DIVISION_ENTITY)
data class DivisionEntity(
    @PrimaryKey
    val id: Long,
    val name: String,
    val code: String? = null,
    val countryId: Long,
)
