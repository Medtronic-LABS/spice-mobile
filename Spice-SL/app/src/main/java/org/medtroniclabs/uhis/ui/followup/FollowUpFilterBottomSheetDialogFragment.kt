package org.medtroniclabs.uhis.ui.followup

import android.app.DatePickerDialog
import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.gone
import org.medtroniclabs.uhis.appextensions.visible
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DateUtils
import org.medtroniclabs.uhis.common.ViewUtils
import org.medtroniclabs.uhis.data.model.ChipViewItemModel
import org.medtroniclabs.uhis.data.offlinesync.model.FollowUpCallStatus
import org.medtroniclabs.uhis.databinding.FollowupFilterBottomSheetDialogBinding
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.ui.BaseBottomSheetDialogFragment
import org.medtroniclabs.uhis.ui.TagListCustomView
import org.medtroniclabs.uhis.ui.assessment.utils.AssessmentUtil
import org.medtroniclabs.uhis.ui.followup.viewmodel.FollowUpViewModel
import java.time.LocalDate
import java.time.ZoneOffset

class FollowUpFilterBottomSheetDialogFragment : BaseBottomSheetDialogFragment(), View.OnClickListener {
    private var binding by viewBinding<FollowupFilterBottomSheetDialogBinding>()
    private var unionListTagView by viewReference<TagListCustomView>()
    private var ssListTagView by viewReference<TagListCustomView>()
    private var villageListTagView by viewReference<TagListCustomView>()
    private var dataRangesListTagView by viewReference<TagListCustomView>()
    private var referralReasonTagView by viewReference<TagListCustomView>()
    private var ncdReasonTagView by viewReference<TagListCustomView>()
    private var ncdReferralToTagView by viewReference<TagListCustomView>()
    private var remainingAttemptTagView by viewReference<TagListCustomView>()
    private var callStatusTagView by viewReference<TagListCustomView>()
    private var cvdRiskTagView by viewReference<TagListCustomView>()
    private var riskStatusTagView by viewReference<TagListCustomView>()
    private var daysSinceLastCallTagView by viewReference<TagListCustomView>()
    private var datePickerDialog: DatePickerDialog? = null
    private val viewModel: FollowUpViewModel by activityViewModels()

    companion object {
        const val TAG = "FollowUpFilterBottomSheetDialogFragment"

        fun newInstance(): FollowUpFilterBottomSheetDialogFragment = FollowUpFilterBottomSheetDialogFragment()
    }

    override fun getTheme(): Int = R.style.DialogStyle

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        BottomSheetDialog(requireContext(), theme).apply {
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = FollowupFilterBottomSheetDialogBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        initView()
        initializeListeners()
        attachObservers()
        if (isReferredTab()) {
            viewModel.getVillages()
        } else {
            viewModel.getShashtyaShebikas()
        }
    }

    override fun onDestroyView() {
        datePickerDialog?.dismiss()
        datePickerDialog = null
        super.onDestroyView()
    }

    private fun enableConfirm() {
        val isCustomizedOptionSelected =
            dataRangesListTagView
                .getSelectedTags()
                .any { it.name == FollowUpDefinedParams.FILTER_CUSTOMIZE }

        val isDateRangeValid = if (dataRangesListTagView.getSelectedTags().isNotEmpty()) {
            if (isCustomizedOptionSelected) {
                !(binding.etFromDate.text.isEmpty() || binding.etToDate.text.isEmpty())
            } else {
                true
            }
        } else {
            false
        }

        val isSSValid = if (!isReferredTab()) {
            if (isCustomizedOptionSelected) {
                isDateRangeValid && ssListTagView.getSelectedTags().isNotEmpty()
            } else {
                ssListTagView.getSelectedTags().isNotEmpty()
            }
        } else {
            false
        }

        val isUnionValid = if (isReferredTab()) {
            unionListTagView.getSelectedTags().isNotEmpty()
        } else {
            false
        }

        val isVillageValid = if (isCustomizedOptionSelected) {
            isDateRangeValid && villageListTagView.getSelectedTags().isNotEmpty()
        } else {
            villageListTagView.getSelectedTags().isNotEmpty()
        }

        val isValidReferralReasons = if (!isReferredTab()) {
            if (isCustomizedOptionSelected) {
                isDateRangeValid && referralReasonTagView.getSelectedTags().isNotEmpty()
            } else {
                referralReasonTagView.getSelectedTags().isNotEmpty()
            }
        } else {
            false
        }

        val isValidReason = if (isReferredTab()) {
            ncdReasonTagView.getSelectedTags().isNotEmpty()
        } else {
            false
        }

        val isValidReferralTo = if (isReferredTab()) {
            ncdReferralToTagView.getSelectedTags().isNotEmpty()
        } else {
            false
        }

        val isValidRemainingAttempt = if (isReferredTab()) {
            remainingAttemptTagView.getSelectedTags().isNotEmpty()
        } else {
            false
        }

        val isValidCallStatus = if (isReferredTab()) {
            callStatusTagView.getSelectedTags().isNotEmpty()
        } else {
            false
        }

        val isValidCvdRisk = if (isReferredTab()) {
            cvdRiskTagView.getSelectedTags().isNotEmpty()
        } else {
            false
        }

        val isValidRiskStatus = if (isReferredTab()) {
            riskStatusTagView.getSelectedTags().isNotEmpty()
        } else {
            false
        }

        val isValidDaysSinceLastCall = if (isReferredTab()) {
            daysSinceLastCallTagView.getSelectedTags().isNotEmpty()
        } else {
            false
        }

        binding.btnApply.isEnabled =
            isSSValid ||
            isUnionValid ||
            isVillageValid ||
            isDateRangeValid ||
            isValidReferralReasons ||
            isValidReason ||
            isValidReferralTo ||
            isValidRemainingAttempt ||
            isValidCallStatus ||
            isValidCvdRisk ||
            isValidRiskStatus ||
            isValidDaysSinceLastCall
    }

    private fun initializeListeners() {
        binding.btnApply.safeClickListener(this)
        binding.btnCancel.safeClickListener(this)
    }

    private fun attachObservers() {
        viewModel.villagesLiveData.observe(viewLifecycleOwner) { unions ->
            unionListTagView.addChipItemList(
                unions,
                viewModel.getFilterData()?.selectedUnions,
            )
            val selectedUnions = viewModel.getFilterData()?.selectedUnions
            if (!selectedUnions.isNullOrEmpty()) {
                viewModel.onVillageSelected(selectedUnions)
            }
            enableConfirm()
        }
        viewModel.shashthyaShebikasLiveData.observe(viewLifecycleOwner) {
            ssListTagView.addChipItemList(
                it,
                viewModel.getFilterData()?.selectedShashtyaShebikas,
            )
        }
        viewModel.subVillagesLiveData.observe(viewLifecycleOwner) {
            binding.villageChipGroup.clearCheck()
            if (it.isEmpty()) {
                hideVillage()
            } else {
                binding.tvVillageTitle.visible()
                binding.villageChipGroup.visible()
            }
            villageListTagView.addChipItemList(
                it,
                viewModel.getFilterData()?.selectedVillages,
            )
        }
    }

    private fun initView() {
        // Hide village(sub-village) initially
        hideVillage()

        if (isReferredTab()) {
            // Hide SS for referred tabs
            hideSS()
            // Hide date range for referred tabs
            hideDateRange()
            // Hide referral reason, as NCD is only reason for referred tabs
            hideReferralReason()
        } else {
            // Hide Union for non referred tabs
            hideUnion()
            // Hide NCD reason for non referred tabs
            hideReason()
            // Hide NCD referral for nen referred tabs
            hideReferredTo()
            // Hide remaining attempt for non referred tabs
            hideRemainingAttempt()
            // Hide call status for non referred tabs
            hideCallStatus()
            // Hide CVD risk, risk status and days since last call for non referred tabs
            hideCvdRisk()
            hideRiskStatus()
            hideDaysSinceLastCall()
        }

        ssListTagView = TagListCustomView(binding.root.context, binding.ssChipGroup, true) { _, _, _ ->
            val selectedTags = ssListTagView.getSelectedTags()
            if (selectedTags.isEmpty()) {
                viewModel.clearSubVillages()
                hideVillage()
            } else {
                viewModel.onShashtyaShebikaSelected(selectedTags)
            }
            enableConfirm()
        }

        unionListTagView = TagListCustomView(binding.root.context, binding.unionChipGroup) { _, _, _ ->
            val selectedTags = unionListTagView.getSelectedTags()
            if (selectedTags.isEmpty()) {
                viewModel.clearSubVillages()
                hideVillage()
            } else {
                viewModel.onVillageSelected(selectedTags)
            }
            enableConfirm()
        }

        villageListTagView =
            TagListCustomView(binding.root.context, binding.villageChipGroup) { _, _, _ ->
                enableConfirm()
            }

        referralReasonTagView =
            TagListCustomView(binding.root.context, binding.cgReferralReason, true) { _, _, _ ->
                enableConfirm()
            }

        ncdReasonTagView = TagListCustomView(binding.root.context, binding.cgNcdReason, true) { _, _, _ ->
            enableConfirm()
        }

        ncdReferralToTagView = TagListCustomView(binding.root.context, binding.cgNcdReferral, true) { _, _, _ ->
            enableConfirm()
        }

        remainingAttemptTagView = TagListCustomView(binding.root.context, binding.cgRemainingAttempt, true) { _, _, _ ->
            enableConfirm()
        }

        callStatusTagView = TagListCustomView(binding.root.context, binding.cgCallStatus, true) { _, _, _ ->
            enableConfirm()
        }

        cvdRiskTagView = TagListCustomView(binding.root.context, binding.cgCvdRisk, true) { _, _, _ ->
            enableConfirm()
        }

        riskStatusTagView = TagListCustomView(binding.root.context, binding.cgRiskStatus, true) { _, _, _ ->
            enableConfirm()
        }

        daysSinceLastCallTagView = TagListCustomView(binding.root.context, binding.cgDaysSinceLastCall, true) { _, _, _ ->
            enableConfirm()
        }

        dataRangesListTagView =
            TagListCustomView(
                binding.root.context,
                binding.dateRangeChipGroup,
            ) { _, _, _ ->
                if (dataRangesListTagView.getSelectedTags().isEmpty()) {
                    goneDatePicker()
                } else {
                    val isCustomized =
                        dataRangesListTagView
                            .getSelectedTags()
                            .any { it.name == FollowUpDefinedParams.FILTER_CUSTOMIZE }
                    if (isCustomized) {
                        binding.clDateRange.visibility = View.VISIBLE
                        binding.tvApplyError.visibility = View.GONE
                    } else {
                        goneDatePicker()
                    }
                }
                enableConfirm()
            }
        composeStatusListChipView()
        binding.etFromDate.safeClickListener(this)
        binding.etToDate.safeClickListener(this)
    }

    /**
     * Hide village group and clear selection
     */
    private fun hideVillage() {
        binding.tvVillageTitle.gone()
        binding.villageChipGroup.gone()
        binding.villageChipGroup.clearCheck()
    }

    /**
     * Hide ncd reason and clear selection
     */
    private fun hideReason() {
        binding.tvNcdReason.gone()
        binding.cgNcdReason.gone()
        binding.cgNcdReason.clearCheck()
    }

    /**
     * Hide referral reason, as this will be only NCD
     */
    private fun hideReferralReason() {
        binding.tvReferralReason.gone()
        binding.cgReferralReason.gone()
        binding.cgReferralReason.clearCheck()
    }

    /**
     * Hide ncd referral to and clear selection
     */
    private fun hideReferredTo() {
        binding.tvNcdReferral.gone()
        binding.cgNcdReferral.gone()
        binding.cgNcdReferral.clearCheck()
    }

    private fun hideUnion() {
        binding.tvUnionTitle.gone()
        binding.unionChipGroup.gone()
        binding.unionChipGroup.clearCheck()
    }

    private fun hideRemainingAttempt() {
        binding.tvRemainingAttemptTitle.gone()
        binding.cgRemainingAttempt.gone()
        binding.cgRemainingAttempt.clearCheck()
    }

    private fun hideCallStatus() {
        binding.tvCallStatusTitle.gone()
        binding.cgCallStatus.gone()
        binding.cgCallStatus.clearCheck()
    }

    private fun hideCvdRisk() {
        binding.tvCvdRisk.gone()
        binding.cgCvdRisk.gone()
        binding.cgCvdRisk.clearCheck()
    }

    private fun hideRiskStatus() {
        binding.tvRiskStatus.gone()
        binding.cgRiskStatus.gone()
        binding.cgRiskStatus.clearCheck()
    }

    private fun hideDaysSinceLastCall() {
        binding.tvDaysSinceLastCall.gone()
        binding.cgDaysSinceLastCall.gone()
        binding.cgDaysSinceLastCall.clearCheck()
    }

    private fun hideDateRange() {
        binding.tvDateRange.gone()
        binding.dateRangeChipGroup.gone()
        binding.dateRangeChipGroup.clearCheck()
        binding.clDateRange.gone()
    }

    private fun hideSS() {
        binding.tvSsTitle.gone()
        binding.ssChipGroup.gone()
        binding.ssChipGroup.clearCheck()
    }

    private fun isReferredTab(): Boolean = viewModel.getFilterData()?.type == FollowUpDefinedParams.FU_TYPE_REFERRED

    private fun goneDatePicker() {
        binding.etFromDate.text = ""
        binding.etToDate.text = ""
        binding.tvApplyError.visibility = View.GONE
        binding.etFromDateError.visibility = View.GONE
        binding.clDateRange.visibility = View.GONE
    }

    private fun composeStatusListChipView() {
        binding.etFromDate.text = viewModel.getFilterData()?.fromDate ?: ""
        binding.etToDate.text = viewModel.getFilterData()?.toDate ?: ""

        val itemList = viewModel.getDateRange()
        val statusList = ArrayList<ChipViewItemModel>()
        itemList.forEach {
            statusList.add(
                ChipViewItemModel(name = it),
            )
        }

        dataRangesListTagView.addChipItemList(
            statusList,
            viewModel.getFilterData()?.selectedDateRange,
        )

        val referralReasonList = viewModel.getReferralReasons().map {
            ChipViewItemModel(
                name = AssessmentUtil.mapServiceToServiceName(it, requireContext()),
                type = it,
            )
        }
        referralReasonTagView.addChipItemList(
            referralReasonList,
            viewModel.getFilterData()?.selectedReferralReasons,
        )

        ncdReasonTagView.addChipItemList(
            viewModel.getNCDReason(),
            viewModel.getFilterData()?.ncdSelectedReasons,
        )

        ncdReferralToTagView.addChipItemList(
            viewModel.getNcdReferralFacility(),
            viewModel.getFilterData()?.ncdSelectedReferralTo,
        )

        if (isReferredTab()) {
            val remainingAttemptItems = (1..viewModel.screeningRetryAttempts).map { attempt ->
                ChipViewItemModel(
                    id = attempt.toLong(),
                    name = CommonUtils.formatCountForCurrentLocale(attempt),
                )
            }
            remainingAttemptTagView.addChipItemList(remainingAttemptItems, viewModel.getFilterData()?.remainingAttempt)

            val callStatusItems = listOf(
                ChipViewItemModel(
                    name = getString(R.string.successful),
                    type = FollowUpCallStatus.SUCCESSFUL.name,
                ),
                ChipViewItemModel(
                    name = getString(R.string.unsuccessful),
                    type = FollowUpCallStatus.UNSUCCESSFUL.name,
                ),
            )
            callStatusTagView.addChipItemList(callStatusItems, viewModel.getFilterData()?.callStatus)

            cvdRiskTagView.addChipItemList(
                viewModel.getCvdRisk(),
                viewModel.getFilterData()?.cvdRisk,
            )

            riskStatusTagView.addChipItemList(
                viewModel.getCvdRiskStatus(),
                viewModel.getFilterData()?.riskStatus,
            )

            daysSinceLastCallTagView.addChipItemList(
                viewModel.getDaysSinceLastCall(),
                viewModel.getFilterData()?.daysSinceLastCall,
            )
        }
    }

    override fun onClick(view: View) {
        when (view.id) {
            R.id.btnApply -> {
                applyFilter()
            }

            binding.etFromDate.id -> {
                binding.etFromDateError.visibility = View.GONE
                binding.tvApplyError.visibility = View.GONE
                showDatePickerDialog(true, binding.etFromDate.text.toString())
            }

            binding.etToDate.id -> {
                if (binding.etFromDate.text
                        .toString()
                        .isNotEmpty()
                ) {
                    showDatePickerDialog(false, binding.etToDate.text.toString())
                } else {
                    binding.etFromDateError.visibility = View.VISIBLE
                    binding.etFromDateError.text = getString(R.string.Select_Date)
                }
                enableConfirm()
            }

            R.id.btnCancel -> {
                viewModel.setAnalyticsData(eventName = getFilterCancelEvent())
                viewModel.updateFollowUpFilter(
                    selectedShashthyaShebikas = listOf(),
                    selectedUnions = listOf(),
                    selectedVillages = listOf(),
                    selectedDateRange = listOf(),
                    selectedReferralReasons = listOf(),
                    ncdSelectedReason = listOf(),
                    ncdSelectedReferralTo = listOf(),
                    fromDate = "",
                    toDate = "",
                    remainingAttempt = listOf(),
                    callStatus = listOf(),
                    cvdRisk = listOf(),
                    riskStatus = listOf(),
                    daysSinceLastCall = listOf(),
                )
                viewModel.clearSubVillages()
                ssListTagView.clearSelection()
                unionListTagView.clearSelection()
                villageListTagView.clearSelection()
                dataRangesListTagView.clearSelection()
                referralReasonTagView.clearSelection()
                ncdReasonTagView.clearSelection()
                ncdReferralToTagView.clearSelection()
                remainingAttemptTagView.clearSelection()
                callStatusTagView.clearSelection()
                cvdRiskTagView.clearSelection()
                riskStatusTagView.clearSelection()
                daysSinceLastCallTagView.clearSelection()
                dismiss()
            }
        }
    }

    private fun applyFilter() {
        viewModel.setAnalyticsData(
            eventName = getFilterApplyEvent(),
            additionalParams = mapOf(AnalyticsDefinedParams.APPLIED_FILTERS to getAppliedFiltersSummary()),
        )
        viewModel.updateFollowUpFilter(
            selectedShashthyaShebikas = ssListTagView.getSelectedTags(),
            selectedUnions = unionListTagView.getSelectedTags(),
            selectedVillages = villageListTagView.getSelectedTags(),
            selectedDateRange = dataRangesListTagView.getSelectedTags(),
            selectedReferralReasons = referralReasonTagView.getSelectedTags(),
            ncdSelectedReason = ncdReasonTagView.getSelectedTags(),
            ncdSelectedReferralTo = ncdReferralToTagView.getSelectedTags(),
            fromDate = binding.etFromDate.text.toString(),
            toDate = binding.etToDate.text.toString(),
            remainingAttempt = remainingAttemptTagView.getSelectedTags(),
            callStatus = callStatusTagView.getSelectedTags(),
            cvdRisk = cvdRiskTagView.getSelectedTags(),
            riskStatus = riskStatusTagView.getSelectedTags(),
            daysSinceLastCall = daysSinceLastCallTagView.getSelectedTags(),
        )
        dismiss()
    }

    private fun getFilterCancelEvent(): String =
        if (isReferredTab()) {
            AnalyticsDefinedParams.REFERRED_FILTER_CANCEL_TRIGGERED
        } else {
            AnalyticsDefinedParams.SCHEDULED_VISIT_FILTER_CANCEL_TRIGGERED
        }

    private fun getFilterApplyEvent(): String =
        if (isReferredTab()) {
            AnalyticsDefinedParams.REFERRED_FILTER_APPLY_TRIGGERED
        } else {
            AnalyticsDefinedParams.SCHEDULED_VISIT_FILTER_APPLY_TRIGGERED
        }

    private fun getAppliedFiltersSummary(): String {
        val parts = mutableListOf<String>()

        fun addIfNotEmpty(
            label: String,
            tagView: TagListCustomView,
        ) {
            val selected = tagView.getSelectedTags()
            if (selected.isNotEmpty()) {
                parts.add("$label=${selected.joinToString(",") { it.name }}")
            }
        }
        addIfNotEmpty("shashtyaShebika", ssListTagView)
        addIfNotEmpty("union", unionListTagView)
        addIfNotEmpty("village", villageListTagView)
        addIfNotEmpty("dateRange", dataRangesListTagView)
        addIfNotEmpty("referralReason", referralReasonTagView)
        addIfNotEmpty("reason", ncdReasonTagView)
        addIfNotEmpty("referredTo", ncdReferralToTagView)
        addIfNotEmpty("remainingAttempt", remainingAttemptTagView)
        addIfNotEmpty("callStatus", callStatusTagView)
        addIfNotEmpty("cvdRisk", cvdRiskTagView)
        addIfNotEmpty("riskStatus", riskStatusTagView)
        addIfNotEmpty("daysSinceLastCall", daysSinceLastCallTagView)
        if (binding.etFromDate.text.isNotEmpty()) parts.add("fromDate=${binding.etFromDate.text}")
        if (binding.etToDate.text.isNotEmpty()) parts.add("toDate=${binding.etToDate.text}")
        return if (parts.isEmpty()) "No filters applied" else parts.joinToString(", ")
    }

    private fun showDatePickerDialog(
        isFromDate: Boolean,
        text: String?,
    ) {
        var date: Triple<Int?, Int?, Int?>? = null
        if (!text.isNullOrBlank()) {
            date = DateUtils.convertedMMMToddMM(text)
        }
        val minMaxDate = getMinDate(isFromDate)
        if (datePickerDialog == null) {
            datePickerDialog = ViewUtils.showDatePicker(
                context = requireContext(),
                disableFutureDate = false,
                date = date,
                minDate = minMaxDate.first,
                maxDate = getMaxDate(),
                cancelCallBack = { datePickerDialog = null },
            ) { _, year, month, dayOfMonth ->
                DateUtils
                    .convertDateTimeToDate(
                        "$dayOfMonth-$month-$year",
                        DateUtils.DATE_FORMAT_ddMMyyyy,
                        DateUtils.DATE_ddMMyyyy,
                    ).let { stringDate ->
                        if (isFromDate) {
                            binding.etFromDate.text = stringDate
                            binding.etToDate.text = ""
                        } else {
                            binding.etToDate.text = stringDate
                        }
                    }
                enableConfirm()
                datePickerDialog = null
            }
        }
    }

    private fun getMinDate(isFromDate: Boolean): Pair<Long?, Long?> {
        val fromDate = binding.etFromDate.text?.toString()
        val toDate = binding.etToDate.text?.toString()
        return if (isFromDate) {
            if (!toDate.isNullOrBlank()) {
                Pair(null, DateUtils.convertDateToLong(toDate, DateUtils.DATE_ddMMyyyy))
            } else {
                Pair(null, System.currentTimeMillis())
            }
        } else {
            if (!fromDate.isNullOrBlank()) {
                Pair(
                    DateUtils.convertDateToLong(fromDate, DateUtils.DATE_ddMMyyyy),
                    System.currentTimeMillis(),
                )
            } else {
                Pair(null, System.currentTimeMillis())
            }
        }
    }

    private fun getMaxDate(): Long {
        val localDate = LocalDate.now().atStartOfDay()
        return localDate.plusDays(2).toInstant(ZoneOffset.UTC).toEpochMilli()
    }

    override fun getUserJourney(): String =
        if (isReferredTab()) {
            AnalyticsDefinedParams.REFERRED_FILTER_DIALOG
        } else {
            AnalyticsDefinedParams.SCHEDULED_VISIT_FILTER_DIALOG
        }
}
