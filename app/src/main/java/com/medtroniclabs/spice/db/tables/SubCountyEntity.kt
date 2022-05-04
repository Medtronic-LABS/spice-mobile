package com.medtroniclabs.spice.db.tables

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "SubCounty")
class SubCountyEntity(
    @PrimaryKey
    val _id: String,
    val name: String,
    val county: String
)