package com.medtroniclabs.spice.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "unit_metric_entity")
data class UnitMetricEntity(
    @PrimaryKey
    val _id: String,
    val unit: String,
    val type: String
)