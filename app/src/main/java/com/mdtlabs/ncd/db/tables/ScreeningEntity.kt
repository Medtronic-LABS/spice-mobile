package com.mdtlabs.ncd.db.tables

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ScreeningEntity")
data class ScreeningEntity(
    @PrimaryKey
    var id: String,
    var screeningDetails: String,
    var generalDetails: String,
    var uploadStatus: Boolean = false,
    var createdAt: Long = System.currentTimeMillis(),
    var userId: String,
    var isReferred: Boolean = false
)