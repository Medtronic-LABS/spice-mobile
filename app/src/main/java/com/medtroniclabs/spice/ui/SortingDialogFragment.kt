package com.medtroniclabs.spice.ui

import android.os.Bundle
import android.view.*
import android.widget.RadioButton
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.data.model.SortModel
import com.medtroniclabs.spice.databinding.FragmentSortingDialogBinding
import com.medtroniclabs.spice.network.utils.ConnectivityManager
import com.medtroniclabs.spice.ui.enrollment.viewmodel.PatientListViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class SortingDialogFragment : DialogFragment(), View.OnClickListener {

    private lateinit var binding: FragmentSortingDialogBinding
    private val patientListViewModel: PatientListViewModel by activityViewModels()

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

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefillValues()
        setListeners()
    }

    private fun prefillValues() {
        patientListViewModel.sort?.let { sort ->
            binding.rbRedRisk.isChecked = setValue(sort.isRedRisk)
            binding.rbLatestAssesment.isChecked = setValue(sort.isLatestAssessment)
            binding.rbMedReview.isChecked = setValue(sort.isMedicalReviewDueDate)
            binding.rbBP.isChecked = setValue(sort.isHighLowBP)
            binding.rbBG.isChecked = setValue(sort.isHighLowBG)
            binding.rbAssessmentDueDate.isChecked = setValue(sort.isAssessmentDueDate)
        }
    }

    private fun setValue(value: Boolean?): Boolean {
        return if (value == true) {
            patientListViewModel.isSortPrefill = true
            true
        } else false
    }

    private fun setListeners() {
        binding.rgSortCondition.setOnCheckedChangeListener { _, checkedId ->
            if (patientListViewModel.isSortPrefill) {
                patientListViewModel.isSortPrefill = false
            } else {
                if (connectivityManager.isNetworkAvailable()) {
                    binding.btnReset.isEnabled = true
                    val radioButton =
                        if (checkedId > 0) binding.rgSortCondition.findViewById<RadioButton>(
                            checkedId
                        ) else null
                    if (radioButton != null && radioButton.isChecked) {
                        patientListViewModel.sort = SortModel(
                            isRedRisk = value(checkedId, binding.rbRedRisk.id),
                            isLatestAssessment = value(checkedId, binding.rbLatestAssesment.id),
                            isMedicalReviewDueDate = value(checkedId, binding.rbMedReview.id),
                            isHighLowBP = value(checkedId, binding.rbBP.id),
                            isHighLowBG = value(checkedId, binding.rbBG.id),
                            isAssessmentDueDate = value(checkedId, binding.rbAssessmentDueDate.id)
                        )
                        patientListViewModel.applySortFilter.postValue(true)
                        dismiss()
                    }
                } else {
                    dismiss()
                    (activity as BaseActivity).showErrorDialogue(
                        getString(R.string.error),
                        UIConstants.noInternetMessage, false
                    ) {}
                }
            }
        }
        binding.btnReset.safeClickListener(this)
        binding.btnDone.safeClickListener(this)
        binding.labelHeader.ivClose.safeClickListener(this)
    }

    private fun value(checkedId: Int, id: Int): Boolean? {
        return if (checkedId == id) true else null
    }


    override fun onClick(view: View) {
        when (view.id) {
            binding.labelHeader.ivClose.id, binding.btnDone.id -> dismiss()
            binding.btnReset.id -> binding.rgSortCondition.clearCheck()
        }
    }
}