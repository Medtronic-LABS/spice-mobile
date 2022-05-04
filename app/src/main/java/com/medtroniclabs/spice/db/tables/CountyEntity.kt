package com.medtroniclabs.spice.db.tables

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "County")
data class CountyEntity(
    @PrimaryKey
    val _id: String,
    val name: String,
    val country: String
)