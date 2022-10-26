package com.medtroniclabs.spice.db.tables

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ProgramEntity")
data class ProgramEntity(
    @PrimaryKey
    val _id: String,
    val name: String,
    val site: String,
    val tenant_id: String
)