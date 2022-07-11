package com.medtroniclabs.spice.db.tables

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "NutritionLifeStyle")
data class NutritionLifeStyle(
    @PrimaryKey
    val _id: String,
    var name: String? = null,
    var display_order: Int? = null)

