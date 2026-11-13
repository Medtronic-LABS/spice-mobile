package org.medtroniclabs.uhis.ui.assessment.fragment

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import androidx.core.content.ContextCompat
import androidx.core.graphics.toColorInt
import androidx.fragment.app.activityViewModels
import dagger.hilt.android.AndroidEntryPoint
import org.json.JSONArray
import org.json.JSONObject
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.gone
import org.medtroniclabs.uhis.appextensions.visible
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DateUtils
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.common.DefinedParams.CVD_RISK_SCORE_DISPLAY
import org.medtroniclabs.uhis.common.DefinedParams.DEFAULT_ID
import org.medtroniclabs.uhis.common.EntityMapper.getResultSpinnerMapList
import org.medtroniclabs.uhis.common.StringConverter
import org.medtroniclabs.uhis.data.LocalSpinnerResponse
import org.medtroniclabs.uhis.databinding.FragmentBdNcdSummaryBinding
import org.medtroniclabs.uhis.formgeneration.FormGenerator
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.formgeneration.listener.EmptyFormEventListener
import org.medtroniclabs.uhis.formgeneration.resolveSummaryLayouts
import org.medtroniclabs.uhis.formgeneration.utility.CustomSpinnerAdapter
import org.medtroniclabs.uhis.mappingkey.HouseHoldRegistration.SHASTHYA_KORMI_ID
import org.medtroniclabs.uhis.mappingkey.HouseHoldRegistration.SHASTHYA_SHEBIKA_ID
import org.medtroniclabs.uhis.model.AssessmentSummaryModel
import org.medtroniclabs.uhis.ui.BaseFragment
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.assessment.AssessmentCommonUtils
import org.medtroniclabs.uhis.ui.assessment.AssessmentCommonUtils.findValueByKey
import org.medtroniclabs.uhis.ui.assessment.AssessmentCommonUtils.getSpinnerDisplayValue
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.AVG_BLOOD_PRESSURE
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.AVG_DIASTOLIC
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.AVG_SYSTOLIC
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.BMI
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.BMI_CATEGORY
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.BP_LOG_DETAILS
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.CULTURE_VALUE
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.CVD_RISK
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.EYE_PROBLEM_CATARACTS
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.EYE_PROBLEM_MYOPIA
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.EYE_PROBLEM_OTHER
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.EYE_TEST_OUTCOME
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.FACILITY_TYPE_UPAZILA
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.GLUCOSE
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.GLUCOSE_TYPE
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.GLUCOSE_UNIT
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.HBA1CUnit
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.HEIGHT
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.MMHG
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.NAME
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.NCD_SYMPTOMS
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.REFERRAL_FACILITY_TYPE
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.ReferredPHUSiteID
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.WEIGHT
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.hba1c
import org.medtroniclabs.uhis.ui.assessment.referrallogic.NCDReferralColorEvaluator
import org.medtroniclabs.uhis.ui.assessment.referrallogic.utils.ReferralStatus
import org.medtroniclabs.uhis.ui.assessment.viewmodel.AssessmentViewModel
import org.medtroniclabs.uhis.ui.household.viewmodel.HouseRegistrationViewModel

@AndroidEntryPoint
class NCDAssessmentSummaryFragment : BaseFragment<FragmentBdNcdSummaryBinding>() {
    private val viewModel: AssessmentViewModel by activityViewModels()
    private val householdRegistrationViewModel: HouseRegistrationViewModel by activityViewModels()
    private lateinit var formGenerator: FormGenerator

    companion object {
        const val TAG = "NCDAssessmentSummaryFragment"

        fun newInstance(): NCDAssessmentSummaryFragment = NCDAssessmentSummaryFragment()
    }

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ): FragmentBdNcdSummaryBinding = FragmentBdNcdSummaryBinding.inflate(inflater, container, false)

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        formGenerator = FormGenerator(
            requireContext(),
            binding.llForm,
            EmptyFormEventListener(),
            binding.scrollView,
            translate = isTranslationEnabled,
        )
        viewModel.summaryFormLayoutsLiveData.observe(viewLifecycleOwner) {
            // Display this only for SK
            if (CommonUtils.isSk()) {
                bindImportantCounselling()
            }
        }
        viewModel.getSummaryFormData(MenuConstants.NCD_MENU_ID)
        initView()
        attachObservers()
    }

    private fun initView() {
        if (viewModel.referralStatus == ReferralStatus.Referred.name) {
            viewModel.otherAssessmentDetails[AssessmentDefinedParams.NextFollowupDate] = DateUtils.convertDateTimeToDate(
                DateUtils.getDateAfterDays(5),
                DateUtils.DATE_ddMMyyyy,
                DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                inUTC = true,
            )
        }

        binding.btnDone.safeClickListener {
            viewModel.setAnalyticsData(
                eventName = "${viewModel.eventName} ${AnalyticsDefinedParams.SUMMARY} ${AnalyticsDefinedParams.SUBMIT_BUTTON_TRIGGERED}",
                isCompleted = true,
            )
            viewModel.updateOtherAssessmentDetails()
        }
    }

    override fun getUserJourney(): String = "${viewModel.eventName} ${AnalyticsDefinedParams.SUMMARY} ${AnalyticsDefinedParams.SCREEN}"

    private fun attachObservers() {
        viewModel.assessmentStringLiveData.observe(viewLifecycleOwner) { assessmentString ->
            if (assessmentString.isNullOrBlank()) return@observe
            val json = JSONObject(assessmentString)
            updateStatusBar(json)
            if (viewModel.isFollowupVisit) {
                applyRiskColor(json)
            }
            val items = createNCDSummaryData(json)
            createSummaryView(items, json)
            // Display this only for SK
            if (CommonUtils.isSk()) {
                bindImportantCounselling()
            }
        }
    }

    /**
     * Draws Important counselling under the result card.
     *
     * The result card is left as it is. A counselling row is drawn only when its rule matches.
     */
    private fun bindImportantCounselling() {
        val assessmentString = viewModel.assessmentStringLiveData.value
        if (assessmentString.isNullOrBlank()) {
            return
        }
        val summaryLayouts = viewModel.summaryFormLayoutsLiveData.value
            ?.data
            ?.formLayout
            ?: return
        val answers = StringConverter.stringToMap(assessmentString)[AssessmentDefinedParams.ncd] as? Map<*, *>
        val answerLayouts = viewModel.formLayoutsLiveData.value
            ?.data
            ?.formLayout
            .orEmpty()
        formGenerator.populateViews(resolveSummaryLayouts(summaryLayouts, answers, answerLayouts))
    }

    private fun applyRiskColor(json: JSONObject) {
        val systolic = (findValueByKey(json, AVG_SYSTOLIC) as? Number)?.toInt()?.takeIf { it > 0 }
        val diastolic = (findValueByKey(json, AVG_DIASTOLIC) as? Number)?.toInt()?.takeIf { it > 0 }
        val glucoseUnit = findValueByKey(json, GLUCOSE_UNIT) as? String
        val glucoseType = findValueByKey(json, GLUCOSE_TYPE) as? String
        val glucoseValue = (findValueByKey(json, GLUCOSE) as? Number)?.toDouble()?.takeIf { it > 0 }
        val hasSymptoms = hasNcdSymptoms(json)
        val colorResult = NCDReferralColorEvaluator.evaluate(
            NCDReferralColorEvaluator.Input(
                systolic = systolic,
                diastolic = diastolic,
                glucoseUnit = glucoseUnit,
                glucoseType = glucoseType,
                glucoseValue = glucoseValue,
                hasSymptoms = hasSymptoms,
            ),
        )
        binding.riskResultLayout.backgroundTintList =
            ColorStateList.valueOf(colorResult.colorHex.toColorInt())
    }

    private fun hasNcdSymptoms(json: JSONObject): Boolean {
        val symptoms = findValueByKey(json, NCD_SYMPTOMS)
        return symptoms is JSONArray && symptoms.length() > 0
    }

    private fun createSummaryView(
        listSummaryData: MutableList<AssessmentSummaryModel>?,
        json: JSONObject,
    ) {
        listSummaryData?.let { summaryData ->
            binding.parentLayout.removeAllViews()

            getStatus(viewModel.referralStatus)?.let {
                bindSummaryView(
                    getString(R.string.patient_status),
                    it,
                )
            }

            summaryData.forEach { item ->
                val rawValue =
                    getSpinnerDisplayValue(
                        item.id.toString(),
                        item.value,
                        isTranslationEnabled,
                        viewModel.formLayoutsLiveData.value
                            ?.data
                            ?.formLayout,
                    ) ?: item.value
                val title = if (isTranslationEnabled) item.cultureValue else item.title
                when (item.id) {
                    BMI -> {
                        val bmiDisplay = AssessmentCommonUtils.formatBMISummaryDisplay(
                            requireContext(),
                            findValueByKey(json, BMI),
                        )
                        bindSummaryView(title, bmiDisplay ?: rawValue)
                    }

                    CVD_RISK -> {
                        AssessmentCommonUtils.formatCVDRiskSummaryDisplay(requireContext(), json)?.let {
                            bindSummaryView(title, it.first, it.second)
                        } ?: rawValue?.let { bindSummaryView(title, it) }
                    }

                    SHASTHYA_KORMI_ID -> {
                        val displayValue = resolveShasthyaName(item.value, householdRegistrationViewModel.shasthyaKormiListResponse.value?.data) ?: rawValue
                        bindSummaryView(title, displayValue)
                    }

                    SHASTHYA_SHEBIKA_ID -> {
                        val displayValue = resolveShasthyaName(item.value, householdRegistrationViewModel.shasthyaShebikaListResponse.value?.data) ?: rawValue
                        bindSummaryView(title, displayValue)
                    }

                    else -> {
                        bindSummaryView(title, rawValue)
                    }
                }
            }
        }
    }

    /**
     * FormGenerator only stores the selected SK/SS's id; resolve it to a display name from the
     * same household-registration SK/SS list the assessment form used to populate the spinner.
     */
    private fun resolveShasthyaName(
        selectedId: String?,
        entities: LocalSpinnerResponse?,
    ): String? {
        if (selectedId.isNullOrBlank() || entities == null) return null
        return getResultSpinnerMapList(entities)
            .find { it[DefinedParams.ID]?.toString() == selectedId }
            ?.get(DefinedParams.NAME) as? String
    }

    private fun getStatus(referralStatus: String?): String? =
        when (referralStatus) {
            ReferralStatus.Referred.name -> {
                getString(R.string.referred)
            }

            ReferralStatus.OnTreatment.name -> {
                getString(R.string.on_treatment)
            }

            ReferralStatus.Recovered.name -> {
                getString(R.string.recovered)
            }

            else -> {
                null
            }
        }

    private fun updateStatusBar(json: JSONObject) {
        when (viewModel.referralStatus) {
            ReferralStatus.Referred.name -> {
                val referralTypeSite = findValueByKey(json, REFERRAL_FACILITY_TYPE) as String
                viewModel.otherAssessmentDetails[REFERRAL_FACILITY_TYPE] = referralTypeSite

                if (viewModel.isNCD360Facility() && !CommonUtils.isFoPoOrChcp() &&
                    referralTypeSite != FACILITY_TYPE_UPAZILA
                ) {
                    viewModel.nearestFacilityLiveData.value?.data?.let { siteList ->
                        loadPhuSitesList(siteList)
                    }
                    binding.labelPhuReferred.visible()
                    binding.etPhuChange.visible()
                } else {
                    binding.labelPhuReferred.gone()
                    binding.etPhuChange.gone()
                }
                binding.riskResultLayout.backgroundTintList =
                    ContextCompat.getColorStateList(requireContext(), R.color.attention_color)

                if (referralTypeSite == FACILITY_TYPE_UPAZILA) {
                    binding.riskResultLayout.text = getString(R.string.referred_for_nfurther_assessment_Upazila)
                } else {
                    binding.riskResultLayout.text = getString(R.string.referred_for_nfurther_assessment_cc)
                }
            }

            else -> {
                // No NCD referral: show eye-problem refer message when Cataract / Myopia / Other.
                binding.labelPhuReferred.gone()
                binding.etPhuChange.gone()
                val eyeTestOutcome = findValueByKey(json, EYE_TEST_OUTCOME)?.toString()
                val needsEyeReferral =
                    eyeTestOutcome == EYE_PROBLEM_CATARACTS ||
                        eyeTestOutcome == EYE_PROBLEM_MYOPIA ||
                        eyeTestOutcome == EYE_PROBLEM_OTHER
                if (needsEyeReferral) {
                    binding.riskResultLayout.backgroundTintList =
                        ContextCompat.getColorStateList(requireContext(), R.color.attention_color)
                    binding.riskResultLayout.text =
                        getString(R.string.refer_patient_for_further_assessment)
                } else {
                    binding.riskResultLayout.backgroundTintList =
                        ContextCompat.getColorStateList(requireContext(), R.color.green_attention_color)
                    binding.riskResultLayout.text =
                        getString(R.string.no_further_assessment_required)
                }
            }
        }
    }

    private fun createNCDSummaryData(json: JSONObject): MutableList<AssessmentSummaryModel>? =
        viewModel.formLayoutsLiveData.value
            ?.data
            ?.formLayout
            ?.filter { it.isSummary == true }
            ?.mapNotNull { formLayout ->
                val value = getValueFromJson(formLayout.id, json)

                value?.let {
                    AssessmentSummaryModel(
                        title = formLayout.titleSummary ?: formLayout.title,
                        id = formLayout.id,
                        cultureValue = formLayout.titleSummaryCulture ?: formLayout.titleCulture,
                        value = it,
                    )
                }
            }?.toMutableList()

    fun getCurrentAnsweredStatus(): Boolean = viewModel.otherAssessmentDetails.isNotEmpty()

    private fun getValueFromJson(
        id: String,
        jsonObject: JSONObject,
    ): String? {
        return when (id) {
            NCD_SYMPTOMS -> {
                val list = mutableListOf<String>()
                findValueByKey(jsonObject, id)?.let {
                    val jsonArray = it as JSONArray

                    for (i in 0 until jsonArray.length()) {
                        val sign = jsonArray.getJSONObject(i)
                        val name = sign.optString(NAME)
                        val cultureValue = sign.optString(CULTURE_VALUE)
                        if (isTranslationEnabled && cultureValue.isNotBlank()) {
                            list.add(cultureValue)
                        } else {
                            list.add(name)
                        }
                    }

                    return list.joinToString(", ")
                }
            }

            HEIGHT, WEIGHT -> {
                findValueByKey(jsonObject, id)?.toString()
            }

            GLUCOSE -> {
                val glucoseValue = findValueByKey(jsonObject, id)
                val unit = findValueByKey(jsonObject, GLUCOSE_UNIT)
                val type = findValueByKey(jsonObject, GLUCOSE_TYPE)
                if (unit != null && type != null && glucoseValue != null) {
                    "${glucoseValue as Double} ${unit as String} (${type as String})"
                } else {
                    null
                }
            }

            hba1c -> {
                val hba1 = findValueByKey(jsonObject, id)
                val unit = findValueByKey(jsonObject, HBA1CUnit)
                if (unit != null && hba1 != null) {
                    "${hba1 as Double} ${unit as String}"
                } else {
                    null
                }
            }

            BMI -> {
                val bmi = (findValueByKey(jsonObject, id) as? Number)?.toDouble()
                val bmiCategory = findValueByKey(jsonObject, BMI_CATEGORY) as? String
                if (bmi != null && bmiCategory != null) {
                    "${CommonUtils.getDecimalFormatted(bmi)} ($bmiCategory)"
                } else {
                    bmi?.let { CommonUtils.getDecimalFormatted(it) }
                }
            }

            BP_LOG_DETAILS -> {
                val bp = findValueByKey(jsonObject, AVG_BLOOD_PRESSURE) as? String
                "$bp $MMHG"
            }

            CVD_RISK -> {
                val cvdRiskLevel = findValueByKey(jsonObject, CVD_RISK_SCORE_DISPLAY)
                if (cvdRiskLevel != null) {
                    cvdRiskLevel as String
                } else {
                    null
                }
            }

            else -> {
                findValueByKey(jsonObject, id)?.toString()
            }
        }
    }

    private fun loadPhuSitesList(healthFacilityList: ArrayList<Map<String, Any>>) {
        val adapter = CustomSpinnerAdapter(requireContext())
        adapter.setData(healthFacilityList)
        binding.etPhuChange.adapter = adapter
        binding.etPhuChange.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    adapterView: AdapterView<*>?,
                    view: View?,
                    pos: Int,
                    itemId: Long,
                ) {
                    val selectedItem = adapter.getData(position = pos)
                    selectedItem?.let {
                        val selectedId = it[DefinedParams.ID] as String?
                        if (selectedId != DEFAULT_ID) {
                            viewModel.otherAssessmentDetails[ReferredPHUSiteID] = selectedId.toString()
                        } else {
                            if (viewModel.otherAssessmentDetails.containsKey(ReferredPHUSiteID)) {
                                viewModel.otherAssessmentDetails.remove(ReferredPHUSiteID)
                            }
                        }
                    }
                }

                override fun onNothingSelected(p0: AdapterView<*>?) {
                }
            }
    }

    private fun bindSummaryView(
        title: String?,
        value: CharSequence?,
        valueTextColor: Int? = null,
    ) {
        AssessmentCommonUtils
            .createSummaryLayout(
                requireContext(),
                title,
                value,
                valueTextColor,
            )?.let { binding.parentLayout.addView(it) }
    }
}
