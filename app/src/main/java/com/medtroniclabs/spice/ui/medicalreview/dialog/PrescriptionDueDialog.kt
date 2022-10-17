package com.medtroniclabs.spice.ui.medicalreview.dialog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.databinding.DialogPrescriptionDueBinding
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.MedicalReviewBaseViewModel

class PrescriptionDueDialog() : DialogFragment(), View.OnClickListener {

    private val viewModel: MedicalReviewBaseViewModel by activityViewModels()

    constructor(listener: PrescriptionDueListener) : this() {
        this.listener = listener
    }
    private var listener: PrescriptionDueListener? = null
    companion object {
        const val TAG = "PrescriptionDueDialog"
        private const val KEY_MESSAGE = "KEY_MESSAGE"
        fun newInstance(
            message: String,
            listener: PrescriptionDueListener
        ): PrescriptionDueDialog {
            val args = Bundle()
            args.putString(KEY_MESSAGE, message)
            val fragment =  PrescriptionDueDialog(listener)
            fragment.arguments = args
            return fragment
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
        readArguments()
        setupView()
        binding.labelHeader.ivClose.safeClickListener(this)
        binding.btnYes.safeClickListener(this)
        binding.btnNo.safeClickListener(this)
    }

    private fun setupView() {
        binding.tvContent.text = requireArguments().getString(KEY_MESSAGE)
    }

    private fun readArguments() {
        arguments ?.let { }
    }

    /**
     * listener for view on click events
     * @param view respected view clicked
     */
    override fun onClick(view: View) {
        when (view.id) {
            binding.labelHeader.ivClose.id -> {
                viewModel.validateValues.value = 2
                dismiss()
            }
            R.id.btnNo -> {
                viewModel.validateValues.value = 2
                dismiss()
            }
            R.id.btnYes -> {
                dismiss()
                listener?.submitMedicalReview()
            }
        }
    }
}

interface PrescriptionDueListener {
    fun submitMedicalReview()
}