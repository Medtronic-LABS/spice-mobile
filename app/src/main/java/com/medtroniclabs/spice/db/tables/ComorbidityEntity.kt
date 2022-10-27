package com.medtroniclabs.spice.db.tables

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

@Entity(tableName = "comorbidity")
data class ComorbidityEntity(
    @PrimaryKey
    val _id: String,
    @ColumnInfo(name = "display_order")
    @SerializedName("display_order")
    val displayOrder: Int,
    val comorbidity: String
)