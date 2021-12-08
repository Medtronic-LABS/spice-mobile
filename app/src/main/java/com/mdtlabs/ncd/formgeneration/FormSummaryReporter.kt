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
import com.mdtlabs.ncd.formgeneration.model.FormLayout
import kotlin.math.roundToInt

class FormSummaryReporter(
    var context: Context,
    private val parentLayout: LinearLayout,
) : ContextWrapper(context) {

    private val rootSuffix = "rootView"
    private val resultRootSuffix = "resultRootView"
    private val bioDataRootSuffix = "bioRootView"
    private var systolicAverageSummary: Int? = null
    private var diastolicAverageSummary: Int? = null
    private var phQ4Score: Int? = null
    private var fbsBloodGlucose: Double? = null
    private var rbsBloodGlucose: Double? = null

    fun populateSummary(serverData: List<FormLayout>, resultMap: Map<String, Any>) {
        parentLayout.removeAllViews()
        parentLayout.addView(initialCardLayout(getString(R.string.bio_data), bioDataRootSuffix))
        parentLayout.addView(initialCardLayout(getString(R.string.result), resultRootSuffix))
        serverData.forEach { formLayout ->
            formLayout.apply {
                isSummary?.let {
                    when (viewType) {
                        VIEW_TYPE_FORM_AGE -> createAgeSummaryView(formLayout, resultMap)
                        VIEW_TYPE_FORM_BP -> creatBpSummaryView(formLayout, resultMap)
                        else -> createSummaryView(formLayout, resultMap)
                    }
                }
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
                    if (actualMapList.size > 0){
                        val binding = SummaryLayoutBinding.inflate(LayoutInflater.from(context))
                        binding.root.tag = id + rootSuffix
                        val systolicAverage = (systolic / actualMapList.size).roundToInt()
                        val diastolicAverage = (diastolic / actualMapList.size).roundToInt()
                        systolicAverageSummary = systolicAverage
                        diastolicAverageSummary = diastolicAverage
                        binding.tvKey.text = getString(R.string.average_blood_pressure)
                        binding.tvValue.text =
                            getString(R.string.average_mmhg, systolicAverage, diastolicAverage)
                        parentLayout.findViewWithTag<LinearLayout>(getFormResultView())
                            ?.addView(binding.root)
                    }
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
                        if (ageInYears is Number) {
                            val binding = SummaryLayoutBinding.inflate(LayoutInflater.from(context))
                            binding.tvKey.text = getString(R.string.age)
                            binding.tvValue.text = ageInYears.toInt().toString()
                            getFamilyView(bioDataRootSuffix)
                                ?.addView(binding.root)
                        }
                    }
                }
            }
        }
    }

    private fun initialCardLayout(title: String, tag: String): View {
        val binding = CardLayoutBinding.inflate(LayoutInflater.from(context))
        binding.llFamilyRoot.tag = tag
        binding.cardTitle.text = title
        return binding.root
    }


    private fun createSummaryView(formLayout: FormLayout, resultMap: Map<String, Any>) {
        formLayout.apply {
            if (resultMap.containsKey(id)) {
                val binding = SummaryLayoutBinding.inflate(LayoutInflater.from(context))
                binding.root.tag = id + rootSuffix
                binding.tvKey.text = title
                binding.tvValue.text = getActualValue(resultMap[id], optionsList)
                getFamilyView(bioDataRootSuffix)?.addView(binding.root)
            }
        }
    }

    private fun getActualValue(value: Any?, optionsList: ArrayList<Map<String, Any>>?): String {
        if (optionsList != null) {
            optionsList.forEach { map ->
                if (map.containsKey(DefinedParams.id)) {
                    val id = map[DefinedParams.id]
                    if (id != null && id == value) {
                        return map[DefinedParams.NAME] as String
                    }
                }
            }
        } else if (value is String) {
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

    fun getFormResultView(): String {
        return resultRootSuffix
    }

    fun getSystolicAverage(): Int? {
        return systolicAverageSummary
    }

    fun getDiastolicAverage(): Int? {
        return diastolicAverageSummary
    }

    fun setPhQ4Score(phQ4Score: Int) {
        this.phQ4Score = phQ4Score
    }

    fun getPhQ4Score(): Int? {
        return phQ4Score
    }

    fun setFbsBloodGlucose(glucose: Double) {
        fbsBloodGlucose = glucose
    }

    fun setRbsBloodGlucose(glucose: Double) {
        rbsBloodGlucose = glucose
    }

    fun getFbsBloodGlucose(): Double {
        return fbsBloodGlucose ?: 0.0
    }

    fun getRbsBloodGlucose(): Double {
        return rbsBloodGlucose ?: 0.0
    }
}