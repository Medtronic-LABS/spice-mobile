package org.medtroniclabs.uhis.ui.assessment.utils

import android.content.Context
import android.graphics.Typeface
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.widget.TextView
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.appextensions.gone
import org.medtroniclabs.uhis.appextensions.visible
import org.medtroniclabs.uhis.formgeneration.FormGenerator
import org.medtroniclabs.uhis.formgeneration.model.BPModel
import org.medtroniclabs.uhis.mappingkey.Screening
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.BN_STATUS_HIGH_RISK
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.BP_AVERAGE_SUFFIX
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.BP_LOG_DETAILS
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.STATUS_HIGH_RISK
import org.medtroniclabs.uhis.ui.assessment.referrallogic.NCDReferralColorEvaluator
import org.medtroniclabs.uhis.ui.assessment.referrallogic.ReferralResultGenerator
import org.medtroniclabs.uhis.ui.assessment.referrallogic.ReferredReason

/**
 * Shows the live Average BP and the blood pressure / blood glucose "High Risk" highlights
 * while an assessment form with the NCD BP and glucose fields is being filled.
 *
 * Shared by the NCD and Cataract assessment fragments. Forward every value change from the
 * [FormGenerator] callback to [onValueChanged]; ids it does not handle are ignored.
 */
class BpBgHighRiskHighlighter(
    private val context: Context,
    private val formGenerator: FormGenerator,
    private val isTranslationEnabled: Boolean,
) {
    /**
     * True when the member already has a service history for this form's menu.
     */
    var isFollowUpVisit: Boolean = false

    /**
     * True when the form's submit uses the NCD risk algorithm on follow-up visits, so the live
     * highlight matches the saved referral result. Only takes effect when [isFollowUpVisit] is true.
     */
    var useNcdRiskAlgorithm: Boolean = false

    private val originalTitles = HashMap<String, String>()
    private val generator = ReferralResultGenerator()

    /**
     * Re-evaluates the BP or glucose highlight when [id] is one of their fields.
     */
    fun onValueChanged(
        id: String,
        map: HashMap<String, Any>,
    ) {
        when (id) {
            BP_LOG_DETAILS -> handleBpHighRiskHighlight(map)
            Screening.BloodGlucoseID, Screening.Glucose_Type, Screening.GlucoseUnit -> handleBgHighRiskHighlight(map)
        }
    }

    private val isRiskAlgorithmActive: Boolean
        get() = isFollowUpVisit && useNcdRiskAlgorithm

    /**
     * Shows the live Average BP under the readings and highlights it while the form is being filled.
     * The average is the rounded mean of the complete readings (Reading 1 alone, or Reading 1 and 2),
     * the same value the summary page shows. When the average meets the referral threshold, the value
     * and a "(High Risk)" suffix are shown in red, and the inputs of the high column(s) get a red
     * border. Everything is cleared as soon as the average no longer meets the threshold.
     */
    private fun handleBpHighRiskHighlight(map: HashMap<String, Any>) {
        val (avgSystolic, avgDiastolic) = AssessmentUtil.peekAverageBloodPressure(map)
        val hasAverage = avgSystolic > 0 && avgDiastolic > 0
        val systolicHigh = hasAverage && generator.isSystolicHigh(avgSystolic.toDouble())
        val diastolicHigh = hasAverage && generator.isDiastolicHigh(avgDiastolic.toDouble())

        val readings = map[BP_LOG_DETAILS] as? List<*>
        for (index in 0 until BP_READING_COUNT) {
            val reading = readings?.getOrNull(index) as? BPModel
            val isCompleteReading = (reading?.systolic ?: 0.0) > 0 && (reading?.diastolic ?: 0.0) > 0
            setBpInputHighRisk("$index-${formGenerator.systolicSuffix}", isCompleteReading && systolicHigh)
            setBpInputHighRisk("$index-${formGenerator.diastolicSuffix}", isCompleteReading && diastolicHigh)
        }

        var isHighRisk = systolicHigh || diastolicHigh
        if (hasAverage && isRiskAlgorithmActive && !isHighRisk) {
            isHighRisk = ReferredReason.bloodPressure in
                NCDReferralColorEvaluator.referralReasons(
                    NCDReferralColorEvaluator.Input(systolic = avgSystolic, diastolic = avgDiastolic),
                )
        }

        val label = formGenerator.getViewByTag(BP_LOG_DETAILS + BP_AVERAGE_SUFFIX) as? TextView ?: return
        if (!hasAverage) {
            label.gone()
            return
        }
        label.text = buildAverageBpText(avgSystolic, avgDiastolic, isHighRisk)
        label.visible()
    }

    /**
     * Builds "Average BP - 150/95 (High Risk)": the value in bold, and the value and the
     * suffix in red when the average is high risk.
     */
    private fun buildAverageBpText(
        systolic: Int,
        diastolic: Int,
        isHighRisk: Boolean,
    ): CharSequence {
        val red = context.getColor(R.color.notification_red)
        return SpannableStringBuilder(context.getString(R.string.average_bp_label)).apply {
            append(" ")
            val valueStart = length
            append("$systolic/$diastolic")
            setSpan(StyleSpan(Typeface.BOLD), valueStart, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (isHighRisk) {
                setSpan(ForegroundColorSpan(red), valueStart, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                val suffixStart = length
                append(" (${context.getString(R.string.high_risk)})")
                setSpan(ForegroundColorSpan(red), suffixStart, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
    }

    private fun setBpInputHighRisk(
        tag: String,
        isHigh: Boolean,
    ) {
        val input = formGenerator.getViewByTag(tag) as? TextView ?: return
        input.setBackgroundResource(
            if (isHigh) R.drawable.edittext_background_high_risk else R.drawable.edittext_background_selector,
        )
        input.setTextColor(
            context.getColor(if (isHigh) R.color.notification_red else R.color.secondary_black),
        )
    }

    /**
     * Shows or clears the red "High Risk" status on the blood glucose title, and the red border
     * on its input, while the form is being filled, using the same threshold as the form's referral.
     */
    private fun handleBgHighRiskHighlight(map: HashMap<String, Any>) {
        val bgResult = AssessmentUtil.peekGlucose(map)
        val isHighRisk = if (isRiskAlgorithmActive) {
            ReferredReason.bloodGlucose in
                NCDReferralColorEvaluator.referralReasons(
                    NCDReferralColorEvaluator.Input(
                        glucoseUnit = bgResult.first,
                        glucoseType = bgResult.second,
                        glucoseValue = bgResult.third,
                    ),
                )
        } else {
            generator.isBloodGlucoseReferralRequired(bgResult, isFollowUpVisit)
        }
        AssessmentUtil.updateFieldTitleWithStatus(
            formGenerator,
            originalTitles,
            isTranslationEnabled,
            Screening.BloodGlucoseID,
            if (isHighRisk) STATUS_HIGH_RISK else null,
            if (isHighRisk) BN_STATUS_HIGH_RISK else null,
            boldStatus = true,
        )
    }

    private companion object {
        const val BP_READING_COUNT = 3
    }
}
