package org.medtroniclabs.uhis.data

import android.content.Context
import androidx.room.Relation
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.appextensions.getPatientStatus
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DateUtils
import org.medtroniclabs.uhis.common.DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ
import org.medtroniclabs.uhis.common.DateUtils.DATE_ddMMyyyy
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.data.servicerecipient.PatientHistoryData
import org.medtroniclabs.uhis.data.servicerecipient.PatientHistoryDataItem
import org.medtroniclabs.uhis.db.entity.FollowUpCall
import org.medtroniclabs.uhis.db.entity.MemberAssessmentHistoryEntity
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.MMOLL
import org.medtroniclabs.uhis.ui.assessment.utils.AssessmentUtil

data class FollowUpPatientModel(
    val id: Long,
    val localPatientId: Long,
    val name: String?,
    val patientId: String?,
    val phoneNumber: String?,
    val dateOfBirth: String?,
    val gender: String?,
    val reason: String?,
    val patientStatus: String?,
    val village: String?,
    val householdId: Long?,
    val householdName: String?,
    val landmark: String?,
    val type: String?,
    val encounterType: String?,
    val encounterName: String?,
    val encounterId: String? = null,
    val recentCalledAt: Long? = null,
    val attempts: Int = 0,
    val nextVisitDate: String? = null,
    val encounterDate: String? = null,
    val isWrongNumber: Boolean,
    val updatedAt: Long,
    val recentCallStatus: String? = null,
    val remainingAttempts: Int = 0,
    val referralFacilityType: String?,
    val unionName: String?,
    @Relation(
        parentColumn = "id",
        entityColumn = "followUpId",
    )
    val followUpCalls: List<FollowUpCall> = emptyList(),
    @Relation(
        parentColumn = "encounterId",
        entityColumn = "encounterId",
    )
    val memberAssessmentHistory: List<MemberAssessmentHistoryEntity> = emptyList(),
) {
    fun getReason(default: String): String {
        val cleanedReason = reason
            ?.trim()
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() && it != "Symptoms" }
            ?.joinToString(", ")
        return if (!cleanedReason.isNullOrEmpty()) cleanedReason else default
    }

    fun toPatientHistoryData(context: Context): List<PatientHistoryData> {
        val historyData = mutableListOf<PatientHistoryData>()
        historyData.add(
            PatientHistoryData(
                R.string.bio_data,
                listOf(
                    buildList {
                        phoneNumber?.let {
                            add(PatientHistoryDataItem(R.string.mobile_number, it))
                        }
                        val fullAddress = listOfNotNull(unionName, village.orEmpty()).joinToString(", ")
                        add(PatientHistoryDataItem(R.string.address, fullAddress))
                        reason?.let {
                            add(PatientHistoryDataItem(R.string.referred_reason, it))
                        }
                        encounterDate?.let {
                            add(
                                PatientHistoryDataItem(
                                    R.string.screened_date,
                                    DateUtils.convertDateFormat(
                                        encounterDate,
                                        DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                                        DATE_ddMMyyyy,
                                    ),
                                ),
                            )
                        }
                        val assessment = memberAssessmentHistory.firstOrNull()
                        assessment?.let { safeAssessment ->
                            add(
                                PatientHistoryDataItem(
                                    R.string.screened_by,
                                    AssessmentUtil.formatServiceProviderDisplay(
                                        context,
                                        safeAssessment.serviceProvidedByName,
                                        safeAssessment.serviceProvidedByRole,
                                    ),
                                ),
                            )
                        }
                        add(
                            PatientHistoryDataItem(
                                R.string.current_status,
                                context.getPatientStatus(patientStatus) ?: context.getString(R.string.hyphen_symbol),
                            ),
                        )
                        val observation = assessment?.observations
                        val cvdRisk = observation?.cvdRiskScore?.takeIf { it.isNotEmpty() }?.let { "$it%" }
                        val weight = observation?.weight?.toDoubleOrNull()
                        val height = observation?.height?.toDoubleOrNull()
                        val bmi = if (weight != null && height != null) {
                            CommonUtils.getBMIForNcd(height, weight)
                        } else {
                            null
                        }
                        add(
                            PatientHistoryDataItem(
                                R.string.cvd_risk_bmi,
                                "${cvdRisk ?: "--"} , ${bmi ?: "--"}",
                            ),
                        )
                        assessment?.observations?.let { safeObservation ->
                            safeObservation.bp?.let {
                                add(PatientHistoryDataItem(R.string.screening_blood_pressure, it, R.string.mm_HG))
                            }
                            safeObservation.bg?.let {
                                val formatted = if (it.contains("mmol", ignoreCase = true)) {
                                    it
                                } else {
                                    "$it $MMOLL"
                                }
                                add(
                                    if (safeObservation.bgType == DefinedParams.FBS) {
                                        PatientHistoryDataItem(R.string.blood_glucose_fbs, formatted)
                                    } else {
                                        PatientHistoryDataItem(R.string.blood_glucose_rbs, formatted)
                                    },
                                )
                            }
                        }
                    },
                ),
                false,
            ),
        )
        if (followUpCalls.isNotEmpty()) {
            val callInformationItems = followUpCalls.sortedByDescending { DateUtils.convertDateToLong(it.callDate) ?: 0L }.map { it.toPatientHistoryDataItem() }
            historyData.add(PatientHistoryData(R.string.call_information, callInformationItems))
        }
        return historyData
    }

    fun isValidNumber() = !isWrongNumber && !phoneNumber.isNullOrBlank() && phoneNumber != "0"
}
