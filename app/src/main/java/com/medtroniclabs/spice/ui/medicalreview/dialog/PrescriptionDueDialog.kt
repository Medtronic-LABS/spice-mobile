package com.medtroniclabs.spice.ui.medicalreview.dialog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.fragment.app.DialogFragment
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.databinding.DialogPrescriptionDueBinding

class PrescriptionDueDialog(val listener: PrescriptionDueListener): DialogFragment(), View.OnClickListener {

    companion object {
        const val TAG = "PrescriptionDueDialog"
        fun newInstance(listener: PrescriptionDueListener): PrescriptionDueDialog {
            return PrescriptionDueDialog(listener)
        }
    }

    private lateinit var binding: DialogPrescriptionDueBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DialogPrescriptionDueBinding.inflate(inflater, container, false)
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        isCancelable = false
        binding.btnYes.safeClickListener(this)
        binding.btnNo.safeClickListener(this)
    }

    /**
     * listener for view on click events
     * @param view respected view clicked
     */
    override fun onClick(view: View) {
        when (view.id) {
            R.id.btnNo -> {
                dismiss()
            }
            R.id.btnYes -> {
                dismiss()
                listener.submitMedicalReview()
            }
        }
    }
}

interface PrescriptionDueListener {
    fun submitMedicalReview()
}