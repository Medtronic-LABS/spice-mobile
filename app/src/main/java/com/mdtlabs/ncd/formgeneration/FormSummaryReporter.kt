package com.mdtlabs.ncd.formgeneration

import android.content.Context
import android.content.ContextWrapper
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.CardLayoutBinding
import com.mdtlabs.ncd.databinding.SummaryLayoutBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.formgeneration.definedproperties.ViewType.VIEW_TYPE_FORM_AGE
import com.mdtlabs.ncd.formgeneration.definedproperties.ViewType.VIEW_TYPE_FORM_BP
import com.mdtlabs.ncd.formgeneration.definedproperties.ViewType.VIEW_TYPE_FORM_CARD_FAMILY
import com.mdtlabs.ncd.formgeneration.definedproperties.ViewType.VIEW_TYPE_TIME
import com.mdtlabs.ncd.formgeneration.model.FormLayout
import kotlin.math.roundToInt

class FormSummaryReporter(
    var context: Context,
    private val parentLayout: LinearLayout,
) : ContextWrapper(context) {

    private val rootSuffix = "rootView"
    private val reportRootSuffix = "reportRootView"
    private var systolicAverageSummary: Int? = null

    fun populateSummary(serverData: List<FormLayout>, resultMap: Map<String, Any>) {
        parentLayout.removeAllViews()
        serverData.forEach { formLayout ->
            formLayout.apply {
                when (viewType) {
                    VIEW_TYPE_FORM_CARD_FAMILY -> createCardView(formLayout)
                    VIEW_TYPE_FORM_BP -> creatBpSummaryView(formLayout, resultMap)
                    VIEW_TYPE_FORM_AGE -> createAgeSummaryView(formLayout, resultMap)
                    VIEW_TYPE_TIME -> createTimerSummarView(formLayout, resultMap)
                    else -> createSummaryView(formLayout, resultMap)
                }
            }
        }
    }

    private fun createCardView(formLayout: FormLayout) {
        val binding = CardLayoutBinding.inflate(LayoutInflater.from(context))
        formLayout.apply {
            binding.root.tag = id + rootSuffix
            binding.llFamilyRoot.tag = id
            binding.cardTitle.text = title
            getFamilyView(family)?.addView(binding.root) ?: kotlin.run {
                parentLayout.addView(binding.root)
            }
        }
    }

    private fun getFamilyView(family: String?): LinearLayout? {
        family ?: return null
        return parentLayout.findViewWithTag(family)
    }

    private fun createTimerSummarView(formLayout: FormLayout, resultMap: Map<String, Any>) {
        formLayout.apply {
            val binding = SummaryLayoutBinding.inflate(LayoutInflater.from(context))
            binding.root.tag = id + rootSuffix
            binding.tvKey.text = title
            if (resultMap.containsKey(id) && resultMap[id] is Map<*, *>) {
                val map = resultMap[id] as Map<*, *>
                var resultString = ""
                if (map.containsKey(DefinedParams.Hour)) {
                    resultString += "${map[DefinedParams.Hour]}:"
                }
                if (map.containsKey(DefinedParams.Minute)) {
                    resultString += "${map[DefinedParams.Minute]}"
                }
                if (map.containsKey(DefinedParams.AM_PM)) {
                    resultString += " ${map[DefinedParams.AM_PM]}"
                }
                binding.tvValue.text = resultString
            }
            getFamilyView(family)?.addView(binding.root)
                ?: kotlin.run {
                    parentLayout.addView(binding.root)
                }
        }
    }

    private fun creatBpSummaryView(formLayout: FormLayout, resultMap: Map<String, Any>) {
        formLayout.apply {
            var systolic = 0.0
            var diastolic = 0.0
            if (resultMap.containsKey(id)) {
                val actualMapList = resultMap[id]
                if (actualMapList is ArrayList<*>) {
                    actualMapList.forEach { map ->
                        if (map is Map<*, *> && map.containsKey(DefinedParams.Systolic)) {
                            systolic += (map[DefinedParams.Systolic] as Double)
                        }
                        if (map is Map<*, *> && map.containsKey(DefinedParams.Diastolic)) {
                            diastolic += (map[DefinedParams.Diastolic] as Double)
                        }
                    }
                }
                val binding = SummaryLayoutBinding.inflate(LayoutInflater.from(context))
                binding.root.tag = id + rootSuffix

                val systolicAverage = (systolic / 3).roundToInt()
                val diastolicAverage = (diastolic / 3).roundToInt()
                systolicAverageSummary = systolicAverage
                binding.tvKey.text = getString(R.string.average_blood_pressure)
                binding.tvValue.text =
                    getString(R.string.average_mmhg, systolicAverage, diastolicAverage)
                getFamilyView(family)?.addView(binding.root)
                    ?: kotlin.run {
                        parentLayout.addView(binding.root)
                    }
            }
        }
    }

    private fun createAgeSummaryView(formLayout: FormLayout, resultMap: Map<String, Any>) {
        formLayout.apply {
            if (resultMap.containsKey(id)) {
                val actualValue = resultMap[id]
                if (actualValue is Map<*, *>) {
                    if (actualValue.containsKey(DefinedParams.AgeInYears)) {
                        val ageInYears = actualValue[DefinedParams.AgeInYears]
                        if (ageInYears is String) {
                            val binding = SummaryLayoutBinding.inflate(LayoutInflater.from(context))
                            binding.tvKey.text = getString(R.string.age_in_years)
                            binding.tvValue.text = ageInYears
                            getFamilyView(family)
                                ?.addView(binding.root)
                                ?: kotlin.run {
                                    parentLayout.addView(binding.root)
                                }
                        }
                    }
                    if (actualValue.containsKey(DefinedParams.DateOfBirth)) {
                        val dateOfBirth = actualValue[DefinedParams.DateOfBirth]
                        if (dateOfBirth is String) {
                            val binding = SummaryLayoutBinding.inflate(LayoutInflater.from(context))
                            binding.tvKey.text = getString(R.string.dateofbirth)
                            binding.tvValue.text = dateOfBirth
                            getFamilyView(family)
                                ?.addView(binding.root)
                                ?: kotlin.run {
                                    parentLayout.addView(binding.root)
                                }
                        }
                    }
                }
            }
        }
    }

    private fun initialCardLayout(): View {
        val binding = CardLayoutBinding.inflate(LayoutInflater.from(context))
        binding.llFamilyRoot.tag = reportRootSuffix
        return binding.root
    }


    private fun createSummaryView(formLayout: FormLayout, resultMap: Map<String, Any>) {
        formLayout.apply {
            if (resultMap.containsKey(id)) {
                val binding = SummaryLayoutBinding.inflate(LayoutInflater.from(context))
                binding.root.tag = id + rootSuffix
                binding.tvKey.text = title
                binding.tvValue.text = getActualValue(resultMap[id])

                getFamilyView(family)?.addView(binding.root) ?: kotlin.run {
                    parentLayout.addView(binding.root)
                }
            }
        }
    }

    private fun getActualValue(value: Any?): String {
        if (value is String) {
            return value
        } else if (value is Map<*, *>) {
            if (value.containsKey(DefinedParams.NAME)) {
                val actual = value[DefinedParams.NAME]
                if (actual is String) {
                    return actual
                }
            }
        } else if (value is ArrayList<*>) {
            value.forEach { map ->
                if (map is Map<*, *>) {
                    if (map.containsKey(DefinedParams.NAME)) {
                        val actual = map[DefinedParams.NAME]
                        if (actual is String) {
                            return actual
                        }
                    }
                }
            }
        }
        return ""
    }

    fun getFormReporterView(): String {
        return reportRootSuffix
    }

    fun getSystolicAverage(): Int? {
        return systolicAverageSummary
    }
}