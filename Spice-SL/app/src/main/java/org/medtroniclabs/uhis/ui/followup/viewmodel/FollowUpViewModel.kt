package org.medtroniclabs.uhis.ui.followup.viewmodel

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.liveData
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.appextensions.postLoading
import org.medtroniclabs.uhis.appextensions.postSuccess
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.FollowUpPatientModel
import org.medtroniclabs.uhis.data.model.ChipViewItemModel
import org.medtroniclabs.uhis.data.offlinesync.model.FollowUpCallStatus
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.model.followup.FollowUpFilter
import org.medtroniclabs.uhis.model.followup.FollowUpSortOrder
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.repo.FollowUpRepository
import org.medtroniclabs.uhis.ui.BaseFilterViewModel
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.FACILITY_TYPE_COMMUNITY_CLINIC
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.FACILITY_TYPE_UPAZILA
import org.medtroniclabs.uhis.ui.boarding.repo.MetaRepository
import org.medtroniclabs.uhis.ui.followup.FollowUpDefinedParams
import org.medtroniclabs.uhis.ui.followup.FollowUpDefinedParams.FU_TYPE_HH_VISIT
import org.medtroniclabs.uhis.ui.followup.FollowUpDefinedParams.FU_TYPE_REFERRED
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltViewModel
class FollowUpViewModel @Inject constructor(
    @param:ApplicationContext val context: Context,
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
    private val followUpRepository: FollowUpRepository,
    override val metaRepository: MetaRepository,
    private val isNonProd: Boolean,
) : BaseFilterViewModel(dispatcherIO, metaRepository) {
    var selectedFollowUpDetail: FollowUpPatientModel? = null

    private val filterLiveData = MutableLiveData<FollowUpFilter>()
    val followUpPatientListLiveData: LiveData<List<FollowUpPatientModel>> =
        filterLiveData.switchMap { filter ->
            liveData(dispatcherIO) {
                emitSource(followUpRepository.getFollowUpListLiveData(filter, screeningRetryAttempts))
            }
        }

    val referralDayLimitLiveData = MutableLiveData<Int>()
    var screeningRetryAttempts: Int = 3
        private set
    val addCallHistoryLiveData = MutableLiveData<Resource<Boolean>>()

    var callType: String? = null
    var isSuccessful: Boolean? = null
    var callResultStatus: FollowUpCallStatus = FollowUpCallStatus.SUCCESSFUL
    var reason: String? = null
    var otherReason: String? = null
    var isWillingToVisitUHC: Boolean? = null
    var callStartTime: Long? = null
    var callEndTime: Long? = null
    val triggerCallLiveData = MutableLiveData<Boolean>()

    val villagesLiveData = MutableLiveData<List<ChipViewItemModel>>()

    /**
     * A flag which tells whether user is CHCP or SK
     */
    val isChcp = CommonUtils.isCHCP()

    /**
     * A dummy flag for non prod, to do call on back tracked date
     */
    var callDateDaysMagnitude = 0

    init {
        SecuredPreference.getFollowUpCriteria()?.let { followUpCriteria ->
            referralDayLimitLiveData.postValue(followUpCriteria.referral)
            screeningRetryAttempts = followUpCriteria.screeningRetryAttempts
        }

        viewModelScope.launch {
            createNewFollowUpFilter(0)
        }
        observeSearch {
            updateFollowUpFilter(search = it)
        }
    }

    fun createNewFollowUpFilter(pageType: Int) {
        val filter = FollowUpFilter(type = getFollowUpType(pageType))
        filterLiveData.postValue(filter)
    }

    fun updateFollowUpFilter(
        pageType: Int? = null,
        search: String? = null,
        selectedUnions: List<ChipViewItemModel>? = null,
        selectedVillages: List<ChipViewItemModel>? = null,
        selectedDateRange: List<ChipViewItemModel>? = null,
        selectedReferralReasons: List<ChipViewItemModel>? = null,
        ncdSelectedReason: List<ChipViewItemModel>? = null,
        ncdSelectedReferralTo: List<ChipViewItemModel>? = null,
        fromDate: String? = null,
        toDate: String? = null,
        selectedShashthyaShebikas: List<ChipViewItemModel>? = null,
        remainingAttempt: List<ChipViewItemModel>? = null,
        callStatus: List<ChipViewItemModel>? = null,
        cvdRisk: List<ChipViewItemModel>? = null,
        riskStatus: List<ChipViewItemModel>? = null,
        daysSinceLastCall: List<ChipViewItemModel>? = null,
        sortOrder: FollowUpSortOrder? = null,
    ) {
        val filter = filterLiveData.value ?: FollowUpFilter()
        filter.apply {
            // Update Page
            pageType?.let {
                this.type = getFollowUpType(it)
            }

            // Update search
            search?.let {
                this.search = it
            }

            selectedShashthyaShebikas?.let {
                this.selectedShashtyaShebikas = it
            }

            selectedUnions?.let {
                this.selectedUnions = it
            }

            // Update Village Ids
            selectedVillages?.let {
                this.selectedVillages = it
            }

            selectedDateRange?.let {
                this.selectedDateRange = it
                this.fromDate = ""
                this.toDate = ""
            }

            selectedReferralReasons?.let {
                this.selectedReferralReasons = it
            }

            ncdSelectedReason?.let {
                this.ncdSelectedReasons = it
            }

            ncdSelectedReferralTo?.let {
                this.ncdSelectedReferralTo = it
            }

            // Update Date Filter
            fromDate?.let {
                this.fromDate = it
            }

            toDate?.let {
                this.toDate = it
            }

            remainingAttempt?.let {
                this.remainingAttempt = remainingAttempt
            }

            callStatus?.let {
                this.callStatus = callStatus
            }

            cvdRisk?.let {
                this.cvdRisk = cvdRisk
            }

            riskStatus?.let {
                this.riskStatus = riskStatus
            }

            daysSinceLastCall?.let {
                this.daysSinceLastCall = daysSinceLastCall
            }

            sortOrder?.let {
                this.sortOrder = sortOrder
            }

            filterLiveData.value = this
        }
    }

    /**
     * For CHCP, only REFERRED tab is required, hence for 0 and CHCP, we are returning REFERRED
     */
    fun getFollowUpType(type: Int): String =
        when (type) {
            0 -> if (isChcp) FU_TYPE_REFERRED else FU_TYPE_HH_VISIT
            else -> FU_TYPE_REFERRED
        }

    fun getFilterData(): FollowUpFilter? = filterLiveData.value

    fun getFilterDataLiveData(): LiveData<FollowUpFilter> = filterLiveData

    fun getDateRange(): List<String> =
        listOf(
            FollowUpDefinedParams.FILTER_TODAY,
            FollowUpDefinedParams.FILTER_TOMORROW,
            FollowUpDefinedParams.FILTER_CUSTOMIZE,
        )

    fun getReferralReasons(): List<String> =
        listOf(
            FollowUpDefinedParams.FILTER_ANC,
            FollowUpDefinedParams.FILTER_PNC,
        )

    fun getNCDReason() =
        listOf(
            ChipViewItemModel(
                name = context.getString(R.string.high_bp),
                type = FollowUpDefinedParams.HIGH_BP,
            ),
            ChipViewItemModel(
                name = context.getString(R.string.high_bg),
                type = FollowUpDefinedParams.HIGH_BG,
            ),
            ChipViewItemModel(
                name = context.getString(R.string.both),
                type = FollowUpDefinedParams.BOTH,
            ),
        )

    fun getNcdReferralFacility() =
        listOf(
            ChipViewItemModel(
                name = context.getString(R.string.community_clinic),
                type = FACILITY_TYPE_COMMUNITY_CLINIC,
            ),
            ChipViewItemModel(
                name = context.getString(R.string.upazilla_health_complex),
                type = FACILITY_TYPE_UPAZILA,
            ),
        )

    fun getCvdRisk() =
        listOf(
            ChipViewItemModel(
                name = "0 to <5%",
                type = FollowUpDefinedParams.CVD_RISK_0_TO_LT_5,
            ),
            ChipViewItemModel(
                name = "5% to <10%",
                type = FollowUpDefinedParams.CVD_RISK_5_TO_LT_10,
            ),
            ChipViewItemModel(
                name = "10% to <20%",
                type = FollowUpDefinedParams.CVD_RISK_10_TO_LT_20,
            ),
            ChipViewItemModel(
                name = "20% to <30%",
                type = FollowUpDefinedParams.CVD_RISK_20_TO_LT_30,
            ),
            ChipViewItemModel(
                name = "30% and Above",
                type = FollowUpDefinedParams.CVD_RISK_30_AND_ABOVE,
            ),
        )

    fun getCvdRiskStatus() =
        listOf(
            ChipViewItemModel(
                name = context.getString(R.string.crisis),
                type = FollowUpDefinedParams.RISK_STATUS_HIGH,
            ),
            ChipViewItemModel(
                name = context.getString(R.string.low),
                type = FollowUpDefinedParams.RISK_STATUS_LOW,
            ),
            ChipViewItemModel(
                name = context.getString(R.string.normal),
                type = FollowUpDefinedParams.RISK_STATUS_NORMAL,
            ),
        )

    fun getDaysSinceLastCall() =
        listOf(
            ChipViewItemModel(
                name = "=10 days",
                type = FollowUpDefinedParams.DAYS_SINCE_LAST_CALL_EQ_10,
            ),
            ChipViewItemModel(
                name = ">10 days",
                type = FollowUpDefinedParams.DAYS_SINCE_LAST_CALL_GT_10,
            ),
            ChipViewItemModel(
                name = "<10 days",
                type = FollowUpDefinedParams.DAYS_SINCE_LAST_CALL_LT_10,
            ),
        )

    fun addCallHistory() {
        viewModelScope.launch(dispatcherIO) {
            selectedFollowUpDetail?.let {
                addCallHistoryLiveData.postLoading()
                val wrongNumber = if (!CommonUtils.isHealthScreener()) {
                    reason?.equals(
                        DefinedParams.WRONG_NUMBER,
                        ignoreCase = true,
                    ) == true
                } else {
                    callResultStatus == FollowUpCallStatus.WRONG_NUMBER
                }
                followUpRepository.addCallHistory(
                    it.id,
                    callType,
                    callResultStatus,
                    isWillingToVisitUHC,
                    reason,
                    otherReason,
                    wrongNumber,
                    calculateTotalTimeTaken(),
                    screeningRetryAttempts,
                    callDateDaysMagnitude,
                )
                setAnalyticsFollowUpData(
                    it.id,
                    it.patientId,
                    callResultStatus,
                    it.patientStatus,
                    reason,
                    SecuredPreference.getString(DefinedParams.FollowUpStartTiming),
                )
                addCallHistoryLiveData.postSuccess(true)
            }
        }
    }

    /**
     * Calculate total time taken during the call in miutes
     */
    private fun calculateTotalTimeTaken(): Double? =
        callStartTime?.let { startTime ->
            val endTime = callEndTime ?: System.currentTimeMillis()
            val durationInMillis = endTime - startTime
            durationInMillis / TimeUnit.MINUTES.toMillis(1).toDouble()
        }

    fun triggerCall() {
        triggerCallLiveData.value = true
    }

    fun callTriggered() {
        triggerCallLiveData.value = false
    }

    fun getVillages() {
        launch {
            villagesLiveData.postValue(
                metaRepository.getAllVillageEntity().map {
                    ChipViewItemModel(id = it.id, name = it.name)
                },
            )
        }
    }

    fun isNonProdEnv() = isNonProd
}
