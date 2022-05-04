package com.medtroniclabs.spice.db.tables

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "current_medication")
data class CurrentMedicationEntity(
    @PrimaryKey
    val _id: String,
    val display_order: Int,
    val medication_name: String,
    val type:String
)