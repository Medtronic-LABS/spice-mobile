package com.medtroniclabs.spice.db.tables

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

@Entity(tableName = "Country")
data class CountryEntity(
    @PrimaryKey
    val _id: String,
    val name: String,
    @ColumnInfo(name = "unit_measurement")
    @SerializedName("unit_measurement")
    val unitMeasurement: String?
)