package org.medtroniclabs.uhis.workflow

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import org.medtroniclabs.uhis.mappingkey.PregnantWomen
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams

/**
 * One band of the childhood visit schedule: a child aged [fromMonth] to [toMonth] (inclusive) is next due at
 * [nextAtMonth] months of age.
 */
data class ChildVisitBand(
    val fromMonth: Int,
    val toMonth: Int,
    val nextAtMonth: Int,
)

/**
 * The `rules` block of a workflow manifest (UHIS-3410). A field is null when the manifest does not carry the rule,
 * or carries a value the server would not have accepted; [VisitRules] then uses its default.
 */
data class WorkflowRules(
    val ancRevisitDaysNormal: Long? = null,
    val ancRevisitDaysHighRisk: Long? = null,
    val childVisitSchedule: List<ChildVisitBand>? = null,
    val postnatalWindowDays: Long? = null,
    val overdueGraceDays: Long? = null,
    val lmpThresholdDays: Int? = null,
)

/**
 * Visit gaps and care windows that used to be fixed in the app and now come from the manifest (UHIS-3410).
 * Every accessor falls back to the value the app had before, so an older server, a workflow without a manifest or
 * an invalid value changes nothing. The ranges mirror the server's `WorkflowRulesValidator`.
 */
object VisitRules {
    const val DEFAULT_POSTNATAL_WINDOW_DAYS = 42L
    const val DEFAULT_OVERDUE_GRACE_DAYS = 45L

    /** The child schedule the app had before it became configurable. */
    val DEFAULT_CHILD_VISIT_SCHEDULE =
        listOf(
            ChildVisitBand(0, 4, 5),
            ChildVisitBand(5, 5, 9),
            ChildVisitBand(6, 9, 12),
            ChildVisitBand(10, 12, 15),
        )

    private const val RMNCH = "rmnch"
    private const val PW_PROFILE = "pwprofile"
    private const val MAX_BANDS = 8
    private const val MAX_MONTH = 60

    private fun rmnch(): WorkflowRules? = WorkflowRegistry.capabilities(RMNCH)?.rules

    private fun pwProfile(): WorkflowRules? = WorkflowRegistry.capabilities(PW_PROFILE)?.rules

    /**
     * Days before the ANC menu opens again after the last ANC visit; shorter after a high-risk visit.
     */
    fun ancRevisitDays(highRisk: Boolean): Long =
        if (highRisk) {
            rmnch()?.ancRevisitDaysHighRisk ?: AssessmentDefinedParams.ANC_MENU_REVISIT_DAYS_HIGH_RISK
        } else {
            rmnch()?.ancRevisitDaysNormal ?: AssessmentDefinedParams.ANC_MENU_REVISIT_DAYS_NORMAL
        }

    fun childVisitSchedule(): List<ChildVisitBand> = rmnch()?.childVisitSchedule ?: DEFAULT_CHILD_VISIT_SCHEDULE

    val postnatalWindowDays: Long get() = rmnch()?.postnatalWindowDays ?: DEFAULT_POSTNATAL_WINDOW_DAYS

    val overdueGraceDays: Long get() = rmnch()?.overdueGraceDays ?: DEFAULT_OVERDUE_GRACE_DAYS

    val lmpThresholdDays: Int get() = pwProfile()?.lmpThresholdDays ?: PregnantWomen.LMP_THRESHOLD_DAYS

    /**
     * Reads a manifest's `rules` object. Anything missing or out of range is left null so its default applies.
     */
    fun parse(rules: JsonObject?): WorkflowRules {
        if (rules == null) return WorkflowRules()
        val wait = rules.getAsJsonObjectOrNull("ancRevisitDays")
        val normal = wait?.get("normal").whole(1, 90)
        val highRisk = wait?.get("highRisk").whole(1, 90)
        val waitValid = normal != null && highRisk != null && highRisk <= normal
        return WorkflowRules(
            ancRevisitDaysNormal = if (waitValid) normal else null,
            ancRevisitDaysHighRisk = if (waitValid) highRisk else null,
            childVisitSchedule = parseSchedule(rules.get("childVisitSchedule")),
            postnatalWindowDays = rules.get("postnatalWindowDays").whole(7, 90),
            overdueGraceDays = rules.get("overdueGraceDays").whole(0, 180),
            lmpThresholdDays = rules.get("lmpThresholdDays").whole(1, 120)?.toInt(),
        )
    }

    /** Null unless every band is valid, ordered and non-overlapping, like the server requires. */
    private fun parseSchedule(element: JsonElement?): List<ChildVisitBand>? {
        val array = element?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
        if (array.size() == 0 || array.size() > MAX_BANDS) return null
        val bands = mutableListOf<ChildVisitBand>()
        for (item in array) {
            val band = item.takeIf { it.isJsonObject }?.asJsonObject ?: return null
            val from = band.get("fromMonth").whole(0, MAX_MONTH)?.toInt() ?: return null
            val to = band.get("toMonth").whole(0, MAX_MONTH)?.toInt() ?: return null
            val next = band.get("nextAtMonth").whole(1, MAX_MONTH + 12)?.toInt() ?: return null
            if (from > to || next <= to) return null
            if (bands.isNotEmpty() && from <= bands.last().toMonth) return null
            bands += ChildVisitBand(from, to, next)
        }
        return bands
    }

    private fun JsonObject.getAsJsonObjectOrNull(name: String): JsonObject? = get(name)?.takeIf { it.isJsonObject }?.asJsonObject

    /** A whole number inside [min]..[max]; text, decimals, booleans and null give null. */
    private fun JsonElement?.whole(
        min: Int,
        max: Int,
    ): Long? {
        val primitive = this?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive ?: return null
        if (!primitive.isNumber) return null
        val value = primitive.asDouble
        if (value != Math.rint(value) || value < min || value > max) return null
        return value.toLong()
    }
}
