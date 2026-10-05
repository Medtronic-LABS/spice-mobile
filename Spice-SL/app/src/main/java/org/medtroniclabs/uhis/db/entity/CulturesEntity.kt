package org.medtroniclabs.uhis.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = EntitiesName.CULTURES_ENTITY)
data class CulturesEntity(
    @PrimaryKey
    val id: Long,
    val name: String,
    val code: String = "",
)
