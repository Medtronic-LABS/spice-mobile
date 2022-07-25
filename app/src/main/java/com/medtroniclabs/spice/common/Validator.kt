package com.medtroniclabs.spice.common

import android.content.Context
import android.util.Patterns
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.data.ui.BPModel
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.formgeneration.formsupport.ValidationUIModel
import com.medtroniclabs.spice.formgeneration.model.FormLayout
import java.util.regex.Pattern

object Validator {

    private const val PHONE_NUMBER_REGEX = "([0-9])\\1{4}"

    fun isEmailValid(email: String): Boolean {
        return Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }

    fun isValidMobileNumber(mobileNumber: String): Boolean {
        return Patterns.PHONE.matcher(mobileNumber).matches() && validatePhoneNumber(mobileNumber)
    }

    private fun validatePhoneNumber(phoneNumber: String): Boolean {
        val pattern = Pattern.compile(PHONE_NUMBER_REGEX)
        val matcher = pattern.matcher(phoneNumber)
        if (matcher.find()) {
            return false
        }
        return true
    }

    fun checkValidBPInput(context: Context, list: ArrayList<BPModel>, model: FormLayout? = null): ValidationUIModel {
        list.forEach {
            if (it.diastolic == null || it.systolic == null) {
                return ValidationUIModel(false)
            } else {
                val df = CommonUtils.getDecimalFormat("###.#")
                val minValue = model?.minValue ?: DefinedParams.BPAverageMinimumValue
                val maxValue = model?.maxValue ?: DefinedParams.BPAverageMaximumValue
                val pulseMinValue = model?.pulseMinValue ?: DefinedParams.PulseMinimumValue
                val pulseMaxValue = model?.pulseMaxValue ?: DefinedParams.PulseMaximumValue
                minValue.let { _ ->
                    if (it.diastolic!! < minValue.toDouble() || it.systolic!! < minValue.toDouble()) {
                        return ValidationUIModel(
                            false,
                            context.getString(
                                R.string.systolic_diastolic_min_validation,
                                df.format(minValue)
                            )
                        )
                    }
                }
                maxValue.let { _ ->
                    if (it.diastolic!! > maxValue.toDouble() || it.systolic!! > maxValue.toDouble()) {
                        return ValidationUIModel(
                            false,
                            context.getString(
                                R.string.systolic_diastolic_max_validation,
                                df.format(maxValue)
                            )
                        )
                    }
                }

                if (it.diastolic!! > it.systolic!!) {
                    return ValidationUIModel(
                        false,
                        context.getString(R.string.systolic_greater_than_diastolic)
                    )
                }

                it.pulse?.let { pulseVal ->
                    pulseMinValue.let { _ ->
                        if (pulseVal < pulseMinValue.toDouble()) {
                            return ValidationUIModel(
                                false,
                                context.getString(R.string.pulse_min_validation, df.format(pulseMinValue))
                            )
                        }
                    }

                    pulseMaxValue.let { _ ->
                        if (pulseVal > pulseMaxValue.toDouble()) {
                            return ValidationUIModel(
                                false,
                                context.getString(R.string.pulse_max_validation, df.format(pulseMaxValue))
                            )
                        }
                    }
                }

            }
        }
        return ValidationUIModel(true)
    }
}