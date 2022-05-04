package com.medtroniclabs.spice.db.tables

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "comorbidity")
data class ComorbidityEntity(
    @PrimaryKey
    val _id: String,
    val display_order: Int,
    val comorbidity: String
)