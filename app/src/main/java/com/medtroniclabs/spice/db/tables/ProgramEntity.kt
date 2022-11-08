package com.medtroniclabs.spice.db.tables

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

@Entity(tableName = "ProgramEntity")
data class ProgramEntity(
    @PrimaryKey
    val _id: String,
    val name: String,
    val site: String?= null,
    val sites: ArrayList<String>,
    @ColumnInfo(name = "tenant_id")
    @SerializedName("tenant_id")
    val tenantId: String
)