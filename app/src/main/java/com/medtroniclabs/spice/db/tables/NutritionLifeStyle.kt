package com.medtroniclabs.spice.db.tables

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

@Entity(tableName = "NutritionLifeStyle")
data class NutritionLifeStyle(
    @PrimaryKey
    val _id: String,
    var name: String? = null,
    @ColumnInfo(name = "display_order")
    @SerializedName("display_order")
    var displayOrder: Int? = null)

