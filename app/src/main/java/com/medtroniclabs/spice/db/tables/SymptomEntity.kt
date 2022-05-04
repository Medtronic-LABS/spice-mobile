package com.medtroniclabs.spice.db.tables

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "SymptomEntity")
class SymptomEntity(
    @PrimaryKey
    val _id: String,
    val symptom: String,
    val type: String? = null
)



