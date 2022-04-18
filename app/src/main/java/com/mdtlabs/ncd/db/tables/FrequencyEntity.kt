package com.mdtlabs.ncd.db.tables

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "frequency")
data class FrequencyEntity(
    @PrimaryKey
    var _id: String,
    var name: String,
    var description: String? = null
)