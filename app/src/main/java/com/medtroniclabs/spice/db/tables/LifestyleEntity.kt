package com.medtroniclabs.spice.db.tables

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "lifestyle")
data class LifestyleEntity(
    @PrimaryKey
    val _id: String,
    val display_order: Int,
    val lifestyle: String,
    val lifestyle_answer: ArrayList<LifeStyleAnswer>,
    val lifestyle_type: String
)

data class LifeStyleAnswer(val name: String, val is_answer_dependent: Boolean)