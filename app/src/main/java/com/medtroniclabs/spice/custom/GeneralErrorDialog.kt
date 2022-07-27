package com.medtroniclabs.spice.custom

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.fragment.app.DialogFragment
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.databinding.DialogGeneralBinding

class GeneralErrorDialog(
    private val callback: (isPositiveResult: Boolean) -> Unit,
    private val isNegativeButtonNeed: Boolean
) : DialogFragment() {

    companion object {

        const val TAG = "GeneralErrorDialog"

        private const val KEY_MESSAGE = "KEY_MESSAGE"
        private const val KEY_OKAY_BUTTON = "KEY_OKAY_BUTTON"
        private const val KEY_CANCEL_BUTTON = "KEY_CANCEL_BUTTON"

        fun newInstance(
            message: String,
            callback: ((isPositiveResult: Boolean) -> Unit),
            context: Context,
            isNegativeButtonNeed: Boolean,
            okayButton: String = context.getString(R.string.ok),
            cancelButton: String = context.getString(R.string.cancel)
        ): GeneralErrorDialog {

            val args = Bundle()
            args.putString(KEY_MESSAGE, message)
            args.putString(KEY_OKAY_BUTTON, okayButton)
            args.putString(KEY_CANCEL_BUTTON, cancelButton)
            val fragment = GeneralErrorDialog(callback,isNegativeButtonNeed)
            fragment.arguments = args
            return fragment
        }
    }

    private lateinit var binding: DialogGeneralBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DialogGeneralBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        isCancelable = false
        setupView()
        setupClickListeners()
    }

    private fun setupView() {
        binding.tvErrorMessage.text = requireArguments().getString(KEY_MESSAGE)
        binding.btnOkay.text = requireArguments().getString(KEY_OKAY_BUTTON)
        binding.btnCancel.text = requireArguments().getString(KEY_CANCEL_BUTTON)
        if (isNegativeButtonNeed){
            binding.btnCancel.visibility = View.VISIBLE
        }else{
            binding.btnCancel.visibility = View.GONE
        }
    }

    private fun setupClickListeners() {
        binding.btnOkay.safeClickListener {
            dismiss()
            callback.invoke(true)
        }
        binding.btnCancel.safeClickListener {
            dismiss()
            callback.invoke(false)
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

}
