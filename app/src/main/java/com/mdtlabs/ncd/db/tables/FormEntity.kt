package com.mdtlabs.ncd.db.tables

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "FormEntity")
data class FormEntity(
    @PrimaryKey(autoGenerate = true)
    var id: Int = 0,
    var formType: String,
    var formString: String,
    var uploadStatus: Boolean = false,
    var createdAt: Long = System.currentTimeMillis()
)