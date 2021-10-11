package com.mdtlabs.ncd.custom

import android.app.Activity
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.DialogGeneralBinding

class GeneralErrorDialog(private val listener: GeneralErrorListener) : DialogFragment() {

    companion object {

        const val TAG = "GeneralErrorDialog"

        private const val KEY_MESSAGE = "KEY_MESSAGE"
        private const val KEY_OKAY_BUTTON = "KEY_OKAY_BUTTON"
        private const val KEY_CANCEL_BUTTON = "KEY_CANCEL_BUTTON"

        fun newInstance(
            message: String,
            listener: GeneralErrorListener,
            context: Activity,
            okayButton: String = context.getString(R.string.ok),
            cancelButton: String = context.getString(R.string.cancel)
        ): GeneralErrorDialog {

            val args = Bundle()
            args.putString(KEY_MESSAGE, message)
            args.putString(KEY_OKAY_BUTTON, okayButton)
            args.putString(KEY_CANCEL_BUTTON, cancelButton)
            val fragment = GeneralErrorDialog(listener)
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
        setupView()
        setupClickListeners()
    }

    private fun setupView() {
        binding.tvErrorMessage.text = requireArguments().getString(KEY_MESSAGE)
        binding.btnOkay.text = requireArguments().getString(KEY_OKAY_BUTTON)
        binding.btnCancel.text = requireArguments().getString(KEY_CANCEL_BUTTON)
    }

    private fun setupClickListeners() {
        binding.btnOkay.setOnClickListener {
            dismiss()
            listener.errorDialogButtonTouched(true)
        }
        binding.btnCancel.setOnClickListener {
            dismiss()
            listener.errorDialogButtonTouched(false)
        }
    }

}
