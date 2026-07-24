package org.medtroniclabs.uhis.common

import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * Derives Controlled / Uncontrolled patient status to match spice-service [NcdAlgorithm].
 *
 * Uncontrolled when ANY of the following is true:
 *  - BP (any reading in the last month, including this visit): Sys > 140 OR Dia > 90
 *  - BG (any reading in the last month, including this visit): RBS >= 11.1 OR FBS > 7
 *  - Complications (mobile = symptoms list): any new visit symptom not already on patientDetails
 *  - Latest compliance name is present and not "Yes"
 *  - Prescription list is available and empty, OR the ~90-day same-regimen check fails
 *
 * Intentional mobile exception vs backend:
 *  - Comorbidities are skipped (not available on the nurse flow).
 *  - Backend complications (IDs) are mapped to the nurse symptoms list (name/code diff).
 *
 * Otherwise Controlled.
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

    data class PrescriptionHistoryEntry(
        val prescriptionId: String?,
        val createdAtMillis: Long?,
        val endDateMillis: Long?,
        val dosageFormName: String?,
        val dosageFrequencyName: String?,
        val dosageUnitName: String?,
        val dosageUnitValue: String?,
    )

    private const val RBS = "RBS"
    private const val FBS = "FBS"
    private const val BP_THRESHOLD_SYSTOLIC = 140.0
    private const val BP_THRESHOLD_DIASTOLIC = 90.0
    private const val BG_RBS_THRESHOLD = 11.1
    private const val BG_FBS_THRESHOLD = 7.0
    private const val MEDICAL_COMPLIANCE_YES = "Yes"
    private const val NINETY = 90
    private const val TWO = 2

    /**
     * Dedupes identical timestamps so a visit reading already present in history is not counted twice.
     * Unlike a "latest N" helper, this keeps the full last-month set to match [NcdAlgorithm] anyMatch.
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
        complianceName: String?,
        prescriptions: List<PrescriptionHistoryEntry>?,
        nowMillis: Long = System.currentTimeMillis(),
    ): ControlStatus {
        if (hasHighBp(bpReadings)) {
            return ControlStatus.UNCONTROLLED
        }
        if (hasHighBg(glucoseReadings)) {
            return ControlStatus.UNCONTROLLED
        }
        // Comorbidities skipped (mobile exception).
        // Complications on mobile = symptoms list (new names/codes vs existing).
        if (hasNewSymptoms(existingSymptoms, visitSymptoms)) {
            return ControlStatus.UNCONTROLLED
        }
        if (isNonYesCompliance(complianceName)) {
            return ControlStatus.UNCONTROLLED
        }
        if (prescriptions != null && !isPrescriptionStable(prescriptions, nowMillis)) {
            return ControlStatus.UNCONTROLLED
        }
        return ControlStatus.CONTROLLED
    }

    /** Mirrors NcdAlgorithm: Sys > 140 OR Dia > 90 on any reading. */
    private fun hasHighBp(bpReadings: List<BpReading>): Boolean =
        bpReadings.any { reading ->
            val sys = reading.systolic
            val dia = reading.diastolic
            (sys != null && sys > BP_THRESHOLD_SYSTOLIC) ||
                (dia != null && dia > BP_THRESHOLD_DIASTOLIC)
        }

    /** Mirrors NcdAlgorithm: RBS >= 11.1 OR FBS > 7 on any reading. */
    private fun hasHighBg(glucoseReadings: List<GlucoseReading>): Boolean =
        glucoseReadings.any { reading ->
            val value = reading.value ?: return@any false
            when {
                RBS.equals(reading.type, ignoreCase = true) -> value >= BG_RBS_THRESHOLD
                FBS.equals(reading.type, ignoreCase = true) -> value > BG_FBS_THRESHOLD
                else -> false
            }
        }

    /**
     * Mobile stand-in for backend "new complications":
     * true when this visit has any symptom name/code not already on patientDetails.symptoms.
     * Null visitSymptoms means the symptoms step was not captured (skip, like null complications).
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

    /**
     * Mirrors NcdAlgorithm latest medical compliance:
     * blank/missing → not uncontrolled; any present name other than "Yes" → uncontrolled.
     */
    private fun isNonYesCompliance(complianceName: String?): Boolean {
        if (complianceName.isNullOrBlank()) return false
        return !complianceName.equals(MEDICAL_COMPLIANCE_YES, ignoreCase = true)
    }

    /**
     * Mirrors [NcdAlgorithm] prescription rules:
     * empty list → uncontrolled; every prescriptionId group must pass the 90-day regimen check.
     */
    private fun isPrescriptionStable(
        prescriptions: List<PrescriptionHistoryEntry>,
        nowMillis: Long,
    ): Boolean {
        if (prescriptions.isEmpty()) return false
        val byId = prescriptions.groupBy { it.prescriptionId }
        for ((_, histories) in byId) {
            if (prescriptionHistoryCheck(histories.toMutableList(), nowMillis) == null) {
                return false
            }
        }
        return true
    }

    private fun prescriptionHistoryCheck(
        histories: MutableList<PrescriptionHistoryEntry>,
        nowMillis: Long,
    ): PrescriptionHistoryEntry? {
        val latestHistories = ArrayList<PrescriptionHistoryEntry>()
        histories.removeAll { entry ->
            val end = entry.endDateMillis
            val isLatest = end != null && end > nowMillis
            if (isLatest) {
                latestHistories.add(entry)
            }
            isLatest
        }
        if (histories.isEmpty()) {
            return null
        }

        var result: PrescriptionHistoryEntry? = null
        var temp = histories.first()
        // Matches NcdAlgorithm: end date is taken from the first past row and not updated in the loop.
        val prescriptionEndDate = temp.endDateMillis
        for (history in histories) {
            val createdAt = history.createdAtMillis
            val durationOk = createdAt != null &&
                prescriptionEndDate != null &&
                NINETY <= calendarDiffDays(createdAt, prescriptionEndDate) + TWO
            if (compareMedications(temp, history) && durationOk) {
                for (latestHistory in latestHistories) {
                    if (!compareMedications(latestHistory, history)) {
                        return result
                    }
                }
                result = history
                break
            }
            temp = history
        }
        return result
    }

    private fun compareMedications(
        one: PrescriptionHistoryEntry,
        two: PrescriptionHistoryEntry,
    ): Boolean =
        one.dosageFormName == two.dosageFormName &&
            one.dosageFrequencyName == two.dosageFrequencyName &&
            one.dosageUnitName == two.dosageUnitName &&
            one.dosageUnitValue == two.dosageUnitValue

    /** Matches [DateUtil.getCalendarDiff] via ChronoUnit.DAYS. */
    private fun calendarDiffDays(
        fromMillis: Long,
        toMillis: Long,
    ): Int = ChronoUnit.DAYS.between(Instant.ofEpochMilli(fromMillis), Instant.ofEpochMilli(toMillis)).toInt()
}
