package org.medtroniclabs.uhis.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = EntitiesName.MENTAL_HEALTH_ENTITY)
data class MentalHealthEntity(
    @PrimaryKey
    val formType: String,
    val formInput: String?,
)
