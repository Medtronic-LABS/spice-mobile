package com.medtroniclabs.spice.db.tables

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "complaints")
class ComplaintsEntity(
    @PrimaryKey
    val _id: String,
    val display_order: Int,
    val name: String
)