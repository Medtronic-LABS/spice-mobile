package com.medtroniclabs.spice.ui.medicalreview.dialog

import android.content.Context
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.*
import android.widget.CompoundButton
import androidx.core.content.res.ResourcesCompat
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.google.android.material.chip.Chip
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.FilterEnum
import com.medtroniclabs.spice.common.Filters
import com.medtroniclabs.spice.databinding.FilterDialogBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.ui.enrollment.viewmodel.PatientListViewModel

class FilterDialog : DialogFragment(), View.OnClickListener,
    CompoundButton.OnCheckedChangeListener {

    val patientListViewModel: PatientListViewModel by activityViewModels()
    private lateinit var binding: FilterDialogBinding
    var filters = Filters.getFilters()

    companion object {
        const val TAG = "FilterDialog"

        fun newInstance(): FilterDialog {
            val fragment = FilterDialog()
            fragment.arguments = Bundle().apply {}
            return fragment
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FilterDialogBinding.inflate(inflater, container, false)
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        return binding.root
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeViews()
        setListeners()
        prefillFilters()
    }

    private fun prefillFilters() {
        filters?.let { filter ->
            if (filter.is_red_risk_patient == true)
                binding.redRiskChip.isChecked = true

            filter.medical_review_date?.lowercase()?.let { medical_review_date ->
                when (medical_review_date) {
                    FilterEnum.TODAY.title.lowercase() -> binding.todayChip.isChecked = true
                    FilterEnum.TOMORROW.title.lowercase() -> binding.tomorrowChip.isChecked = true
                }
            }

            filter.patient_status?.lowercase()?.let { patient_status ->
                when (patient_status) {
                    FilterEnum.ENROLLED.toString().lowercase() -> binding.enrolledChip.isChecked = true
                    FilterEnum.NOT_ENROLLED.toString().lowercase() -> binding.notEnrolledChip.isChecked =
                        true
                }
            }

            when (filter.risk_level?.lowercase()) {
                DefinedParams.Red_Risk_High.lowercase() -> binding.highCVDChip.isChecked = true
                DefinedParams.Moderate.lowercase() -> binding.mediumCVDChip.isChecked = true
                DefinedParams.Red_Risk_Low.lowercase() -> binding.lowCVDChip.isChecked = true
            }

            filter.assessment_date?.lowercase().let { assessment_date ->
                when (assessment_date) {
                    FilterEnum.TODAY.title.lowercase() -> binding.assessmentTodayChip.isChecked = true
                    FilterEnum.TOMORROW.title.lowercase() -> binding.assessmentTomorrowChip.isChecked =
                        true
                }
            }
        }
    }

    private fun setListeners() {
        binding.todayChip.setOnCheckedChangeListener(this)
        binding.tomorrowChip.setOnCheckedChangeListener(this)
        binding.assessmentTodayChip.setOnCheckedChangeListener(this)
        binding.assessmentTomorrowChip.setOnCheckedChangeListener(this)
        binding.redRiskChip.setOnCheckedChangeListener(this)
        binding.highCVDChip.setOnCheckedChangeListener(this)
        binding.mediumCVDChip.setOnCheckedChangeListener(this)
        binding.lowCVDChip.setOnCheckedChangeListener(this)
        binding.enrolledChip.setOnCheckedChangeListener(this)
        binding.notEnrolledChip.setOnCheckedChangeListener(this)
        binding.btnApply.safeClickListener(this)
        binding.btnReset.safeClickListener(this)
        binding.titleCard.ivClose.safeClickListener(this)
    }

    private fun initializeViews() {
        binding.titleCard.titleView.text = getString(R.string.filter_by_colon)
        val mContext = requireContext()
        initializeChipView(binding.enrolledChip, mContext)
        initializeChipView(binding.notEnrolledChip, mContext)
        initializeChipView(binding.todayChip, mContext)
        initializeChipView(binding.tomorrowChip, mContext)
        initializeChipView(binding.redRiskChip, mContext)
        initializeChipView(binding.highCVDChip, mContext)
        initializeChipView(binding.mediumCVDChip, mContext)
        initializeChipView(binding.lowCVDChip, mContext)
        initializeChipView(binding.assessmentTodayChip, mContext)
        initializeChipView(binding.assessmentTomorrowChip, mContext)
    }

    private fun initializeChipView(chip: Chip, context: Context) {

        chip.chipBackgroundColor =
            getColorStateList(
                context.getColor(R.color.medium_blue),
                context.getColor(R.color.white)
            )
        chip.setChipBackgroundColorResource(R.color.diagnosis_confirmation_selector)
        chip.chipStrokeWidth = 3f
        chip.setTextColor(
            getColorStateList(
                context.getColor(R.color.white),
                context.getColor(R.color.navy_blue)
            )
        )
        chip.chipStrokeColor = getColorStateList(
            context.getColor(R.color.medium_blue),
            context.getColor(R.color.mild_gray)
        )
    }

    private fun getColorStateList(
        selectedColor: Int,
        unSelectedColor: Int
    ): ColorStateList {
        val states = arrayOf(
            intArrayOf(android.R.attr.state_checked),
            intArrayOf(-android.R.attr.state_checked),
            intArrayOf(android.R.attr.state_selected),
            intArrayOf(-android.R.attr.state_selected),
        )

        val colors = intArrayOf(
            selectedColor,
            unSelectedColor,
            selectedColor,
            unSelectedColor
        )
        return ColorStateList(states, colors)
    }

    override fun onClick(mView: View?) {
        when (mView?.id) {
            binding.btnApply.id -> {
                patientListViewModel.filterData.value = true
                dismiss()
            }
            binding.btnReset.id -> {
                resetAllViews()
            }
            binding.titleCard.ivClose.id -> {
                dismiss()
            }
        }
    }

    private fun resetAllViews() {
        Filters.resetFilter()
        binding.todayChip.isChecked = false
        binding.tomorrowChip.isChecked = false
        binding.redRiskChip.isChecked = false
        binding.highCVDChip.isChecked = false
        binding.lowCVDChip.isChecked = false
        binding.mediumCVDChip.isChecked = false
        binding.enrolledChip.isChecked = false
        binding.notEnrolledChip.isChecked = false
        binding.assessmentTomorrowChip.isChecked = false
        binding.assessmentTodayChip.isChecked = false
    }

    override fun onCheckedChanged(button: CompoundButton?, isChecked: Boolean) {
        when (button?.id) {
            binding.todayChip.id -> {
                changeCheckedStatus(binding.todayChip, binding.tomorrowChip, isChecked)

                filters?.apply {
                    if (isChecked)
                        medical_review_date = FilterEnum.TODAY.title
                    else if (!binding.tomorrowChip.isChecked)
                        medical_review_date = null
                }
            }
            binding.redRiskChip.id -> {
                changeView(binding.redRiskChip, isChecked)
                filters?.apply {
                    is_red_risk_patient = isChecked
                }
            }
            binding.tomorrowChip.id -> {
                changeCheckedStatus(binding.tomorrowChip, binding.todayChip, isChecked)
                filters?.apply {
                    if (isChecked)
                        medical_review_date = FilterEnum.TOMORROW.title
                    else if (!binding.todayChip.isChecked)
                        medical_review_date = null
                }
            }
            binding.enrolledChip.id -> {
                changeCheckedStatus(binding.enrolledChip, binding.notEnrolledChip, isChecked)
                filters?.apply {
                    if (isChecked)
                        patient_status = FilterEnum.ENROLLED.toString()
                    else if (!binding.notEnrolledChip.isChecked)
                        patient_status = null
                }
            }
            binding.notEnrolledChip.id -> {
                changeCheckedStatus(binding.notEnrolledChip, binding.enrolledChip, isChecked)
                filters?.apply {
                    if (isChecked)
                        patient_status = FilterEnum.NOT_ENROLLED.toString()
                    else if (!binding.notEnrolledChip.isChecked)
                        patient_status = null
                }
            }
            binding.highCVDChip.id -> {
                changeCheckedStatus(binding.highCVDChip, binding.lowCVDChip, isChecked)
                changeCheckedStatus(binding.highCVDChip, binding.mediumCVDChip, isChecked)
                filters?.apply {
                    if (isChecked)
                        risk_level = FilterEnum.HIGH.title
                    else if (!binding.lowCVDChip.isChecked && !binding.mediumCVDChip.isChecked)
                        risk_level = null
                }
            }
            binding.mediumCVDChip.id -> {
                changeCheckedStatus(binding.mediumCVDChip, binding.lowCVDChip, isChecked)
                changeCheckedStatus(binding.mediumCVDChip, binding.highCVDChip, isChecked)
                filters?.apply {
                    if (isChecked)
                        risk_level = FilterEnum.MODERATE.title
                    else if (!binding.lowCVDChip.isChecked && !binding.highCVDChip.isChecked)
                        risk_level = null
                }
            }
            binding.lowCVDChip.id -> {
                changeCheckedStatus(binding.lowCVDChip, binding.mediumCVDChip, isChecked)
                changeCheckedStatus(binding.lowCVDChip, binding.highCVDChip, isChecked)
                filters?.apply {
                    if (isChecked)
                        risk_level = FilterEnum.LOW.title
                    else if (!binding.highCVDChip.isChecked && !binding.mediumCVDChip.isChecked)
                        risk_level = null
                }
            }
            binding.assessmentTodayChip.id -> {
                changeCheckedStatus(
                    binding.assessmentTodayChip,
                    binding.assessmentTomorrowChip,
                    isChecked
                )
                filters?.apply {
                    if (isChecked)
                        assessment_date = FilterEnum.TODAY.title
                    else if (!binding.assessmentTomorrowChip.isChecked)
                        assessment_date = null
                }
            }
            binding.assessmentTomorrowChip.id -> {
                changeCheckedStatus(
                    binding.assessmentTomorrowChip,
                    binding.assessmentTodayChip,
                    isChecked
                )

                filters?.apply {
                    if (isChecked)
                        assessment_date = FilterEnum.TOMORROW.title
                    else if (!binding.assessmentTodayChip.isChecked)
                        assessment_date = null
                }
            }

            binding.btnReset.id -> resetAllViews()
        }
    }

    private fun changeCheckedStatus(selectedChip: Chip, toModifyChip: Chip, isChecked: Boolean) {
        if (isChecked && toModifyChip.isChecked)
            toModifyChip.isChecked = false
        changeView(selectedChip, isChecked)
    }

    private fun changeView(chipView: Chip, isChecked: Boolean) {
        if (isChecked) {
            chipView.typeface = ResourcesCompat.getFont(requireContext(), R.font.inter_bold)
            chipView.chipStrokeWidth = 0f
        } else {
            chipView.typeface = ResourcesCompat.getFont(requireContext(), R.font.inter_regular)
            chipView.chipStrokeWidth = 3f
        }
    }
}