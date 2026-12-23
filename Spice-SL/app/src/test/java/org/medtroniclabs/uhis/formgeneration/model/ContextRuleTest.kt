package org.medtroniclabs.uhis.formgeneration.model

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.medtroniclabs.uhis.formgeneration.model.ContextRule.Companion.CONTEXT_GESTATIONAL_WEEKS

/**
 * UHIS-3411: a field's contextRule on gestational weeks. The golden test holds the rules the server forms carry by
 * default against the built-in ANC rules, for every half week from 0 to 45 and for an unknown age.
 */
class ContextRuleTest {
    private fun rule(json: String): ContextRule = Gson().fromJson(json, ContextRule::class.java)

    /** (default rule JSON, the built-in rule it must equal): copied from the ANC fragment as it was. */
    private val golden: List<Pair<String, (Double?) -> Boolean>> =
        listOf(
            """{"context":"gestationalWeeks","greaterThanOrEqual":12,"whenUnknown":"hide"}""" to { w -> w != null && w >= 12.0 },
            """{"context":"gestationalWeeks","greaterThanOrEqual":24,"whenUnknown":"hide"}""" to { w -> w != null && w >= 24.0 },
            """{"context":"gestationalWeeks","lessThanOrEqual":12,"whenUnknown":"show"}""" to { w -> w == null || w <= 12.0 },
            """{"context":"gestationalWeeks","greaterThan":12,"whenUnknown":"show"}""" to { w -> w == null || w > 12.0 },
            """{"context":"gestationalWeeks","greaterThanOrEqual":13,"lessThanOrEqual":27,"whenUnknown":"hide"}""" to
                { w -> w != null && w >= 13.0 && w <= 27.0 },
            """{"context":"gestationalWeeks","greaterThanOrEqual":28,"lessThanOrEqual":40,"whenUnknown":"hide"}""" to
                { w -> w != null && w >= 28.0 && w <= 40.0 },
            """{"context":"gestationalWeeks","greaterThanOrEqual":28,"whenUnknown":"hide"}""" to { w -> w != null && w >= 28.0 },
        )

    @Test
    fun defaultRulesMatchTheBuiltInOnesForEveryHalfWeekAndForUnknown() {
        val ages: List<Double?> = (0..90).map { it / 2.0 } + listOf(12.01, 12.99, 27.5, 40.5, null)
        golden.forEach { (json, builtIn) ->
            val rule = rule(json)
            ages.forEach { age ->
                assertEquals("$json at $age", builtIn(age), rule.shows(CONTEXT_GESTATIONAL_WEEKS, age))
            }
        }
    }

    /**
     * The child-form age rules (ageMonths) against the built-in bands, starting from each field's configured
     * visibility: only the feeding field is configured visible; the others are configured gone.
     */
    @Test
    fun defaultChildAgeRulesMatchTheBuiltInBandsForEveryAgeInMonths() {
        // field -> (rule JSON, configured visible?)
        val fields =
            mapOf(
                "childFeedLast24Hrs" to ("""{"context":"ageMonths","lessThanOrEqual":18,"whenUnknown":"show"}""" to true),
                "hrsBreastFed" to ("""{"context":"ageMonths","lessThanOrEqual":3,"whenUnknown":"hide"}""" to false),
                "monthAdditionalFeedGiven" to ("""{"context":"ageMonths","greaterThan":6,"lessThanOrEqual":11,"whenUnknown":"hide"}""" to false),
                "childBreastFeeding" to ("""{"context":"ageMonths","greaterThan":11,"whenUnknown":"hide"}""" to false),
                "additionalFood24Hrs" to ("""{"context":"ageMonths","greaterThan":11,"whenUnknown":"hide"}""" to false),
                "dewormingMedicine" to ("""{"context":"ageMonths","greaterThan":11,"whenUnknown":"hide"}""" to false),
                "receivedVaccine" to ("""{"context":"ageMonths","greaterThan":18,"whenUnknown":"hide"}""" to false),
            )

        // The built-in block, copied from showHideOptionsForChildHealth as it was: sets a field shown (or hides the feeding one).
        fun builtIn(age: Int): Map<String, Boolean> {
            val visible = fields.mapValues { it.value.second }.toMutableMap()
            if (age > 18) {
                visible["childFeedLast24Hrs"] = false
                listOf("childBreastFeeding", "additionalFood24Hrs", "dewormingMedicine", "receivedVaccine").forEach { visible[it] = true }
            } else if (age > 11) {
                listOf("childBreastFeeding", "additionalFood24Hrs", "dewormingMedicine").forEach { visible[it] = true }
            } else if (age > 6) {
                visible["monthAdditionalFeedGiven"] = true
            } else if (age <= 3) {
                visible["hrsBreastFed"] = true
            }
            return visible
        }

        for (age in 0..72) {
            val expected = builtIn(age)
            fields.forEach { (id, spec) ->
                val actual = rule(spec.first).shows(ContextRule.CONTEXT_AGE_MONTHS, age.toDouble())
                assertEquals("$id at $age months", expected[id], actual)
            }
        }
    }

    @Test
    fun aRuleAboutAnotherContextIsNotUnderstoodSoTheBuiltInRuleApplies() {
        assertNull(rule("""{"context":"visitNumber","greaterThanOrEqual":2}""").shows(CONTEXT_GESTATIONAL_WEEKS, 20.0))
        assertNull(ContextRule().shows(CONTEXT_GESTATIONAL_WEEKS, 20.0))
    }

    @Test
    fun anEditedBoundChangesWhereTheFieldAppears() {
        val rule = rule("""{"context":"gestationalWeeks","greaterThanOrEqual":20,"whenUnknown":"hide"}""")

        assertEquals(false, rule.shows(CONTEXT_GESTATIONAL_WEEKS, 19.9))
        assertEquals(true, rule.shows(CONTEXT_GESTATIONAL_WEEKS, 20.0))
        assertEquals(false, rule.shows(CONTEXT_GESTATIONAL_WEEKS, null))
    }

    @Test
    fun anUnknownAgeShowsUnlessTheRuleSaysHide() {
        assertEquals(true, rule("""{"context":"gestationalWeeks","greaterThan":12}""").shows(CONTEXT_GESTATIONAL_WEEKS, null))
        assertEquals(false, rule("""{"context":"gestationalWeeks","whenUnknown":"hide"}""").shows(CONTEXT_GESTATIONAL_WEEKS, null))
    }
}
