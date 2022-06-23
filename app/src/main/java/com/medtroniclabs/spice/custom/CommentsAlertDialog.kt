package com.medtroniclabs.spice.custom

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.fragment.app.DialogFragment
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.databinding.CommentsAlertDialogBinding

class CommentsAlertDialog(
    private val callback: (isPositiveResult: Boolean, comments: String?) -> Unit,
    private val isNegativeButtonNeed: Boolean
) : DialogFragment() {

    companion object {

        const val TAG = "CommentsAlertDialog"

        private const val KEY_TITLE = "KEY_TITLE"
        private const val KEY_MESSAGE = "KEY_MESSAGE"
        private const val KEY_OKAY_BUTTON = "KEY_OKAY_BUTTON"
        private const val KEY_CANCEL_BUTTON = "KEY_CANCEL_BUTTON"

        fun newInstance(
            context: Context,
            title: String? = null,
            message: String,
            isNegativeButtonNeed: Boolean,
            okayButton: String = context.getString(R.string.ok),
            cancelButton: String = context.getString(R.string.cancel),
            callback: ((isPositiveResult: Boolean, comments: String?) -> Unit),
        ): CommentsAlertDialog {

            val args = Bundle()
            args.putString(KEY_TITLE, title)
            args.putString(KEY_MESSAGE, message)
            args.putString(KEY_OKAY_BUTTON, okayButton)
            args.putString(KEY_CANCEL_BUTTON, cancelButton)
            val fragment = CommentsAlertDialog(callback,isNegativeButtonNeed)
            fragment.arguments = args
            return fragment
        }
    }

    private lateinit var binding: CommentsAlertDialogBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = CommentsAlertDialogBinding.inflate(inflater, container, false)
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        isCancelable = false
        setupView()
        setupClickListeners()
    }

    private fun setupView() {

        binding.tvTitle.text = requireArguments().getString(KEY_TITLE)
        binding.tvSubTitle.text = requireArguments().getString(KEY_MESSAGE)
        binding.btnOkay.text = requireArguments().getString(KEY_OKAY_BUTTON)
        binding.btnCancel.text = requireArguments().getString(KEY_CANCEL_BUTTON)
        if (isNegativeButtonNeed){
            binding.btnCancel.visibility = View.VISIBLE
        }else{
            binding.btnCancel.visibility = View.GONE
        }
    }

    private fun setupClickListeners() {
        binding.btnOkay.setOnClickListener {
            if (!binding.etComments.text?.toString().isNullOrEmpty())
            {
                binding.tvErrorMessage.visibility = View.GONE
                dismiss()
                callback.invoke(true, binding.etComments.text.toString())
            }
            else
                binding.tvErrorMessage.visibility = View.VISIBLE

        }
        binding.btnCancel.setOnClickListener {
            dismiss()
            callback.invoke(false, null)
        }
    }
}
