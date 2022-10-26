package com.medtroniclabs.spice.db.tables

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ProgramEntity")
data class ProgramEntity(
    @PrimaryKey
    val _id: String,
    val name: String,
    val site: String,
    @ColumnInfo(name="tenant_id")
    val tenantId: String
)