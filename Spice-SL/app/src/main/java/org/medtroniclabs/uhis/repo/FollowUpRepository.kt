package org.medtroniclabs.uhis.repo

import androidx.lifecycle.LiveData
import org.medtroniclabs.uhis.common.DateUtils
import org.medtroniclabs.uhis.common.DateUtils.DATE_FORMAT_yyyyMMdd
import org.medtroniclabs.uhis.common.DateUtils.DATE_ddMMyyyy
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.FollowUpPatientModel
import org.medtroniclabs.uhis.data.offlinesync.model.FollowUpCallStatus
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineSyncStatus
import org.medtroniclabs.uhis.db.entity.FollowUp
import org.medtroniclabs.uhis.db.entity.FollowUpCall
import org.medtroniclabs.uhis.db.local.RoomHelper
import org.medtroniclabs.uhis.model.followup.FollowUpFilter
import org.medtroniclabs.uhis.ui.followup.FollowUpDefinedParams
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class FollowUpRepository @Inject constructor(
    private val roomHelper: RoomHelper,
) {
    suspend fun getFollowUpListLiveData(
        filter: FollowUpFilter,
        screeningRetryAttempts: Int,
    ): LiveData<List<FollowUpPatientModel>> {
        val villageIds = when {
            !filter.selectedVillages.isNullOrEmpty() -> {
                filter.selectedVillages!!.mapNotNull { it.id }
            }

            !filter.selectedUnions.isNullOrEmpty() -> {
                roomHelper.getSubVillage(filter.selectedUnions!!.mapNotNull { it.id }).map { it.id }
            }

            else -> {
                emptyList()
            }
        }
        val villageIdsSize = villageIds.size
        val shashthyaShebikaIds = filter.selectedShashtyaShebikas?.map { it.id!! } ?: listOf()
        val shashthyaShebikaIdsSize = shashthyaShebikaIds.size

        // Get the first one as this is single selection
        val ncdSelectedReason = filter.ncdSelectedReasons?.firstOrNull()?.type

        // Get the first one as this is single selection
        val ncdSelectedReferralTo = filter.ncdSelectedReferralTo?.firstOrNull()?.type

        var selectedReferralReasonTypes = filter.selectedReferralReasons?.map { it.type!!.lowercase() }
        // If there is no referral reason selected, then add both referral reason
        // This filter is used for HH_VISIT and ANC/PNC is only supported
        if (selectedReferralReasonTypes.isNullOrEmpty()) {
            selectedReferralReasonTypes = listOf(
                FollowUpDefinedParams.FILTER_ANC.lowercase(),
                FollowUpDefinedParams.FILTER_PNC.lowercase(),
            )
        }

        val selectedReferralReasonTypesSize = selectedReferralReasonTypes.size

        val fromAndToDate = getFromDateAndToDate(filter)

        val result = roomHelper.getFollowUpPatientListLiveData(
            filter.type,
            filter.search,
            shashthyaShebikaIds,
            shashthyaShebikaIdsSize,
            villageIds,
            villageIdsSize,
            selectedReferralReasonTypes,
            selectedReferralReasonTypesSize,
            ncdSelectedReason,
            ncdSelectedReferralTo,
            fromAndToDate.first,
            fromAndToDate.second,
            screeningRetryAttempts,
            filter.remainingAttempt
                ?.firstOrNull()
                ?.id
                ?.toInt(),
            filter.callStatus?.firstOrNull()?.type,
            filter.cvdRisk?.firstOrNull()?.type,
            filter.riskStatus?.firstOrNull()?.type,
            filter.daysSinceLastCall?.firstOrNull()?.type,
            filter.sortOrder,
        )

        return result
    }

    private fun getFromDateAndToDate(filter: FollowUpFilter): Pair<String, String> {
        if (filter.selectedDateRange.isNullOrEmpty()) {
            return Pair("", "")
        }

        if (filter.selectedDateRange?.any { it.name == FollowUpDefinedParams.FILTER_TODAY } == true) {
            val date = getTodayDateString()
            return Pair(date, date)
        }

        if (filter.selectedDateRange?.any { it.name == FollowUpDefinedParams.FILTER_TOMORROW } == true) {
            val date = getTomorrowDateString()
            return Pair(date, date)
        }

        if (filter.selectedDateRange?.any { it.name == FollowUpDefinedParams.FILTER_CUSTOMIZE } == true) {
            return getDateRange(filter)
        }

        return Pair("", "")
    }

    private fun getTodayDateString(): String {
        val format = DateTimeFormatter.ofPattern(DATE_FORMAT_yyyyMMdd)
        val today = LocalDate.now().atStartOfDay()
        return today.format(format)
    }

    private fun getTomorrowDateString(): String {
        val format = DateTimeFormatter.ofPattern(DATE_FORMAT_yyyyMMdd)
        val tomorrow = LocalDate.now().atStartOfDay().plusDays(1)
        return tomorrow.format(format)
    }

    private fun getDateRange(filter: FollowUpFilter): Pair<String, String> {
        val outputFormat = DateTimeFormatter.ofPattern(DATE_FORMAT_yyyyMMdd)
        val inputFormat = DateTimeFormatter.ofPattern(DATE_ddMMyyyy)
        val fromDate = LocalDate.parse(filter.fromDate, inputFormat)
        val toDate = LocalDate.parse(filter.toDate, inputFormat)

        return Pair(fromDate.format(outputFormat), toDate.format(outputFormat))
    }

    suspend fun getUnSyncedFollowUpCount(): Int = roomHelper.getUnSyncedFollowUpCount()

    suspend fun addCallHistory(
        followUpId: Long,
        callType: String?,
        status: FollowUpCallStatus,
        isWillingToVisitUHC: Boolean?,
        reason: String?,
        otherReason: String?,
        wrongNumber: Boolean,
        totalTimeTaken: Double?,
        screeningRetryAttempts: Int,
        callDateDaysMagnitude: Int,
    ) {
        val followUp = roomHelper.getFollowUpById(followUpId) ?: return
        followUp.syncStatus = OfflineSyncStatus.NotSynced
        followUp.txnId = UUID.randomUUID().toString()
        followUp.attempts += 1

        val lat = SecuredPreference.getDouble(SecuredPreference.EnvironmentKey.CURRENT_LATITUDE.name)
        val lng = SecuredPreference.getDouble(SecuredPreference.EnvironmentKey.CURRENT_LONGITUDE.name)

        val callDetail = FollowUpCall(
            followUpId = followUpId,
            callDate = DateUtils.formatDate(System.currentTimeMillis() + TimeUnit.DAYS.toMillis(callDateDaysMagnitude.toLong())) ?: "",
            duration = totalTimeTaken,
            attempts = followUp.attempts,
            status = status,
            latitude = lat,
            longitude = lng,
            callType = callType,
            isWillingToVisitUHC = isWillingToVisitUHC,
            reason = reason,
            otherReason = otherReason,
            wrongNumber = wrongNumber,
        )

        if (callDetail.status == FollowUpCallStatus.SUCCESSFUL) {
            handleSuccessCall(followUp)
        } else {
            handleUnSuccessfulCall(followUp, callDetail)
        }

        // Mark the followup as completed, if the total number of attempts
        // is greater or equal to screeningRetryAttempts
        if (followUp.attempts >= screeningRetryAttempts) {
            followUp.isCompleted = true
        }

        roomHelper.addCallHistory(followUp, callDetail)
    }

    private fun handleSuccessCall(followUp: FollowUp) {
        followUp.successfulAttempts += 1
    }

    private fun handleUnSuccessfulCall(
        followUp: FollowUp,
        call: FollowUpCall,
    ) {
        followUp.unsuccessfulAttempts += 1

        if (call.wrongNumber) {
            followUp.isWrongNumber = true
            followUp.isCompleted = true
        }
    }
}
