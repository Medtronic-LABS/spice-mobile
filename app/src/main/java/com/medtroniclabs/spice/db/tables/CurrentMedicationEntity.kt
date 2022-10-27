package com.medtroniclabs.spice.db.tables

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

@Entity(tableName = "current_medication")
data class CurrentMedicationEntity(
    @PrimaryKey
    val _id: String,
    @ColumnInfo(name = "display_order")
    @SerializedName("display_order")
    val displayOrder: Int,
    @ColumnInfo(name = "medication_name")
    @SerializedName("medication_name")
    val medicationName: String,
    val type:String
)