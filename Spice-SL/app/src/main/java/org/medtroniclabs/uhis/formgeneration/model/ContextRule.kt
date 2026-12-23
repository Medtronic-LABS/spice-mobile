package org.medtroniclabs.uhis.formgeneration.model

/**
 * A show/hide rule on a form field that looks at a value the form does not hold itself, such as the gestational age
 * in weeks (UHIS-3411). The field is shown when the value passes every bound that is set; bounds are exact, so
 * `greaterThan` 12 shows 12.5 weeks and hides 12.0. When the value is not known the field follows [whenUnknown].
 *
 * Understood today: [CONTEXT_GESTATIONAL_WEEKS] (ANC) and [CONTEXT_AGE_MONTHS] (the member's age in whole months, child visit). A rule with another context is ignored by the caller, which
 * then uses the app's built-in rule, so a newer server cannot break an older app.
 */
data class ContextRule(
    var context: String? = null,
    var greaterThan: Double? = null,
    var greaterThanOrEqual: Double? = null,
    var lessThan: Double? = null,
    var lessThanOrEqual: Double? = null,
    var whenUnknown: String? = null,
) {
    /**
     * Null when this rule is about a context other than [context] (not understood here), else whether to show the
     * field for [value].
     */
    fun shows(
        expectedContext: String,
        value: Double?,
    ): Boolean? {
        if (context != expectedContext) return null
        if (value == null) return whenUnknown != WHEN_UNKNOWN_HIDE
        return (greaterThan == null || value > greaterThan!!) &&
            (greaterThanOrEqual == null || value >= greaterThanOrEqual!!) &&
            (lessThan == null || value < lessThan!!) &&
            (lessThanOrEqual == null || value <= lessThanOrEqual!!)
    }

    companion object {
        const val CONTEXT_GESTATIONAL_WEEKS = "gestationalWeeks"
        const val CONTEXT_AGE_MONTHS = "ageMonths"
        const val WHEN_UNKNOWN_SHOW = "show"
        const val WHEN_UNKNOWN_HIDE = "hide"
    }
}
