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

    fun checkValidBPInput(
        context: Context,
        list: ArrayList<BPModel>,
        model: FormLayout? = null
    ): ValidationUIModel {
        list.forEach {
            val check = it.diastolic == null || it.systolic == null
            if (check)
                return ValidationUIModel(false)
            else {
                it.diastolic?.let { diastolic ->
                    it.systolic?.let { systolic ->
                        val minValue = model?.minValue ?: DefinedParams.BPAverageMinimumValue
                        val maxValue = model?.maxValue ?: DefinedParams.BPAverageMaximumValue
                        val pulseMinValue = model?.pulseMinValue ?: DefinedParams.PulseMinimumValue
                        val pulseMaxValue = model?.pulseMaxValue ?: DefinedParams.PulseMaximumValue

                        var errorMessage =
                            getDiaSysErrorMsg(context, minValue, maxValue, diastolic, systolic)

                        errorMessage?.let {
                            return ValidationUIModel(false, it)
                        } ?: kotlin.run {
                            it.pulse?.let { pulseVal ->
                                errorMessage = getPulseErrorMsg(
                                    context,
                                    pulseVal,
                                    pulseMinValue,
                                    pulseMaxValue
                                )

                                errorMessage?.let {
                                    return ValidationUIModel(false, it)
                                }
                            }
                        }
                    }
                }
            }
        }
        return ValidationUIModel(true)
    }

    private fun getPulseErrorMsg(
        context: Context,
        pulseVal: Double,
        pulseMinValue: Double,
        pulseMaxValue: Double
    ): String? {
        val df = CommonUtils.getDecimalFormat("###.#")
        var errorMessage: String? = null
        when {
            pulseVal < pulseMinValue -> errorMessage =
                context.getString(R.string.pulse_min_validation, df.format(pulseMinValue))
            pulseVal > pulseMaxValue -> errorMessage =
                context.getString(R.string.pulse_max_validation, df.format(pulseMaxValue))
        }
        return errorMessage
    }

    private fun getDiaSysErrorMsg(
        context: Context,
        minValue: Double,
        maxValue: Double,
        diastolic: Double,
        systolic: Double
    ): String? {
        val df = CommonUtils.getDecimalFormat("###.#")
        var errorMessage: String? = null
        when {
            diastolic < minValue || systolic < minValue -> errorMessage = context.getString(
                R.string.systolic_diastolic_min_validation,
                df.format(minValue)
            )
            diastolic > maxValue || systolic > maxValue -> errorMessage = context.getString(
                R.string.systolic_diastolic_max_validation,
                df.format(maxValue)
            )
            diastolic > systolic -> errorMessage =
                context.getString(R.string.systolic_greater_than_diastolic)
        }
        return errorMessage
    }
}