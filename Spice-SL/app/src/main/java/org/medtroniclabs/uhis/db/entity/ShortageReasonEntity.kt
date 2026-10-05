package org.medtroniclabs.uhis.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = EntitiesName.SHORTAGE_REASON_ENTITY)
data class ShortageReasonEntity(
    @PrimaryKey
    val id: Int,
    val name: String,
    val type: String,
    val displayOrder: Int,
    val displayValue: String,
    val value: String? = null,
)
