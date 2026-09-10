package org.medtroniclabs.uhis.ui

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.appcompat.widget.AppCompatEditText
import androidx.core.widget.doOnTextChanged
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.databinding.DialogSignedNumberBinding
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import kotlin.math.abs

/**
 * Dialog to select Positive/Negative and enter a positive integer magnitude.
 * On submit, delivers the signed [Int] via [onValueEntered].
 *
 * When [showTimeBreakdownInput] is true (used only by the assessment-timing dev tool),
 * two extra fields (Hours, Minutes) are also shown alongside the existing Days field, and the
 * signed day/hour/minute magnitudes are delivered together via [onValueEnteredWithTimeBreakdown]
 * instead of [onValueEntered].
 *
 * Cancel/close/back dismisses without invoking either callback.
 */
class SignedNumberDialog(
    context: Context,
    private val initialValue: Int? = null,
    private val initialHoursValue: Int? = null,
    private val initialMinutesValue: Int? = null,
    private val showTimeBreakdownInput: Boolean = false,
    private val onValueEnteredWithTimeBreakdown: ((days: Int, hours: Int, minutes: Int) -> Unit)? = null,
    private val onValueEntered: (Int) -> Unit = {},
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
        if (showTimeBreakdownInput) {
            binding.tvNumberLabel.text = context.getString(R.string.days)
            binding.tvHoursLabel.visibility = View.VISIBLE
            binding.etHours.visibility = View.VISIBLE
            binding.tvMinutesLabel.visibility = View.VISIBLE
            binding.etMinutes.visibility = View.VISIBLE
            initialHoursValue?.takeIf { it != 0 }?.let { value ->
                if (initialValue == null || initialValue == 0) {
                    isPositive = value > 0
                }
                binding.etHours.setText(abs(value).toString())
            }
            initialMinutesValue?.takeIf { it != 0 }?.let { value ->
                if ((initialValue == null || initialValue == 0) && (initialHoursValue == null || initialHoursValue == 0)) {
                    isPositive = value > 0
                }
                binding.etMinutes.setText(abs(value).toString())
            }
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
        binding.etHours.doOnTextChanged { _, _, _, _ ->
            updateSubmitButtonState()
        }
        binding.etMinutes.doOnTextChanged { _, _, _, _ ->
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
        val hasMagnitude = if (showTimeBreakdownInput) {
            parseMagnitude(binding.etNumber) != null ||
                parseMagnitude(binding.etHours) != null ||
                parseMagnitude(binding.etMinutes) != null
        } else {
            parseMagnitude(binding.etNumber) != null
        }
        binding.btnSubmit.isEnabled = isPositive != null && hasMagnitude
    }

    private fun parseMagnitude(editText: AppCompatEditText): Int? {
        val text =
            editText.text
                ?.toString()
                ?.trim()
                .orEmpty()
        if (text.isEmpty()) return null
        val value = text.toIntOrNull() ?: return null
        return value.takeIf { it >= 0 }
    }

    private fun signed(magnitude: Int?): Int {
        val sign = isPositive ?: return 0
        val value = magnitude ?: 0
        return if (sign) value else -value
    }

    private fun submitValue() {
        isPositive ?: return
        val days = parseMagnitude(binding.etNumber)
        if (!showTimeBreakdownInput) {
            days ?: return
            onValueEntered(signed(days))
            dismiss()
            return
        }
        val hours = parseMagnitude(binding.etHours)
        val minutes = parseMagnitude(binding.etMinutes)
        if (days == null && hours == null && minutes == null) return
        onValueEnteredWithTimeBreakdown?.invoke(signed(days), signed(hours), signed(minutes))
        dismiss()
    }

    companion object {
        const val TAG = "SignedNumberDialog"

        fun show(
            context: Context,
            initialValue: Int? = null,
            initialHoursValue: Int? = null,
            initialMinutesValue: Int? = null,
            showTimeBreakdownInput: Boolean = false,
            onValueEnteredWithTimeBreakdown: ((days: Int, hours: Int, minutes: Int) -> Unit)? = null,
            onValueEntered: (Int) -> Unit = {},
        ): SignedNumberDialog =
            SignedNumberDialog(
                context,
                initialValue,
                initialHoursValue,
                initialMinutesValue,
                showTimeBreakdownInput,
                onValueEnteredWithTimeBreakdown,
                onValueEntered,
            ).also { it.show() }
    }
}
