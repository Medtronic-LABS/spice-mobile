package org.medtroniclabs.uhis.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = EntitiesName.USER_PROFILE_ENTITY)
data class UserProfileEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long,
    val profileData: String,
)
