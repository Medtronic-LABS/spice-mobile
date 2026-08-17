package org.medtroniclabs.uhis.model.assessment

data class ApgarScore(
    val viewType: AgparItemViewType,
    val header: AgparScoreHeader? = null,
    val row: AgparScoreRow? = null,
    val footer: AgparScoreFooter? = null,
)
