package com.mdtlabs.ncd.ui.medicalreview.dialog

import android.content.Intent
import android.os.Bundle
import android.view.*
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.IntentConstants
import com.mdtlabs.ncd.databinding.DialogReviewStatusBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.landing.LandingActivity
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.PatientDetailViewModel
import com.mdtlabs.ncd.ui.screening.TermsAndConditionActivity

class ReviewStatusDialog : DialogFragment(), View.OnClickListener {

    companion object {
        const val TAG = "ReviewStatusDialog"
        fun newInstance(): ReviewStatusDialog {
            return ReviewStatusDialog()
        }
    }

    private val viewModel: PatientDetailViewModel by activityViewModels()

    private lateinit var binding: DialogReviewStatusBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DialogReviewStatusBinding.inflate(inflater, container, false)
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeView()
        attachListeners()
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun initializeView() {
        isCancelable = false
        binding.btnEnroll.visibility = View.VISIBLE
        binding.ivClose.setOnClickListener(this)
        binding.btnDone.setOnClickListener(this)
        binding.btnEnroll.setOnClickListener(this)
    }

    private fun attachListeners() {
        viewModel.patientDetailsResponse.observe(viewLifecycleOwner) { resourceState ->
            if (resourceState.state == ResourceState.SUCCESS) {
                resourceState.data?.let { patientDetails ->
                    patientDetails.enrollment_at?.let {
                        binding.btnEnroll.visibility = View.GONE
                    }
                }
            }
        }
    }

    override fun onClick(view: View) {
        when (view.id) {
            R.id.ivClose,
            R.id.btnDone -> {
                dismiss()
                if (requireActivity() is BaseActivity) {
                    (requireActivity() as BaseActivity).startAsNewActivity(
                        Intent(
                            requireContext(),
                            LandingActivity::class.java
                        )
                    )
                }
            }
            R.id.btnEnroll -> {
                dismiss()
                val intent = Intent(requireContext(), TermsAndConditionActivity::class.java)
                intent.putExtra(IntentConstants.IntentEnrollment, true)
                intent.putExtra(DefinedParams.Patient_Id, viewModel.patientId)
                intent.putExtra(IntentConstants.isFromSummaryPage, true)
                if (requireActivity() is BaseActivity) {
                    (requireActivity() as BaseActivity).startAsNewActivity(intent)
                }
            }
        }
    }
}