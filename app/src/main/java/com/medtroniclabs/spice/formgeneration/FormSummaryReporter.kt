package com.medtroniclabs.spice.formgeneration

import android.content.Context
import android.content.ContextWrapper
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.databinding.CardLayoutBinding
import com.medtroniclabs.spice.databinding.SummaryLayoutBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.definedproperties.ViewType.VIEW_TYPE_FORM_AGE
import com.medtroniclabs.spice.formgeneration.definedproperties.ViewType.VIEW_TYPE_FORM_BP
import com.medtroniclabs.spice.formgeneration.model.FormLayout
import com.medtroniclabs.spice.ui.FormResultGenerator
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
    private var phq4Score: Int? = null
    private var cvdRisk: String? = null
    private var fbsBloodGlucose: Double? = null
    private var rbsBloodGlucose: Double? = null

    fun populateSummary(serverData: List<FormLayout>, resultMap: Map<String, Any>) {
        parentLayout.removeAllViews()
        parentLayout.addView(initialCardLayout(getString(R.string.bio_data), bioDataRootSuffix))
        parentLayout.addView(initialCardLayout(getString(R.string.result), resultRootSuffix))
        serverData.forEach { formLayout ->
            formLayout.apply {
                isSummary?.let {
                    if(it)
                    {
                        when (viewType) {
                            VIEW_TYPE_FORM_AGE -> createAgeSummaryView(serverData, formLayout, resultMap)
                            VIEW_TYPE_FORM_BP -> createBPSummaryView(serverData, formLayout, resultMap)
                            else -> createSummaryView(formLayout, resultMap)
                        }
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

    private fun createBPSummaryView(serverData: List<FormLayout>, formLayout: FormLayout, resultMap: Map<String, Any>) {
        formLayout.apply {
            calculateAverageBloodPressure(serverData, id, resultMap)
            val binding = SummaryLayoutBinding.inflate(LayoutInflater.from(context))
            binding.root.tag = id + rootSuffix
            binding.tvKey.text = getString(R.string.average_blood_pressure)
            binding.tvValue.text =
                getString(R.string.average_mmhg, systolicAverageSummary, diastolicAverageSummary)
            parentLayout.findViewWithTag<LinearLayout>(getFormResultView())
                ?.addView(binding.root)
        }
    }

    private fun calculateAverageBloodPressure(serverData: List<FormLayout>, id: String, resultMap: Map<String, Any>) {
        var systolic = 0.0
        var diastolic = 0.0
        systolicAverageSummary = systolic.toInt()
        diastolicAverageSummary = diastolic.toInt()
        FormResultGenerator.findGroupId(serverData, id)?.let {
            val subMap = resultMap[it] as Map<String, Any>
            if (subMap.containsKey(id)) {
                val actualMapList = subMap[id]
                if (actualMapList is ArrayList<*>) {
                    actualMapList.forEach { map ->
                        if (map is Map<*, *> && map.containsKey(DefinedParams.Systolic)) {
                            systolic += (map[DefinedParams.Systolic] as Double)
                        }
                        if (map is Map<*, *> && map.containsKey(DefinedParams.Diastolic)) {
                            diastolic += (map[DefinedParams.Diastolic] as Double)
                        }
                    }
                    systolicAverageSummary = (systolic / actualMapList.size).roundToInt()
                    diastolicAverageSummary = (diastolic / actualMapList.size).roundToInt()
                }
            }
        }
    }

    private fun createAgeSummaryView(serverData: List<FormLayout>, formLayout: FormLayout, resultMap: Map<String, Any>) {
        formLayout.apply {
            FormResultGenerator.findGroupId(serverData, id)?.let {
                val subMap = resultMap[it] as Map<String, Any>
                if (subMap.containsKey(id)) {
                    val actualValue = subMap[id]
                    if (actualValue is Map<*, *>) {
                        if (actualValue.containsKey(DefinedParams.Age)) {
                            val ageInYears = actualValue[DefinedParams.Age]
                            if (ageInYears is Number) {
                                val binding =
                                    SummaryLayoutBinding.inflate(LayoutInflater.from(context))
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
    }

    private fun initialCardLayout(title: String, tag: String): View {
        val binding = CardLayoutBinding.inflate(LayoutInflater.from(context))
        binding.llFamilyRoot.tag = tag
        binding.cardTitle.text = title
        return binding.root
    }


    private fun createSummaryView(formLayout: FormLayout, resultMap: Map<String, Any>) {
        formLayout.apply {
            if (resultMap.containsKey(family)) {
                val subMap = resultMap[family] as Map<String, Any>
                if (subMap.containsKey(id)) {
                    val binding = SummaryLayoutBinding.inflate(LayoutInflater.from(context))
                    binding.root.tag = id + rootSuffix
                    binding.tvKey.text = title
                    binding.tvValue.text = getActualValue(subMap[id], optionsList)
                    getFamilyView(bioDataRootSuffix)?.addView(binding.root)
                }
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

    fun setPHQ4Score(phq4Score: Int) {
        this.phq4Score = phq4Score
    }

    fun getPHQ4Score(): Int? {
        return phq4Score
    }

    fun setFBSBloodGlucose(glucose: Double) {
        fbsBloodGlucose = glucose
    }

    fun setRBSBloodGlucose(glucose: Double) {
        rbsBloodGlucose = glucose
    }

    fun getFBSBloodGlucose(): Double {
        return fbsBloodGlucose ?: 0.0
    }

    fun getRBSBloodGlucose(): Double {
        return rbsBloodGlucose ?: 0.0
    }
}