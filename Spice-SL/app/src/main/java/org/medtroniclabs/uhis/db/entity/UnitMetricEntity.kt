package org.medtroniclabs.uhis.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

@Entity(tableName = EntitiesName.UNIT_METRIC_ENTITY)
data class UnitMetricEntity(
    @PrimaryKey
    val id: Long,
    @SerializedName("name")
    val unit: String,
    val type: String? = null,
    val displayOrder: Int,
    val description: String? = null,
    val status: Boolean,
    val displayValue: String,
    val isDefault: Boolean,
    val answerDependent: Boolean,
    val childExists: Boolean,
)
