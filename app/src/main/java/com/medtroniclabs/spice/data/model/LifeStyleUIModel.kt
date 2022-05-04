package com.medtroniclabs.spice.data.model

data class LifeStyleUIModel(
    val _id: String,
    val display_order: Int,
    val lifestyle: String,
    val lifestyle_answer: ArrayList<LifeStyleAnswerUIModel>,
    val lifestyle_type: String
)


data class LifeStyleAnswerUIModel(
    val name: String,
    var isSelected: Boolean = false,
    val is_answer_dependent: Boolean,
    var comments: String? = null
)