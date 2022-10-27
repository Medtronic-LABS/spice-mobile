package com.medtroniclabs.spice.db.tables

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

@Entity(tableName = "lifestyle")
data class LifestyleEntity(
    @PrimaryKey
    val _id: String,
    @ColumnInfo(name = "display_order")
    @SerializedName("display_order")
    val displayOrder: Int,
    val lifestyle: String,
    @ColumnInfo(name = "lifestyle_answer")
    @SerializedName("lifestyle_answer")
    val lifestyleAnswer: ArrayList<LifeStyleAnswer>,
    @ColumnInfo(name = "lifestyle_type")
    @SerializedName("lifestyle_type")
    val lifestyleType: String
)

data class LifeStyleAnswer(
    val name: String,
    @SerializedName("is_answer_dependent") val isAnswerDependent: Boolean
)