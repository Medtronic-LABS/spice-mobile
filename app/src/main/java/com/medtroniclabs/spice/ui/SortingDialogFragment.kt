package com.medtroniclabs.spice.ui

import android.os.Bundle
import android.view.*
import android.widget.RadioButton
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.FilterEnum
import com.medtroniclabs.spice.common.Filters
import com.medtroniclabs.spice.databinding.FragmentSortingDialogBinding
import com.medtroniclabs.spice.network.utils.ConnectivityManager
import com.medtroniclabs.spice.ui.enrollment.viewmodel.PatientListViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class SortingDialogFragment : DialogFragment(), View.OnClickListener {

    private lateinit var binding: FragmentSortingDialogBinding
    private val patientListViewModel: PatientListViewModel by activityViewModels()
    private var isPrefilled: Boolean = false
    private var isReset: Boolean = false
    @Inject
    lateinit var connectivityManager: ConnectivityManager

    companion object {
        const val TAG = "SortingDialog"
        fun newInstance(): SortingDialogFragment {
            return SortingDialogFragment()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentSortingDialogBinding.inflate(inflater, container, false)
        isCancelable = false
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setListeners()
        prefillValues()
    }

    private fun prefillValues() {
        Filters.sort?.forEach {
            isPrefilled = true
            when (it.key) {
                FilterEnum.IS_RED_RISK_PATIENT.title -> binding.rbRedRisk.isChecked = true
                FilterEnum.LAST_ASSESSMENT_DATE.title -> binding.rbLatestAssesment.isChecked = true
                FilterEnum.NEXT_MEDICAL_REVIEW_DATE.title -> binding.rbMedReview.isChecked = true
                FilterEnum.AVG_SYSTOLIC.title -> binding.rbBP.isChecked = true
                FilterEnum.GLUCOSE_VALUE.title -> binding.rbBG.isChecked = true
                FilterEnum.NEXT_BP_ASSESSMENT_DATE.title -> binding.rbAssessmentDueDate.isChecked =
                    true
            }
            return@forEach
        }
    }

    private fun setListeners() {
        binding.rgSortCondition.setOnCheckedChangeListener { _, checkedId ->
            if (connectivityManager.isNetworkAvailable()) {
                binding.btnReset.isEnabled = true
                val radioButton =
                    if (checkedId > 0) binding.rgSortCondition.findViewById<RadioButton>(checkedId) else null
                if (radioButton != null && radioButton.isChecked) {
                    isReset = false
                    val map = Filters.sort ?: HashMap()
                    map.clear()
                    when (checkedId) {
                        binding.rbRedRisk.id -> map[FilterEnum.IS_RED_RISK_PATIENT.title] = -1
                        binding.rbLatestAssesment.id -> map[FilterEnum.LAST_ASSESSMENT_DATE.title] =
                            -1
                        binding.rbMedReview.id -> map[FilterEnum.NEXT_MEDICAL_REVIEW_DATE.title] = 1
                        binding.rbBP.id -> map[FilterEnum.AVG_SYSTOLIC.title] = -1
                        binding.rbBG.id -> map[FilterEnum.GLUCOSE_VALUE.title] = -1
                        binding.rbAssessmentDueDate.id -> map[FilterEnum.NEXT_BP_ASSESSMENT_DATE.title] =
                            1
                    }
                    prefillOrNot(map)
                }
            } else {
                dismiss()
                (activity as BaseActivity).showErrorDialogue(
                    getString(R.string.error),
                    UIConstants.noInternetMessage, false
                ) {}
            }
        }
        binding.btnReset.safeClickListener(this)
        binding.btnDone.safeClickListener(this)
        binding.labelHeader.ivClose.safeClickListener(this)
    }

    private fun prefillOrNot(map: HashMap<String, Any>) {
        if (!isPrefilled) {
            Filters.sort = map
            patientListViewModel.filterData.value = true
            dismiss()
        } else
            isPrefilled = false
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    override fun onClick(view: View) {
        when (view.id) {
            binding.labelHeader.ivClose.id, binding.btnDone.id -> {
                if (isReset)
                        patientListViewModel.filterData.value = true
                dismiss()
            }

            binding.btnReset.id -> {
                Filters.sort = null
                binding.rgSortCondition.clearCheck()
                binding.btnReset.isEnabled = false
                binding.btnDone.isEnabled = true
                isReset = true
            }
        }
    }
}