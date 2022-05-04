package com.medtroniclabs.spice.db.tables

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shortage_reason")
data class ShortageReasonEntity(
    @PrimaryKey
    val _id: String,
    val reason: String,
    val type: String
)