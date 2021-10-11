package com.mdtlabs.ncd.db.tables

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ConsentEntity")
data class ConsentEntity(
    @PrimaryKey(autoGenerate = true)
    var id: Int = 0,
    var consentHtmlRaw:String,
    var uploadStatus: Boolean = false,
    var createdAt: Long = System.currentTimeMillis()
)