package com.mdtlabs.ncd.ui.screening

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.appextensions.markMandatory
import com.mdtlabs.ncd.common.AppConstants
import com.mdtlabs.ncd.common.IntentConstants
import com.mdtlabs.ncd.common.StringConverter
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.custom.SecuredPreference.getChosenSiteDetailRawString
import com.mdtlabs.ncd.custom.SecuredPreference.getScreeningEntryRawString
import com.mdtlabs.ncd.data.model.RiskFactorModel
import com.mdtlabs.ncd.databinding.ActivityScreeningSummaryBinding
import com.mdtlabs.ncd.databinding.SummaryLayoutBinding
import com.mdtlabs.ncd.db.tables.SiteEntity
import com.mdtlabs.ncd.formgeneration.FormSummaryReporter
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.screening.model.SiteDetails
import com.mdtlabs.ncd.ui.screening.viewmodel.ScreeningFormBuilderViewModel
import dagger.hilt.android.AndroidEntryPoint
import timber.log.Timber
import kotlin.math.roundToInt

@AndroidEntryPoint
class ScreeningSummaryActivity : BaseActivity(), View.OnClickListener {

    private lateinit var binding: ActivityScreeningSummaryBinding

    private val viewModel: ScreeningFormBuilderViewModel by viewModels()

    private lateinit var formSummaryReporter: FormSummaryReporter


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityScreeningSummaryBinding.inflate(layoutInflater)
        setMainContentView(
            binding.root,
            true,
            getString(R.string.screening_summary)
        )

        initializeFormSummaryView()
        attachObserver()
        setListeners()
    }

    private fun setListeners() {
        binding.btnNext.setOnClickListener(this)
        binding.etSiteChange.setOnClickListener(this)
    }

    private fun attachObserver() {
        viewModel.formResponseLiveData.observe(this, { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    val formList = resourceState.data?.formLayout
                    formList?.let { formDataList ->
                        SecuredPreference.getScreeningEntry()?.let { map ->
                            formSummaryReporter.populateSummary(formDataList, map)
                            calculateOtherMetrics(map)
                        }
                    }
                }
            }
        })

        viewModel.screeningLiveDate.observe(this, { resourceState ->
            when (resourceState.state) {

                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.SUCCESS -> {
                    if (resourceState.data != null && resourceState.data) {
                        val intent = Intent(
                            this,
                            StatsActivity::class.java
                        )
                        intent.putExtra(IntentConstants.IntentStatsFromSummary,true)
                        startAsNewActivity(intent)
                    }
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }

            }
        })
    }

    private fun calculateOtherMetrics(map: Map<String, Any>) {
        calculateBMIValues(map)
    }

    private fun calculateRiskFactor(
        map: Map<String, Any>,
        bmiValue: Double?,
        systolicAverage: Int?
    ) {
        val age: Int? = if (map.containsKey(DefinedParams.Age)) {
            val ageMap = map[DefinedParams.Age] as Map<*, *>
            when {
                ageMap.containsKey(DefinedParams.DateOfBirth) -> {
                    val dateOfBirthString = ageMap[DefinedParams.DateOfBirth] as String
                    StringConverter.getAgeInYearsDate(dateOfBirthString)
                }
                ageMap.containsKey(DefinedParams.AgeInYears) -> {
                    (ageMap[DefinedParams.AgeInYears] as String).toIntOrNull()
                }
                else -> {
                    null
                }
            }
        } else {
            null
        }

        val gender: String? = if (map.containsKey(DefinedParams.Gender)) {
            val optionMap = map[DefinedParams.Gender] as Map<*, *>
            if (optionMap.containsKey(DefinedParams.NAME)) {
                optionMap[DefinedParams.NAME] as String
            } else {
                null
            }
        } else {
            null
        }

        val smoker: Boolean? = if (map.containsKey(DefinedParams.Smoker)) {
            val optionMap = map[DefinedParams.Smoker] as Map<*, *>
            if (optionMap.containsKey(DefinedParams.NAME)) {
                (optionMap[DefinedParams.NAME] as String).equals(DefinedParams.Yes, true)
            } else {
                null
            }
        } else {
            null
        }

        val resultModel = viewModel.list.filter {
            it.smoker == smoker && it.gender.equals(gender, true) && isAgeInBetween(
                age,
                it.age
            )
        }

        if (resultModel.isNotEmpty()) {
            getRiskBasedOnParams(resultModel[0].riskfactors, bmiValue, systolicAverage)
        }
    }

    private fun getRiskBasedOnParams(
        riskFactors: ArrayList<RiskFactorModel>,
        bmiValue: Double?,
        systolicAverage: Int?
    ) {
        if (bmiValue == null || systolicAverage == null)
            return
        riskFactors.forEach { riskFactorModel ->
            if (checkBMIValue(riskFactorModel.bmi, bmiValue) && checkSBPValue(
                    riskFactorModel.sbp,
                    systolicAverage
                )
            ) {
                Timber.d("------=========-------->${riskFactorModel.risk}")
                return
            }
        }
    }

    private fun checkSBPValue(sbp: String, systolicAverage: Int): Boolean {
        if (sbp.startsWith("<")) {
            val stringList = sbp.split("<")
            if (stringList.size > 1) {
                val maxvalue = stringList[1].trim().toInt()
                if (systolicAverage < maxvalue) {
                    return true
                }
            }
        } else if (sbp.contains("-")) {
            val stringList = sbp.split("-")
            if (stringList.size > 1) {
                val minValue = stringList[0].trim().toInt()
                val maxValue = stringList[1].trim().toInt()
                if (systolicAverage in minValue..maxValue) {
                    return true
                }
            }
        } else if (sbp.contains(">=")) {
            val stringList = sbp.split(">=")
            if (stringList.size > 1) {
                val minValue = stringList[1].trim().toInt()
                if (systolicAverage >= minValue) {
                    return true
                }
            }
        }

        return false
    }

    private fun checkBMIValue(bmi: String, bmiValue: Double): Boolean {
        if (bmi.startsWith("<")) {
            val stringList = bmi.split("<")
            if (stringList.size > 1) {
                val maxvalue = stringList[1].trim().toDouble()
                if (bmiValue < maxvalue) {
                    return true
                }
            }
        } else if (bmi.contains("-")) {
            val stringList = bmi.split("-")
            if (stringList.size > 1) {
                val minValue = stringList[0].trim().toDouble()
                val maxValue = stringList[1].trim().toDouble()
                if (bmiValue > minValue && bmiValue < maxValue) {
                    return true
                }
            }
        } else if (bmi.contains(">")) {
            val stringList = bmi.split(">")
            if (stringList.size > 1) {
                val minValue = stringList[1].trim().toDouble()
                if (bmiValue > minValue) {
                    return true
                }
            }
        }

        return false
    }

    private fun isAgeInBetween(age: Int?, limit: String): Boolean {
        var status = false
        val limitArray = limit.split("-")
        if (age != null && limitArray.size == 2) {
            val minValue = limitArray[0].toIntOrNull()
            val maxValue = limitArray[1].toIntOrNull()
            if (minValue != null && maxValue != null) {
                status = age >= minValue && age <= maxValue
            }
        }
        return status
    }

    private fun calculateBMIValues(map: Map<String, Any>) {
        val bmiValue: Double?
        if (map.containsKey(DefinedParams.Weight) &&
            map.containsKey(DefinedParams.Height) &&
            map[DefinedParams.Height] is String &&
            map[DefinedParams.Weight] is String
        ) {
            val weight = (map[DefinedParams.Weight] as String).toDouble()
            val height = (map[DefinedParams.Height] as String).toDouble()
            bmiValue = ((weight / height) / height) * 10000
            showBindingValue(getString(R.string.bmi), bmiValue.roundToInt())
        } else {
            bmiValue = null
        }
        calculateRiskFactor(map, bmiValue, formSummaryReporter.getSystolicAverage())

    }

    private fun showBindingValue(title: String, value: Int) {
        val summaryBinding = SummaryLayoutBinding.inflate(layoutInflater)
        summaryBinding.tvKey.text = title
        summaryBinding.tvValue.text = "$value"
        binding.root.findViewWithTag<LinearLayout>(formSummaryReporter.getFormReporterView())
            ?.addView(summaryBinding.root)
    }

    private fun initializeFormSummaryView() {
        binding.labelSiteChange.markMandatory()
        formSummaryReporter = FormSummaryReporter(this, binding.llFamilyRoot)
        viewModel.fetchWorkFlow(DefinedParams.Screening)
        SecuredPreference.getChosenSiteEntity()?.apply {
            binding.etSiteChange.text = siteName
            viewModel.siteDetail = SiteDetails(
                category,
                categoryType,
                siteName,
                siteID,
                tenant_Id
            )
        }
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.btnNext -> {
                savePatientScreening()
            }
            R.id.etSiteChange -> {
                resultLauncher.launch(Intent(this, ScreeningAccountSiteChangeActivity::class.java))
            }
        }
    }

    private fun savePatientScreening() {
        getScreeningEntryRawString()?.let { screeningRawSring ->
            viewModel.savePatientScreeningInformation(screeningRawSring,viewModel.getSavedSiteDetail()?:getChosenSiteDetailRawString())
        }
    }

    private var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val data: Intent? = result.data
                data?.let { resultIntent ->
                    processSiteSelection(resultIntent)
                }
            }
        }

    private fun processSiteSelection(resultIntent: Intent) {
        val siteModel: SiteEntity? =
            resultIntent.getSerializableExtra(AppConstants.INTENT_SPINNER_SELECTED_ITEM) as SiteEntity?
        siteModel ?: return
        siteModel.apply {
            binding.etSiteChange.text = name
            viewModel.siteDetail?.siteName = name
            viewModel.siteDetail?.siteID = id
            viewModel.siteDetail?.tenant_Id = tenantId
        }
    }
}
