package org.medtroniclabs.uhis.ui

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.core.widget.doOnTextChanged
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.databinding.DialogSignedNumberBinding
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import kotlin.math.abs

/**
 * Dialog to select Positive/Negative and enter a positive integer magnitude.
 * On submit, delivers the signed [Int] via [onValueEntered].
 * Cancel/close/back dismisses without invoking the callback.
 */
class SignedNumberDialog(
    context: Context,
    private val initialValue: Int? = null,
    private val onValueEntered: (Int) -> Unit,
) : Dialog(context),
    View.OnClickListener {
    private lateinit var binding: DialogSignedNumberBinding
    private var isPositive: Boolean? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        binding = DialogSignedNumberBinding.inflate(layoutInflater)
        setContentView(binding.root)
        window?.setBackgroundDrawableResource(R.color.transparent)
        setCancelable(true)
        setCanceledOnTouchOutside(true)
        setupViews()
        setListeners()
        updateButtonStates()
        updateSubmitButtonState()
    }

    override fun onStart() {
        super.onStart()
        val widthPercent =
            if (CommonUtils.checkIsLargeTablet(context) || CommonUtils.checkIsTablet(context)) {
                0.75
            } else {
                0.95
            }
        val width = (context.resources.displayMetrics.widthPixels * widthPercent).toInt()
        window?.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private fun setupViews() {
        binding.labelHeader.titleView.text = context.getString(R.string.enter_value)
        initialValue?.takeIf { it != 0 }?.let { value ->
            isPositive = value > 0
            binding.etNumber.setText(abs(value).toString())
        } ?: run {
            isPositive = false
        }
    }

    private fun setListeners() {
        binding.labelHeader.ivClose.safeClickListener(this)
        binding.tvPositive.safeClickListener(this)
        binding.tvNegative.safeClickListener(this)
        binding.btnSubmit.setOnClickListener(this)
        binding.etNumber.doOnTextChanged { _, _, _, _ ->
            updateSubmitButtonState()
        }
    }

    override fun onClick(view: View) {
        when (view.id) {
            binding.labelHeader.ivClose.id -> {
                dismiss()
            }

            R.id.tvPositive -> {
                isPositive = true
                updateButtonStates()
            }

            R.id.tvNegative -> {
                isPositive = false
                updateButtonStates()
            }

            R.id.btnSubmit -> {
                submitValue()
            }
        }
    }

    private fun updateButtonStates() {
        binding.tvPositive.isSelected = isPositive == true
        binding.tvNegative.isSelected = isPositive == false
        updateSubmitButtonState()
    }

    private fun updateSubmitButtonState() {
        binding.btnSubmit.isEnabled = isPositive != null && parseMagnitude() != null
    }

    private fun parseMagnitude(): Int? {
        val text =
            binding.etNumber.text
                ?.toString()
                ?.trim()
                .orEmpty()
        if (text.isEmpty()) return null
        val value = text.toIntOrNull() ?: return null
        return value.takeIf { it >= 0 }
    }

    private fun submitValue() {
        val magnitude = parseMagnitude() ?: return
        val signed =
            when (isPositive) {
                true -> magnitude
                false -> -magnitude
                null -> return
            }
        onValueEntered(signed)
        dismiss()
    }

    companion object {
        const val TAG = "SignedNumberDialog"

        fun show(
            context: Context,
            initialValue: Int? = null,
            onValueEntered: (Int) -> Unit,
        ): SignedNumberDialog = SignedNumberDialog(context, initialValue, onValueEntered).also { it.show() }
    }
}
