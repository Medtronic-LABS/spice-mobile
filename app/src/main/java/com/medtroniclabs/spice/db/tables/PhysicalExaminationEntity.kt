package com.medtroniclabs.spice.db.tables

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "physical_examination")
class PhysicalExaminationEntity(
    @PrimaryKey
    val _id: String,
    val display_order: Int,
    val name: String
)