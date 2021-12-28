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
import com.mdtlabs.ncd.appextensions.setSuccess
import com.mdtlabs.ncd.common.AppConstants
import com.mdtlabs.ncd.common.DateUtils
import com.mdtlabs.ncd.common.IntentConstants
import com.mdtlabs.ncd.common.StringConverter
import com.mdtlabs.ncd.common.StringConverter.getPHQ4ReadableName
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.RiskFactorModel
import com.mdtlabs.ncd.databinding.ActivityScreeningSummaryBinding
import com.mdtlabs.ncd.databinding.SummaryLayoutBinding
import com.mdtlabs.ncd.db.tables.SiteEntity
import com.mdtlabs.ncd.formgeneration.FormSummaryReporter
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.formsupport.CommonUtils
import com.mdtlabs.ncd.ui.screening.model.SiteDetails
import com.mdtlabs.ncd.ui.screening.viewmodel.ScreeningFormBuilderViewModel
import com.mdtlabs.ncd.uploadservice.UploadForegroundService
import dagger.hilt.android.AndroidEntryPoint
import timber.log.Timber

@AndroidEntryPoint
class ScreeningSummaryActivity : BaseActivity(), View.OnClickListener {

    private lateinit var binding: ActivityScreeningSummaryBinding

    private var isSiteChanged = false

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
        parseActivityIntent()
        attachObserver()
        initializeFormSummaryView()
        setListeners()
    }

    private fun parseActivityIntent() {

        intent?.let {
            if (it.hasExtra(DefinedParams.ScreeningEntityId)) {
                val rowId = it.getIntExtra(DefinedParams.ScreeningEntityId, -1)
                if (rowId > 0) {
                    viewModel.screeningEntityRowId = rowId
                }
            }
        }
    }

    private fun setListeners() {
        binding.btnNext.setOnClickListener(this)
        binding.etSiteChange.setOnClickListener(this)
    }

    private fun attachObserver() {

        viewModel.screeningEntity.observe(this, { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    val screeningEntity = resourceState.data
                    screeningEntity?.let { entity ->
                        entity.screeningDetails.let { screeningDetails ->
                            StringConverter.convertGivenStringToMap(screeningDetails)?.let { map ->
                                viewModel.formResponseLiveData.value?.data?.let {
                                    formSummaryReporter.populateSummary(it.formLayout, map)
                                    calculateOtherMetrics(map)
                                }
                            }
                        }
                    }
                }
            }
        })

        viewModel.formResponseLiveData.observe(this, { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    val formList = resourceState.data?.formLayout
                    formList?.let {
                        getScreeningEntityRecord()
                    } ?: hideLoading()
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

                        if (connectivityManager.isNetworkAvailable())
                            UploadForegroundService.startService(
                                this,
                                UploadForegroundService.ACTION_START
                            )
                        navigateToStatsActivity()
                    }
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
            }
        })
    }

    private fun navigateToStatsActivity() {
        val intent = Intent(
            this,
            StatsActivity::class.java
        )
        intent.putExtra(IntentConstants.IntentStatsFromSummary, true)
        startAsNewActivity(intent)
    }

    private fun getScreeningEntityRecord() {
        viewModel.getScreeningEntity(rowId = viewModel.screeningEntityRowId)
    }

    private fun calculateOtherMetrics(map: Map<String, Any>) {
        showBloodGlucoseValue(map)
        showBMIValue(map)
        showPHQ4Score(map)
        showFurtherAssessment()
    }

    private fun showBloodGlucoseValue(map: Map<String, Any>) {
        if (map.containsKey(DefinedParams.Glucose_Type)) {
            val type = map[DefinedParams.Glucose_Type] as String
            val glucoseValue = (map[DefinedParams.Glucose_Value] as String).toDouble()
            if (type == DefinedParams.RBS) {
                formSummaryReporter.setRBSBloodGlucose(glucoseValue)
                showBindingValue(
                    "Blood Glucose (RBS)",
                    getString(R.string.unit_mmol_l, glucoseValue.toString())
                )
            } else if (type == DefinedParams.FBS) {
                formSummaryReporter.setFBSBloodGlucose(glucoseValue)
                showBindingValue(
                    "Blood Glucose (FBS)",
                    getString(R.string.unit_mmol_l, glucoseValue.toString())
                )
            }
        }
    }

    private fun showFurtherAssessment() {
        binding.riskResultLayout.isEnabled = checkAssessmentCondition()
        if (checkAssessmentCondition()) {
            binding.riskResultLayout.text = getString(R.string.referred_for_nfurther_assessment)
        } else {
            binding.riskResultLayout.text = getString(R.string.no_assessment_required)
        }
    }

    private fun checkAssessmentCondition(): Boolean {
        return CommonUtils.checkAssessmentCondition(
            formSummaryReporter.getSystolicAverage(),
            formSummaryReporter.getDiastolicAverage(),
            formSummaryReporter.getPHQ4Score(),
            formSummaryReporter.getFBSBloodGlucose(),
            formSummaryReporter.getRBSBloodGlucose()
        )
    }

    private fun showPHQ4Score(map: Map<String, Any>) {
        if (map.containsKey(DefinedParams.PHQ4_Score)) {
            val phq4Score = map[DefinedParams.PHQ4_Score]
            if (phq4Score is Double) {
                formSummaryReporter.setPHQ4Score(phq4Score.toInt())
                showBindingValue(
                    getString(R.string.phq4_score),
                    getPHQ4ReadableName(score = phq4Score.toInt())
                )
            }
        }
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
                    DateUtils.getAgeInYearsDate(dateOfBirthString)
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

    private fun showBMIValue(map: Map<String, Any>) {
        if (map.containsKey(DefinedParams.BMI)) {
            val bmiValue = map[DefinedParams.BMI]
            if (bmiValue is Double) {
                showBindingValue(getString(R.string.bmi), bmiValue.toLong().toString())
            }
        }
    }

    private fun showBindingValue(title: String, value: String) {
        val summaryBinding = SummaryLayoutBinding.inflate(layoutInflater)
        summaryBinding.tvKey.text = title
        summaryBinding.tvValue.text = value
        binding.root.findViewWithTag<LinearLayout>(formSummaryReporter.getFormResultView())
            ?.addView(summaryBinding.root)
    }

    private fun initializeFormSummaryView() {
        binding.labelSiteChange.markMandatory()
        formSummaryReporter = FormSummaryReporter(this, binding.llFamilyRoot)
        viewModel.fetchWorkFlow(DefinedParams.Screening)
        SecuredPreference.getChosenSiteEntity()?.apply {
            binding.etSiteChange.text = site_name
            viewModel.siteDetail = SiteDetails(
                category,
                category_type,
                site_name,
                site_id,
                tenant_id
            )
        }
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.btnNext -> {
                if (isSiteChanged)
                    updatePatientScreening()
                else
                    viewModel.screeningLiveDate.setSuccess(data = true)
            }
            R.id.etSiteChange -> {
                resultLauncher.launch(Intent(this, ScreeningAccountSiteChangeActivity::class.java))
            }
        }
    }

    private fun updatePatientScreening() {
        val id = 1
        viewModel.getSavedSiteDetail()?.let { siteDetail ->
            viewModel.updatePatientScreeningInformation(id, siteDetail)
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
        isSiteChanged = true
        val siteModel: SiteEntity? =
            resultIntent.getSerializableExtra(AppConstants.INTENT_SPINNER_SELECTED_ITEM) as SiteEntity?
        siteModel ?: return
        siteModel.apply {
            binding.etSiteChange.text = name
            viewModel.siteDetail?.site_name = name
            viewModel.siteDetail?.site_id = id
            viewModel.siteDetail?.tenant_id = tenantId
        }
    }
}
