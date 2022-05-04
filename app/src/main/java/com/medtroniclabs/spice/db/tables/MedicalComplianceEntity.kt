package com.medtroniclabs.spice.db.tables

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "MedicalComplianceEntity")
data class MedicalComplianceEntity(
    @PrimaryKey
    val _id: String,
    val name: String,
    val parent_compliance_id: String? = null,
    var is_child_exists: Boolean = false,
    val display_order : Int ?= null
)