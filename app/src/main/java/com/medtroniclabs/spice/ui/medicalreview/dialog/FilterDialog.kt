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
import com.medtroniclabs.spice.network.utils.ConnectivityManager
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.UIConstants
import com.medtroniclabs.spice.ui.enrollment.viewmodel.PatientListViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class FilterDialog : DialogFragment(), View.OnClickListener,
    CompoundButton.OnCheckedChangeListener {

    private val patientListViewModel: PatientListViewModel by activityViewModels()
    private lateinit var binding: FilterDialogBinding
    var filters = Filters.getFilters()
    private var isReset: Boolean = false

    @Inject
    lateinit var connectivityManager: ConnectivityManager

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
        isCancelable = false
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
            if (filter.isRedRiskPatient == true)
                binding.redRiskChip.isChecked = true

            filter.medicalReviewDate?.lowercase()?.let { medicalReviewDate ->
                when (medicalReviewDate) {
                    FilterEnum.TODAY.title.lowercase() -> binding.todayChip.isChecked = true
                    FilterEnum.TOMORROW.title.lowercase() -> binding.tomorrowChip.isChecked = true
                }
            }

            filter.patientStatus?.lowercase()?.let { patientStatus ->
                when (patientStatus) {
                    FilterEnum.ENROLLED.toString().lowercase() -> binding.enrolledChip.isChecked =
                        true
                    FilterEnum.NOT_ENROLLED.toString()
                        .lowercase() -> binding.notEnrolledChip.isChecked =
                        true
                }
            }

            when (filter.cvdRiskLevel?.lowercase()) {
                FilterEnum.HIGH.title.lowercase() -> binding.highCVDChip.isChecked = true
                FilterEnum.MEDIUM.title.lowercase() -> binding.mediumCVDChip.isChecked = true
                FilterEnum.LOW.title.lowercase() -> binding.lowCVDChip.isChecked = true
            }

            filter.assessmentDate?.lowercase().let { assessmentDate ->
                when (assessmentDate) {
                    FilterEnum.TODAY.title.lowercase() -> binding.assessmentTodayChip.isChecked =
                        true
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
        patientListViewModel.filterReset.observe(viewLifecycleOwner) {
            binding.btnReset.isEnabled = it
        }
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
                if (connectivityManager.isNetworkAvailable()) {
                    applyChanges()
                    patientListViewModel.filterData.value = true
                    patientListViewModel.filterReset.value = false
                    dismiss()
                } else {
                    (activity as BaseActivity).showErrorDialogue(
                        getString(R.string.error),
                        UIConstants.noInternetMessage, false
                    ) {}
                }
            }
            binding.btnReset.id -> {
                isReset = true
                resetAllViews()
                patientListViewModel.filterReset.value = false
            }
            binding.titleCard.ivClose.id -> {
                if (isReset) {
                    if (connectivityManager.isNetworkAvailable()) {
                        patientListViewModel.filterData.value = true
                    } else {
                        patientListViewModel.filterReset.value = false
                    }
                    dismiss()
                } else {
                    patientListViewModel.filterReset.value = false
                    dismiss()
                }
            }
        }
    }

    private fun resetAllViews() {
        if (connectivityManager.isNetworkAvailable()) {
            Filters.resetFilter()
        } else {
            (activity as BaseActivity).showErrorDialogue(
                getString(R.string.error),
                UIConstants.noInternetMessage, false
            ) {}
        }
        binding.medicalReviewChipGroup.clearCheck()
        binding.riskChipGroup.clearCheck()
        binding.enrollChipGroup.clearCheck()
        binding.cvdChipGroup.clearCheck()
        binding.assessmentChipGroup.clearCheck()
    }

    private fun applyChanges() {

        Filters.getFilters()?.apply {
            if (binding.todayChip.isChecked)
                medicalReviewDate = FilterEnum.TODAY.title
            else if (binding.tomorrowChip.isChecked)
                medicalReviewDate = FilterEnum.TOMORROW.title
            else if (!binding.todayChip.isChecked)
                medicalReviewDate = null

            isRedRiskPatient = binding.redRiskChip.isChecked

            patientStatus = if (binding.enrolledChip.isChecked)
                FilterEnum.ENROLLED.toString()
            else if (binding.notEnrolledChip.isChecked)
                FilterEnum.NOT_ENROLLED.toString()
            else
                null

            cvdRiskLevel = if (binding.highCVDChip.isChecked)
                FilterEnum.HIGH.title
            else if (binding.mediumCVDChip.isChecked)
                FilterEnum.MEDIUM.title
            else if (binding.lowCVDChip.isChecked)
                FilterEnum.LOW.title
            else
                null

            assessmentDate = if (binding.assessmentTodayChip.isChecked)
                FilterEnum.TODAY.title
            else if (binding.assessmentTomorrowChip.isChecked)
                FilterEnum.TOMORROW.title
            else
                null

        }
    }

    override fun onCheckedChanged(button: CompoundButton?, isChecked: Boolean) {
        when (button?.id) {
            binding.todayChip.id -> changeView(binding.todayChip, isChecked)
            binding.redRiskChip.id -> changeView(binding.redRiskChip, isChecked)
            binding.tomorrowChip.id -> changeView(binding.tomorrowChip, isChecked)
            binding.enrolledChip.id -> changeView(binding.enrolledChip, isChecked)
            binding.notEnrolledChip.id -> changeView(binding.notEnrolledChip, isChecked)
            binding.highCVDChip.id -> changeView(binding.highCVDChip, isChecked)
            binding.mediumCVDChip.id -> changeView(binding.mediumCVDChip, isChecked)
            binding.lowCVDChip.id -> changeView(binding.lowCVDChip, isChecked)
            binding.assessmentTodayChip.id -> changeView(binding.assessmentTodayChip, isChecked)
            binding.assessmentTomorrowChip.id -> changeView(
                binding.assessmentTomorrowChip,
                isChecked
            )
            binding.btnReset.id -> resetAllViews()
        }
    }


    private fun enableResetOption() {
        patientListViewModel.filterReset.value = binding.medicalReviewChipGroup.checkedChipId > 0 ||
                binding.riskChipGroup.checkedChipId > 0 ||
                binding.enrollChipGroup.checkedChipId > 0 ||
                binding.cvdChipGroup.checkedChipId > 0 ||
                binding.assessmentChipGroup.checkedChipId > 0
    }

    private fun changeView(chipView: Chip, isChecked: Boolean) {
        if (isChecked) {
            chipView.typeface = ResourcesCompat.getFont(requireContext(), R.font.inter_bold)
            chipView.chipStrokeWidth = 0f
        } else {
            chipView.typeface = ResourcesCompat.getFont(requireContext(), R.font.inter_regular)
            chipView.chipStrokeWidth = 3f
        }

        enableResetOption()
    }
}