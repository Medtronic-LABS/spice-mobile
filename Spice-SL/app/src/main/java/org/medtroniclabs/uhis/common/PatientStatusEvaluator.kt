package org.medtroniclabs.uhis.common

/**
 * Derives Controlled / Uncontrolled patient status.
 *
 * Uncontrolled when ANY of the following is true:
 *  - BP (any reading in the last month, including this visit): Sys >= 140 OR Dia >= 90
 *  - BG (any reading in the last month, including this visit): RBS >= 11.1 OR FBS >= 7
 *  - Complications (mobile = symptoms list): any new visit symptom not already on patientDetails
 *
 * Controlled when none of the above apply.
 * Missing BP / BG is OK (does not force Uncontrolled).
 * If symptoms step was not captured (visitSymptoms == null) → skip symptoms check.
 */
object PatientStatusEvaluator {
    enum class ControlStatus { CONTROLLED, UNCONTROLLED }

    data class BpReading(
        val systolic: Double?,
        val diastolic: Double?,
        val takenOnMillis: Long? = null,
    )

    data class GlucoseReading(
        val type: String?,
        val value: Double?,
        val takenOnMillis: Long? = null,
    )

    private const val RBS = "RBS"
    private const val FBS = "FBS"
    private val BP_THRESHOLD_SYSTOLIC: Double get() = RiskBands.value(RiskBands.BLOOD_PRESSURE, "raisedSystolic")
    private val BP_THRESHOLD_DIASTOLIC: Double get() = RiskBands.value(RiskBands.BLOOD_PRESSURE, "raisedDiastolic")
    private const val BG_RBS_THRESHOLD = 11.1
    private const val BG_FBS_THRESHOLD = 7.0

    /**
     * Dedupes identical timestamps so a visit reading already present in history is not counted twice.
     * Keeps the full last-month set for anyMatch evaluation.
     */
    fun dedupeBp(readings: List<BpReading>): List<BpReading> =
        readings
            .sortedByDescending { it.takenOnMillis ?: Long.MIN_VALUE }
            .distinctBy { reading ->
                reading.takenOnMillis
                    ?: "bp_${reading.systolic}_${reading.diastolic}"
            }

    fun dedupeGlucose(readings: List<GlucoseReading>): List<GlucoseReading> =
        readings
            .sortedByDescending { it.takenOnMillis ?: Long.MIN_VALUE }
            .distinctBy { reading ->
                reading.takenOnMillis
                    ?: "bg_${reading.type}_${reading.value}"
            }

    fun evaluate(
        bpReadings: List<BpReading>,
        glucoseReadings: List<GlucoseReading>,
        existingSymptoms: Set<String>,
        visitSymptoms: List<String>?,
    ): ControlStatus {
        if (hasHighBp(bpReadings)) {
            return ControlStatus.UNCONTROLLED
        }
        if (hasHighBg(glucoseReadings)) {
            return ControlStatus.UNCONTROLLED
        }
        if (hasNewSymptoms(existingSymptoms, visitSymptoms)) {
            return ControlStatus.UNCONTROLLED
        }
        return ControlStatus.CONTROLLED
    }

    /** Sys >= 140 OR Dia >= 90 on any reading. */
    private fun hasHighBp(bpReadings: List<BpReading>): Boolean =
        bpReadings.any { reading ->
            val sys = reading.systolic
            val dia = reading.diastolic
            (sys != null && sys >= BP_THRESHOLD_SYSTOLIC) ||
                (dia != null && dia >= BP_THRESHOLD_DIASTOLIC)
        }

    /** RBS >= 11.1 OR FBS >= 7 on any reading. */
    private fun hasHighBg(glucoseReadings: List<GlucoseReading>): Boolean =
        glucoseReadings.any { reading ->
            val value = reading.value ?: return@any false
            when {
                RBS.equals(reading.type, ignoreCase = true) -> value >= BG_RBS_THRESHOLD
                FBS.equals(reading.type, ignoreCase = true) -> value >= BG_FBS_THRESHOLD
                else -> false
            }
        }

    /**
     * True when this visit has any symptom name/code not already on patientDetails.symptoms.
     * Null visitSymptoms means the symptoms step was not captured (skip).
     */
    private fun hasNewSymptoms(
        existingSymptoms: Set<String>,
        visitSymptoms: List<String>?,
    ): Boolean {
        if (visitSymptoms == null) return false
        val existingNormalized = existingSymptoms.map { normalizeSymptom(it) }.toSet()
        return visitSymptoms.any { normalizeSymptom(it) !in existingNormalized }
    }

    fun normalizeSymptom(value: String): String = value.lowercase().filter { it.isLetterOrDigit() }
}
