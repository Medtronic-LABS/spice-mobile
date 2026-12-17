package org.medtroniclabs.uhis.ui.assessment.fragment

import android.app.DatePickerDialog
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.view.setPadding
import androidx.core.view.updateMarginsRelative
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.activityViewModels
import dagger.hilt.android.AndroidEntryPoint
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.gone
import org.medtroniclabs.uhis.appextensions.visible
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DateUtils
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.common.StringConverter
import org.medtroniclabs.uhis.common.ViewUtils
import org.medtroniclabs.uhis.databinding.CardLayoutBinding
import org.medtroniclabs.uhis.databinding.FragmentRmnchSummaryBinding
import org.medtroniclabs.uhis.formgeneration.FormGenerator
import org.medtroniclabs.uhis.formgeneration.config.ViewType
import org.medtroniclabs.uhis.formgeneration.extension.px
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.formgeneration.listener.EmptyFormEventListener
import org.medtroniclabs.uhis.formgeneration.resolveSummaryLayouts
import org.medtroniclabs.uhis.formgeneration.utility.CustomSpinnerAdapterCustomLayout
import org.medtroniclabs.uhis.ui.BaseFragment
import org.medtroniclabs.uhis.ui.assessment.AssessmentCommonUtils
import org.medtroniclabs.uhis.ui.assessment.AssessmentCommonUtils.addViewSummaryLayout
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.BMI
import org.medtroniclabs.uhis.ui.assessment.referrallogic.utils.ReferralStatus
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH.ChildHoodVisit
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH.getValueFromMap
import org.medtroniclabs.uhis.ui.assessment.viewmodel.AssessmentViewModel
import java.util.Calendar
import kotlin.collections.get

@AndroidEntryPoint
class AssessmentRMNCHSummaryFragment : BaseFragment<FragmentRmnchSummaryBinding>(), View.OnClickListener {
    private val viewModel: AssessmentViewModel by activityViewModels()

    private lateinit var formGenerator: FormGenerator

    private var datePickerDialog: DatePickerDialog? = null

    /**
     * Max date in case of PNC
     */
    private var maxDate: Calendar? = null

    // Variables to collect summary data for saving to PregnancyDetail

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ): FragmentRmnchSummaryBinding = FragmentRmnchSummaryBinding.inflate(inflater, container, false)

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        setListener()
        formGenerator = FormGenerator(
            requireContext(),
            binding.llForm,
            EmptyFormEventListener(),
            binding.scrollView,
            translate = isTranslationEnabled,
        )
        viewModel.summaryFormLayoutsLiveData.observe(viewLifecycleOwner) {
            initSummaryViewByWorkFlowName()
        }
        viewModel.getSummaryFormData(viewModel.workflowName.orEmpty())
        binding.etNextFollowUpDate.background = ContextCompat.getDrawable(requireContext(), R.drawable.edittext_background)
        val background = binding.etNextFollowUpDate.background as? GradientDrawable
        background?.setStroke(resources.getDimensionPixelSize(R.dimen._1sdp), ContextCompat.getColor(requireContext(), R.color.edittext_stroke))
    }

    override fun onDestroyView() {
        datePickerDialog?.dismiss()
        datePickerDialog = null
        super.onDestroyView()
    }

    override fun getUserJourney(): String = "${viewModel.eventName} ${AnalyticsDefinedParams.SUMMARY} ${AnalyticsDefinedParams.SCREEN}"

    private fun setListener() {
        binding.btnDone.safeClickListener(this)
        binding.etNextFollowUpDate.safeClickListener(this)
        binding.etNextFollowUpDate.addTextChangedListener {
            binding.btnDone.isEnabled = !it.isNullOrEmpty()
        }
    }

    private fun updateStatusBar() {
        when (viewModel.referralStatus) {
            ReferralStatus.Referred.name -> {
                binding.riskResultLayout.backgroundTintList =
                    ContextCompat.getColorStateList(requireContext(), R.color.attention_color)
                binding.riskResultLayout.text = getString(R.string.referred_for_further_assessment)
                binding.etPhuChange.visible()
                binding.labelPhuReferred.visible()
            }

            ReferralStatus.OnTreatment.name -> {
                binding.riskResultLayout.backgroundTintList =
                    ContextCompat.getColorStateList(requireContext(), R.color.red_risk_moderate)
                binding.riskResultLayout.text = getString(R.string.patient_on_treatment)
                binding.etPhuChange.gone()
                binding.labelPhuReferred.gone()
            }

            else -> {
                binding.riskResultLayout.backgroundTintList =
                    ContextCompat.getColorStateList(requireContext(), R.color.green_attention_color)
                // Change no referral status display in case of childhood visit
                if (viewModel.workflowName == ChildHoodVisit) {
                    binding.riskResultLayout.text = getString(R.string.no_referral_required)
                } else {
                    binding.riskResultLayout.text = getString(R.string.no_refferral_treatment_required)
                }
                binding.etPhuChange.gone()
                binding.labelPhuReferred.gone()
            }
        }
    }

    private fun initSummaryViewByWorkFlowName() {
        viewModel.assessmentStringLiveData.value?.let { mapString ->
            val map = StringConverter.stringToMap(mapString)
            binding.parentLayout.removeAllViews()
            if (viewModel.workflowName == RMNCH.ChildHoodVisit) {
                bindRmnchSummaryView(
                    getString(R.string.child_status),
                    getStatus(viewModel.referralStatus) ?: getString(R.string.seperator_hyphen),
                )
            }

            when (viewModel.workflowName) {
                RMNCH.PNC -> {
                    bindPNCSummary(map)
                }

                RMNCH.ANC -> {
                    bindAncSummary(map)
                }

                else -> {
                    bindChildHoodSummary(map)
                }
            }
        }
    }

    /**
     * Binds summary for ANC
     */
    private fun bindAncSummary(map: HashMap<String, Any>) {
        // Find the index right after the result card to insert the gaps card
        val resultCardIndex = binding.scrollViewLL.indexOfChild(binding.resultCardView)
        val insertIndex = if (resultCardIndex >= 0) resultCardIndex + 1 else -1

        updateStatusBar()
        binding.tvTitle.setText(R.string.assessment_result)
        binding.labelPhuReferred.setText(R.string.referral_health_facility)

        // Set follow-up date to 4 weeks (28 days) from current date
        val fourWeeksFromNow = DateUtils.getDateAfterDays(28)
        binding.etNextFollowUpDate.text = fourWeeksFromNow
        updateFollowUpDate(fourWeeksFromNow)

        // Load Referral Facility spinner options from JSON
        loadReferralFacilityOptions()

        // For ANC workflow, render Result section with only highRiskPregnantWoman and gapsInAnc
        // (Counselling fields will be rendered separately after this block)
        // First, read values to check if referral facility should be shown
        val ancMap = map[RMNCH.ANC] as? Map<*, *>
        val summaryGroup = ancMap?.get(AssessmentDefinedParams.GROUP_SUMMARY) as? Map<*, *>
        val highRiskList = (summaryGroup?.get(AssessmentDefinedParams.HIGH_RISK_PREGNANT_WOMAN) as? Map<*, *>)
        var riskText = ""
        if (!highRiskList.isNullOrEmpty()) {
            val urgentReferralList = highRiskList[RMNCH.AncPncReferralType.URGENT.name] as? List<String>
            val nonUrgentReferralList = highRiskList[RMNCH.AncPncReferralType.NON_URGENT.name] as? List<String>
            if (!urgentReferralList.isNullOrEmpty()) {
                with(AssessmentCommonUtils.getTextSummaryLabelLayoutBinding(context)) {
                    root.setPadding(0)
                    with(tvTitle) {
                        setText(R.string.emergency_referral)
                        setTypeface(null, Typeface.BOLD)
                    }
                    binding.parentLayout.addView(root)
                }
                riskText = getString(R.string.rmnch_emergency_referral_message)
                urgentReferralList.forEach { condition ->
                    with(AssessmentCommonUtils.getTextSummaryLabelLayoutBinding(context)) {
                        root.setPadding(0)
                        with(tvTitle) {
                            setPadding(8.px)
                            text = "  • ${RMNCH.getDisplayCondition(condition, isTranslationEnabled)}" // Use bigger bullet (•)
                            setTextColor(ContextCompat.getColor(requireContext(), R.color.red_risk))
                            setBackgroundResource(R.drawable.bg_high_risk)
                        }
                        binding.parentLayout.addView(root)
                    }
                }
            }
            if (!nonUrgentReferralList.isNullOrEmpty()) {
                with(AssessmentCommonUtils.getTextSummaryLabelLayoutBinding(context)) {
                    root.setPadding(0)
                    with(tvTitle) {
                        setText(R.string.non_emergency_referral)
                        setTypeface(null, Typeface.BOLD)
                    }
                    binding.parentLayout.addView(root)
                }
                if (riskText.isBlank()) {
                    riskText = getString(R.string.rmnch_non_emergency_referral_message)
                }
                nonUrgentReferralList.forEach { condition ->
                    with(AssessmentCommonUtils.getTextSummaryLabelLayoutBinding(context)) {
                        root.setPadding(0)
                        with(tvTitle) {
                            setPadding(8.px)
                            text = "  • ${RMNCH.getDisplayCondition(condition, isTranslationEnabled)}" // Use bigger bullet (•)
                            setTextColor(ContextCompat.getColor(requireContext(), R.color.low_risk_color))
                            setBackgroundResource(R.drawable.bg_low_risk)
                        }
                        binding.parentLayout.addView(root)
                    }
                }
            }
        } else {
            binding.resultCardView.gone()
        }
        val gapsList = (summaryGroup?.get(AssessmentDefinedParams.GAPS_IN_ANC) as? List<String>)
        if (!gapsList.isNullOrEmpty()) {
            val gapsCardBinding = getCounsellingCardBinding()
            gapsCardBinding.cardTitle.setText(R.string.gaps_in_anc)
            gapsList.forEach { condition ->
                with(AssessmentCommonUtils.getTextSummaryLabelLayoutBinding(context)) {
                    root.setPadding(0)
                    with(tvTitle) {
                        setPadding(8.px)
                        text = "  • ${RMNCH.getDisplayCondition(condition, isTranslationEnabled)}" // Use bigger bullet (•)
                        setBackgroundResource(R.drawable.bg_gaps)
                    }
                    gapsCardBinding.llFamilyRoot.addView(root)
                }
            }
            val layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            layoutParams.updateMarginsRelative(start = 6.px, end = 6.px)
            // Insert gaps card
            if (insertIndex >= 0) {
                binding.scrollViewLL.addView(gapsCardBinding.root, insertIndex, layoutParams)
            } else {
                // Fallback: add to end
                binding.scrollViewLL.addView(gapsCardBinding.root, layoutParams)
            }
        }
        if (riskText.isNotBlank()) {
            binding.riskResultLayout.text = riskText
        }
        bindAncInstructions(ancMap)
    }

    /**
     * Draws ANC counselling into [R.id.llForm] from the summary form.
     *
     * Nutrition counselling is one card in that form.
     * The food message is shown when hemoglobin is normal.
     * The card stays hidden when no row matches, which covers anemia.
     */
    private fun bindAncInstructions(ancMap: Map<*, *>?) {
        val summaryLayouts = viewModel.summaryFormLayoutsLiveData.value
            ?.data
            ?.formLayout
            .orEmpty()
        val answerLayouts = viewModel.formLayoutsLiveData.value
            ?.data
            ?.formLayout
            .orEmpty()
        formGenerator.populateViews(
            resolveSummaryLayouts(summaryLayouts, ancSummaryAnswers(ancMap), answerLayouts),
        )
    }

    /**
     * Adds the saved screening answers plus the gestational age in weeks.
     *
     * Weeks are not a visit field. The summary conditions read them by id.
     */
    private fun ancSummaryAnswers(ancMap: Map<*, *>?): Map<String, Any> {
        val answers = HashMap<String, Any>()
        ancMap?.forEach { (key, value) ->
            if (key is String && value != null) {
                answers[key] = value
            }
        }
        viewModel.pregnancyDetailLiveData.value?.let {
            it.lastMenstrualPeriod?.let { lmp ->
                val weeks = DateUtils.calculateGestationalAge(DateUtils.getLastMenstrualDate(lmp)).first
                if (weeks >= 0) {
                    answers[GESTATIONAL_AGE_WEEKS] = weeks
                }
            }
            it.ancBmi?.let { ancBmi ->
                if (ancBmi >= 0) {
                    answers[BMI] = ancBmi
                }
            }
        }
        return answers
    }

    /**
     * Binds summary for PNC
     */
    private fun bindPNCSummary(map: HashMap<String, Any>) {
        // Find the index right after the result card to insert the gaps card
        val resultCardIndex = binding.scrollViewLL.indexOfChild(binding.resultCardView)
        val insertIndex = if (resultCardIndex >= 0) resultCardIndex + 1 else -1

        updateStatusBar()
        binding.tvTitle.setText(R.string.assessment_result)
        binding.labelPhuReferred.setText(R.string.referral_health_facility)

        val pncMap = map[RMNCH.PNC] as? Map<String, Any>
        val maternalHealth = pncMap?.get(RMNCH.ID_MATERNAL_HEALTH_ASSESSMENT) as? Map<*, *>
        val daysSinceDelivery = CommonUtils.getInteger(maternalHealth?.get(RMNCH.ID_DAYS_SINCE_DELIVERY))
        // Load Referral Facility spinner options from JSON
        loadReferralFacilityOptions()
        // Calculate follow-up visit based on days since delivery
        val nextVisitDateDiff = when (daysSinceDelivery) {
            in 0..2 -> {
                3
            }

            in 3..6 -> {
                7
            }

            in 7..13 -> {
                14
            }

            else -> {
                42
            }
        }
        val nextVisitDate = Calendar.getInstance()
        nextVisitDate.add(Calendar.DAY_OF_MONTH, nextVisitDateDiff)
        maxDate = nextVisitDate
        val followUpDate = DateUtils.formatDateToDisplayFormat(nextVisitDate.timeInMillis)
        binding.etNextFollowUpDate.text = followUpDate
        updateFollowUpDate(followUpDate ?: "")
        val highRiskList = (pncMap?.get(RMNCH.ID_MOTHER_RISKS) as? Map<*, *>)
        var riskText = ""
        if (!highRiskList.isNullOrEmpty()) {
            val urgentReferralList = highRiskList[RMNCH.AncPncReferralType.URGENT.name] as? List<String>
            val nonUrgentReferralList = highRiskList[RMNCH.AncPncReferralType.NON_URGENT.name] as? List<String>
            if (!urgentReferralList.isNullOrEmpty()) {
                with(AssessmentCommonUtils.getTextSummaryLabelLayoutBinding(context)) {
                    root.setPadding(0)
                    with(tvTitle) {
                        setText(R.string.emergency_referral)
                        setTypeface(null, Typeface.BOLD)
                    }
                    binding.parentLayout.addView(root)
                }
                riskText = getString(R.string.rmnch_emergency_referral_message)
                urgentReferralList.forEach { condition ->
                    with(AssessmentCommonUtils.getTextSummaryLabelLayoutBinding(context)) {
                        root.setPadding(0)
                        with(tvTitle) {
                            setPadding(8.px)
                            text = "  • ${RMNCH.getDisplayCondition(condition, isTranslationEnabled)}" // Use bigger bullet (•)
                            setTextColor(ContextCompat.getColor(requireContext(), R.color.red_risk))
                            setBackgroundResource(R.drawable.bg_high_risk)
                        }
                        binding.parentLayout.addView(root)
                    }
                }
            }
            if (!nonUrgentReferralList.isNullOrEmpty()) {
                with(AssessmentCommonUtils.getTextSummaryLabelLayoutBinding(context)) {
                    root.setPadding(0)
                    with(tvTitle) {
                        setText(R.string.non_emergency_referral)
                        setTypeface(null, Typeface.BOLD)
                    }
                    binding.parentLayout.addView(root)
                }
                if (riskText.isBlank()) {
                    riskText = getString(R.string.rmnch_non_emergency_referral_message)
                }
                nonUrgentReferralList.forEach { condition ->
                    with(AssessmentCommonUtils.getTextSummaryLabelLayoutBinding(context)) {
                        root.setPadding(0)
                        with(tvTitle) {
                            setPadding(8.px)
                            text = "  • ${RMNCH.getDisplayCondition(condition, isTranslationEnabled)}" // Use bigger bullet (•)
                            setTextColor(ContextCompat.getColor(requireContext(), R.color.low_risk_color))
                            setBackgroundResource(R.drawable.bg_low_risk)
                        }
                        binding.parentLayout.addView(root)
                    }
                }
            }
        } else {
            binding.resultCardView.gone()
        }
        val gapsList = (pncMap?.get(RMNCH.ID_PNC_GAPS) as? List<String>)
        if (!gapsList.isNullOrEmpty()) {
            val gapsCardBinding = getCounsellingCardBinding()
            gapsCardBinding.cardTitle.setText(R.string.gaps_in_pnc)
            gapsList.forEach { condition ->
                with(AssessmentCommonUtils.getTextSummaryLabelLayoutBinding(context)) {
                    root.setPadding(0)
                    with(tvTitle) {
                        setPadding(8.px)
                        text = "  • ${RMNCH.getDisplayCondition(condition, isTranslationEnabled)}" // Use bigger bullet (•)
                        setBackgroundResource(R.drawable.bg_gaps)
                    }
                    gapsCardBinding.llFamilyRoot.addView(root)
                }
            }
            val layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            layoutParams.updateMarginsRelative(start = 6.px, end = 6.px)
            // Insert gaps card
            if (insertIndex >= 0) {
                binding.scrollViewLL.addView(gapsCardBinding.root, insertIndex, layoutParams)
            } else {
                // Fallback: add to end
                binding.scrollViewLL.addView(gapsCardBinding.root, layoutParams)
            }
        }
        if (riskText.isNotBlank()) {
            binding.riskResultLayout.text = riskText
        }
        bindPNCInstructions(pncMap)
    }

    /**
     * Draws the counselling form into [R.id.llForm].
     */
    private fun bindPNCInstructions(pncMap: Map<String, Any>?) {
        val summaryLayouts = viewModel.summaryFormLayoutsLiveData.value
            ?.data
            ?.formLayout
            .orEmpty()
        val answerLayouts = viewModel.formLayoutsLiveData.value
            ?.data
            ?.formLayout
            .orEmpty()
        formGenerator.populateViews(resolveSummaryLayouts(summaryLayouts, pncMap, answerLayouts))
    }

    /**
     * Gets referral facilities from form layout response
     */
    private fun loadReferralFacilityOptions() {
        val referralFacilityField = viewModel.formLayoutsLiveData.value
            ?.data
            ?.formLayout
            ?.find { it.id == AssessmentDefinedParams.REFERRAL_FACILITY }

        val optionsList = referralFacilityField?.optionsList ?: return

        // Convert optionsList to the format expected by the spinner
        val siteList = ArrayList<Map<String, Any>>()
        optionsList.forEach { option ->
            val optionMap = HashMap<String, Any>()
            optionMap[DefinedParams.ID] = option[DefinedParams.ID]?.toString() ?: ""
            optionMap[DefinedParams.NAME] = option[DefinedParams.NAME]?.toString() ?: ""
            optionMap[DefinedParams.CULTURE_VALUE] = option[DefinedParams.CULTURE_VALUE]?.toString() ?: ""
            siteList.add(optionMap)
        }

        binding.etPhuChange.background = ContextCompat.getDrawable(requireContext(), R.drawable.edittext_background)
        val background = binding.etPhuChange.background as? GradientDrawable
        background?.setStroke(resources.getDimensionPixelSize(R.dimen._1sdp), ContextCompat.getColor(requireContext(), R.color.edittext_stroke))
        val adapter = CustomSpinnerAdapterCustomLayout(requireContext(), isTranslationEnabled)
        adapter.setData(siteList)
        binding.etPhuChange.adapter = adapter
        binding.etPhuChange.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    adapterView: AdapterView<*>?,
                    view: View?,
                    pos: Int,
                    itemId: Long,
                ) {
                    val selectedItem = adapter.getData(position = pos)
                    selectedItem?.let {
                        val selectedId = it[DefinedParams.ID] as String?
                        // Store the selected referral facility ID
                        viewModel.otherAssessmentDetails[AssessmentDefinedParams.ReferredPHUSiteID] =
                            selectedId ?: ""
                    }
                }

                override fun onNothingSelected(p0: AdapterView<*>?) {
                }
            }
    }

    /**
     * @return Returns counselling card layout binding
     */
    fun getCounsellingCardBinding(): CardLayoutBinding {
        val counsellingCardBinding = CardLayoutBinding.inflate(LayoutInflater.from(requireContext()))
        counsellingCardBinding.llFamilyRoot.showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
        counsellingCardBinding.llFamilyRoot.setPadding(12.px)
        counsellingCardBinding.llFamilyRoot.dividerDrawable = ContextCompat.getDrawable(requireContext(), R.drawable.divider_transparent_12)
        return counsellingCardBinding
    }

    /**
     * Binds summary for child-hood visit
     */
    private fun bindChildHoodSummary(map: HashMap<String, Any>) {
        val pncChildMap = map[ChildHoodVisit] as Map<*, *>
        updateStatusBar()
        // Hide referral
        binding.etPhuChange.gone()
        binding.labelPhuReferred.gone()
        // Hide next follow-up date
        binding.tvNextFollowupDateTitle.gone()
        binding.etNextFollowUpDate.gone()

        bindRmnchSummaryView(
            getString(R.string.child_hood_visit),
            getValueFromMap(
                map,
                RMNCH.visitNo,
                ViewType.VIEW_TYPE_FORM_EDITTEXT,
                viewModel.workflowName,
                false,
                Triple(
                    getString(R.string.yes),
                    getString(R.string.no),
                    getString(R.string.hyphen_symbol),
                ),
                requireContext(),
                isTranslationEnabled,
            ),
        )
        if (pncChildMap.containsKey(AssessmentDefinedParams.ID_CHILD_ILLNESS_TYPE)) {
            bindRmnchSummaryView(
                getString(R.string.referral_reason),
                getValueFromMap(
                    map,
                    AssessmentDefinedParams.ID_CHILD_ILLNESS_TYPE,
                    ViewType.VIEW_TYPE_DIALOG_CHECKBOX,
                    viewModel.workflowName,
                    false,
                    Triple(
                        getString(R.string.yes),
                        getString(R.string.no),
                        getString(R.string.hyphen_symbol),
                    ),
                    requireContext(),
                    isTranslationEnabled,
                ),
            )
        }
        if (pncChildMap.containsKey(AssessmentDefinedParams.ID_CHILD_REFERRAL_FACILITY_TYPE)) {
            val referralFacilityId = pncChildMap[AssessmentDefinedParams.ID_CHILD_REFERRAL_FACILITY_TYPE]
            // Place of referral
            val referralFacilityForm =
                viewModel.formLayoutsLiveData.value
                    ?.data
                    ?.formLayout
                    ?.firstOrNull { it.id.equals(AssessmentDefinedParams.ID_CHILD_REFERRAL_FACILITY_TYPE, true) }
            referralFacilityForm?.let {
                val option = referralFacilityForm.optionsList?.firstOrNull { it[DefinedParams.ID] == referralFacilityId }
                bindRmnchSummaryView(
                    getString(R.string.place_of_referral),
                    (if (isTranslationEnabled) option?.get(DefinedParams.CULTURE_VALUE) else option?.get(DefinedParams.NAME)) as? String,
                )
            }
        }
        if (DefinedParams.YES_SMALL.equals(pncChildMap[AssessmentDefinedParams.ID_CONGENITAL_DEFECT] as String?, true)) {
            val congenitalChoiceId = pncChildMap[AssessmentDefinedParams.ID_CONGENITAL_DEFECT]?.toString()
            val congenitalDefectForm =
                viewModel.formLayoutsLiveData.value
                    ?.data
                    ?.formLayout
                    ?.firstOrNull { it.id.equals(AssessmentDefinedParams.ID_CONGENITAL_DEFECT, true) }
            congenitalDefectForm?.let { form ->
                val option =
                    form.optionsList?.firstOrNull {
                        it[DefinedParams.ID]?.toString().equals(congenitalChoiceId, ignoreCase = true)
                    }
                val displayValue =
                    (
                        (
                            if (isTranslationEnabled) {
                                option?.get(DefinedParams.CULTURE_VALUE)
                            } else {
                                option?.get(DefinedParams.NAME)
                            }
                        ) as? String
                    )?.takeIf { it.isNotBlank() }
                        ?: option?.get(DefinedParams.NAME)?.toString()
                        ?: congenitalChoiceId
                bindRmnchSummaryView(
                    form.getSummaryTitle(isTranslationEnabled),
                    displayValue,
                )
            }
        }
        if (pncChildMap.containsKey(AssessmentDefinedParams.ID_RECEIVED_VACCINE)) {
            val vaccinationStatus = pncChildMap[AssessmentDefinedParams.ID_RECEIVED_VACCINE]
            val vaccinationStatusDisplay = if (DefinedParams.YES_SMALL.equals(vaccinationStatus as String?, true)) {
                getString(R.string.taken)
            } else {
                getString(R.string.not_taken)
            }
            bindRmnchSummaryView(
                getString(R.string.vaccination),
                vaccinationStatusDisplay,
            )
        }
        binding.btnDone.isEnabled = true
    }

    companion object {
        const val TAG: String = "AssessmentRMNCHSummaryFragment"

        private const val GESTATIONAL_AGE_WEEKS = "gestationalAgeWeeks"
    }

    private fun handleDoneButtonClick() {
        viewModel.fetchCurrentLocation(requireContext())
        if (binding.etNextFollowUpDate.isVisible && binding.etNextFollowUpDate.text.isNotEmpty()) {
            updateFollowUpDate(
                binding.etNextFollowUpDate.text
                    .trim()
                    .toString(),
            )
        }
        if (viewModel.otherAssessmentDetails.isEmpty()) {
            viewModel.updateSummaryNoOtherDetails()
        } else {
            viewModel.updateOtherAssessmentDetails()
        }
        viewModel.setAnalyticsData(
            eventName = "${viewModel.eventName} ${AnalyticsDefinedParams.SUMMARY} ${AnalyticsDefinedParams.SUBMIT_BUTTON_TRIGGERED}",
            isCompleted = true,
        )
    }

    override fun onClick(v: View) {
        when (v.id) {
            R.id.btnDone -> {
                withLocationCheck(::handleDoneButtonClick)
            }

            binding.etNextFollowUpDate.id -> {
                showDatePickerDialog()
            }
        }
    }

    private fun showDatePickerDialog() {
        var yearMonthDate: Triple<Int?, Int?, Int?>? = null
        if (!binding.etNextFollowUpDate.text.isNullOrBlank()) {
            yearMonthDate =
                DateUtils.convertedMMMToddMM(binding.etNextFollowUpDate.text.toString())
        }
        if (datePickerDialog == null) {
            datePickerDialog = ViewUtils.showDatePicker(
                context = requireContext(),
                minDate = DateUtils.getTomorrowDate(),
                maxDate = maxDate?.timeInMillis,
                date = yearMonthDate,
                cancelCallBack = { datePickerDialog = null },
            ) { _, year, month, dayOfMonth ->
                val stringDate = "$dayOfMonth-$month-$year"
                binding.etNextFollowUpDate.text =
                    DateUtils.convertDateTimeToDate(
                        stringDate,
                        DateUtils.DATE_FORMAT_ddMMyyyy,
                        DateUtils.DATE_ddMMyyyy,
                    )
                updateFollowUpDate(binding.etNextFollowUpDate.text.toString())
                datePickerDialog = null
            }
        }
    }

    private fun updateFollowUpDate(date: String) {
        if (date.isNotEmpty()) {
            viewModel.otherAssessmentDetails[AssessmentDefinedParams.NextFollowupDate] =
                DateUtils.convertDateTimeToDate(
                    date,
                    DateUtils.DATE_ddMMyyyy,
                    DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                    inUTC = true,
                )
        }
    }

    fun getCurrentAnsweredStatus(): Boolean = viewModel.otherAssessmentDetails.isNotEmpty()

    private fun bindRmnchSummaryView(
        title: String?,
        value: String?,
        valueTextColor: Int? = null,
    ) {
        value?.let { result ->
            binding.parentLayout.addView(
                addViewSummaryLayout(
                    title,
                    result,
                    valueTextColor,
                    requireContext(),
                ),
            )
        }
    }

    fun getStatus(referralStatus: String?): String? =
        when (referralStatus) {
            ReferralStatus.Referred.name -> {
                getString(R.string.referred)
            }

            ReferralStatus.OnTreatment.name -> {
                getString(R.string.on_treatment)
            }

            ReferralStatus.Recovered.name -> {
                getString(R.string.recovered)
            }

            else -> {
                null
            }
        }
}
