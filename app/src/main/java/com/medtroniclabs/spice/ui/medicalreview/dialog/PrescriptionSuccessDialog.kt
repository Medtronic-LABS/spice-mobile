package com.medtroniclabs.spice.ui.medicalreview.dialog

import android.content.Intent
import android.os.Bundle
import android.view.*
import androidx.fragment.app.DialogFragment
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.databinding.DialogueReviewMedicationSuccessBinding
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.landing.LandingActivity

class PrescriptionSuccessDialog : DialogFragment(), View.OnClickListener {

    companion object {
        const val TAG = "PrescriptionSuccessDialogue"
        fun newInstance(): PrescriptionSuccessDialog {
            return PrescriptionSuccessDialog()
        }
    }

    private lateinit var binding: DialogueReviewMedicationSuccessBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DialogueReviewMedicationSuccessBinding.inflate(inflater, container, false)
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        return binding.root
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeView()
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
        binding.ivClose.setOnClickListener(this)
        binding.btnDone.setOnClickListener(this)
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
        }
    }
}