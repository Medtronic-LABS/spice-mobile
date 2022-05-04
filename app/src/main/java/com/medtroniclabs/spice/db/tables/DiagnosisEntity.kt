package com.medtroniclabs.spice.db.tables

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "diagnosis")
data class DiagnosisEntity(
    @PrimaryKey
    val _id: String,
    val diagnosis: String,
    val type: String? = null,
    val gender: String? = null
)