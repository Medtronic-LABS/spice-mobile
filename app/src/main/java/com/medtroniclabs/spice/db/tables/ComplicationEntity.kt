package com.medtroniclabs.spice.db.tables

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "complication")
data class ComplicationEntity(
    @PrimaryKey
    val _id: String,
    val display_order: String,
    val complication: String
)