package com.medtroniclabs.spice.db.tables

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

@Entity(tableName = "MedicalComplianceEntity")
data class MedicalComplianceEntity(
    @PrimaryKey
    val _id: String,
    val name: String,
    @ColumnInfo(name = "parent_compliance_id")
    @SerializedName("parent_compliance_id")
    val parentComplianceId: String? = null,
    @ColumnInfo(name = "is_child_exists")
    @SerializedName("is_child_exists")
    var isChildExists: Boolean = false,
    @ColumnInfo(name = "display_order")
    @SerializedName("display_order")
    val displayOrder : Int ?= null
)