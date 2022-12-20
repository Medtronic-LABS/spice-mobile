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
            binding.apply {
                rbRedRisk.isChecked = sort.isRedRiskPatientAsc == true
                rbLatestAssesment.isChecked = sort.isLatestAssessment == true
                rbMedReview.isChecked = sort.isMedicalReviewDueDate == true
                rbBP.isChecked = sort.isHighLowBP == true
                rbBG.isChecked = sort.isHighLowBG == true
                rbAssessmentDueDate.isChecked = sort.isAssessmentDueDate == true
            }
            binding.let {
                enableResetBtn(
                    it.rbRedRisk.isChecked || it.rbLatestAssesment.isChecked || it.rbMedReview.isChecked || it.rbBP.isChecked || it.rbBG.isChecked || it.rbAssessmentDueDate
                        .isChecked
                )
            }
        }
    }

    private fun setListeners() {
        binding.rgSortCondition.setOnCheckedChangeListener { _, checkedId ->
            if (connectivityManager.isNetworkAvailable()) {
                enableResetBtn(true)
                val radioButton =
                    if (checkedId > 0) binding.rgSortCondition.findViewById<RadioButton>(
                        checkedId
                    ) else null
                if (radioButton != null && radioButton.isChecked) {
                    applySort(
                        SortModel(
                            isRedRiskPatientAsc = value(checkedId, binding.rbRedRisk.id),
                            isLatestAssessment = value(checkedId, binding.rbLatestAssesment.id),
                            isMedicalReviewDueDate = value(checkedId, binding.rbMedReview.id),
                            isHighLowBP = value(checkedId, binding.rbBP.id),
                            isHighLowBG = value(checkedId, binding.rbBG.id),
                            isAssessmentDueDate = value(
                                checkedId,
                                binding.rbAssessmentDueDate.id
                            )
                        )
                    )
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

    private fun value(checkedId: Int, id: Int): Boolean? {
        return if (checkedId == id) true else null
    }

    override fun onClick(view: View) {
        when (view.id) {
            binding.labelHeader.ivClose.id, binding.btnDone.id -> applySort(null)
            binding.btnReset.id -> doReset()
        }
    }

    private fun applySort(sortModel: SortModel?) {
        patientListViewModel.sort = sortModel
        patientListViewModel.applySortFilter.postValue(true)
        dismiss()
    }

    private fun doReset() {
        binding.rgSortCondition.clearCheck()
        binding.btnDone.isEnabled = true
        enableResetBtn(false)
    }

    private fun enableResetBtn(isReset: Boolean) {
        binding.btnReset.isEnabled = isReset
    }
}