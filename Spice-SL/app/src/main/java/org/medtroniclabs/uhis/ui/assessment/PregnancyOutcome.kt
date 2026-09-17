package org.medtroniclabs.uhis.ui.assessment

object PregnancyOutcome {
    // Keep this limit aligned with liveBirthNumbers.maxValue in the pregnancy outcome form JSON.
    const val MAX_BABIES = 4

    // Word-based birth order keeps generated names compatible with person-name validation.
    private val birthOrderNames = listOf("one", "two", "three", "four")

    /** Builds the editable placeholder name shown before an actual baby name is available. */
    fun defaultBabyName(
        birthOrder: Int,
        motherName: String,
    ): String {
        val birthOrderName = birthOrderNames.getOrNull(birthOrder - 1) ?: birthOrder.toString()
        return "Baby $birthOrderName of ${motherName.trim()}"
    }

    val ModeOfDelivery by lazy {
        listOf(
            "normalDelivery",
            "assistedDelivery",
            "cesareanSection",
        )
    }
}
