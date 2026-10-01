package org.medtroniclabs.uhis.ui.assessment.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import androidx.core.content.ContextCompat
import androidx.fragment.app.activityViewModels
import dagger.hilt.android.AndroidEntryPoint
import org.json.JSONObject
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.gone
import org.medtroniclabs.uhis.appextensions.visible
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.common.DefinedParams.DEFAULT_ID
import org.medtroniclabs.uhis.common.DefinedParams.ID
import org.medtroniclabs.uhis.common.EntityMapper.getResultSpinnerMapList
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.LocalSpinnerResponse
import org.medtroniclabs.uhis.databinding.FragmentBdNcdSummaryBinding
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.formgeneration.model.FormLayout
import org.medtroniclabs.uhis.formgeneration.utility.CustomSpinnerAdapter
import org.medtroniclabs.uhis.mappingkey.HouseHoldRegistration.SHASTHYA_KORMI_ID
import org.medtroniclabs.uhis.mappingkey.HouseHoldRegistration.SHASTHYA_SHEBIKA_ID
import org.medtroniclabs.uhis.model.AssessmentSummaryModel
import org.medtroniclabs.uhis.ui.BaseFragment
import org.medtroniclabs.uhis.ui.assessment.AssessmentCommonUtils
import org.medtroniclabs.uhis.ui.assessment.AssessmentCommonUtils.findValueByKey
import org.medtroniclabs.uhis.ui.assessment.AssessmentCommonUtils.getSpinnerDisplayValue
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.CULTURE_VALUE
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.EYE_TEST_OUTCOME
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.FACILITY_TYPE_UPAZILA
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.NAME
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.REFERRAL_FACILITY_TYPE
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.REFERRED_SITE
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.ReferredPHUSiteID
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.TYPE_OF_GLASS
import org.medtroniclabs.uhis.ui.assessment.referrallogic.utils.ReferralStatus
import org.medtroniclabs.uhis.ui.assessment.viewmodel.AssessmentViewModel
import org.medtroniclabs.uhis.ui.household.viewmodel.HouseRegistrationViewModel

@AndroidEntryPoint
class EyeCareAssessmentSummaryFragment : BaseFragment<FragmentBdNcdSummaryBinding>() {
    private val viewModel: AssessmentViewModel by activityViewModels()
    private val householdRegistrationViewModel: HouseRegistrationViewModel by activityViewModels()

    companion object {
        const val TAG = "EyeCareAssessmentSummaryFragment"

        fun newInstance(): EyeCareAssessmentSummaryFragment = EyeCareAssessmentSummaryFragment()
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
        initView()
        attachObservers()
    }

    private fun initView() {
        viewModel.otherAssessmentDetails[REFERRED_SITE] = SecuredPreference.getOrganizationFhirId()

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
        viewModel.assessmentStringLiveData.value?.let {
            val json = JSONObject(it)
            updateStatusBar(json)
            val items = createNCDSummaryData(json, isTranslationEnabled)
            createSummaryView(items, isTranslationEnabled)
        }
    }

    private fun createSummaryView(
        listSummaryData: MutableList<AssessmentSummaryModel>?,
        isTranslationEnabled: Boolean,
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
                val title = if (isTranslationEnabled) item.cultureValue else item.title
                val displayValue = when (item.id) {
                    SHASTHYA_KORMI_ID -> resolveShasthyaName(item.value, householdRegistrationViewModel.shasthyaKormiListResponse.value?.data)
                    SHASTHYA_SHEBIKA_ID -> resolveShasthyaName(item.value, householdRegistrationViewModel.shasthyaShebikaListResponse.value?.data)
                    else -> null
                } ?: getSpinnerDisplayValue(
                    item.id.toString(),
                    item.value,
                    isTranslationEnabled,
                    viewModel.formLayoutsLiveData.value
                        ?.data
                        ?.formLayout,
                ) ?: item.value
                bindSummaryView(title, displayValue)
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

                if (CommonUtils.isFoOrPo()) {
                    binding.labelPhuReferred.gone()
                    binding.etPhuChange.gone()
                } else {
                    viewModel.nearestFacilityLiveData.value?.data?.let { siteList ->
                        loadPhuSitesList(siteList)
                    }
                    binding.labelPhuReferred.visible()
                    binding.etPhuChange.visible()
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
                binding.labelPhuReferred.gone()
                binding.etPhuChange.gone()
                binding.riskResultLayout.backgroundTintList =
                    ContextCompat.getColorStateList(requireContext(), R.color.green_attention_color)
                binding.riskResultLayout.text = getString(R.string.no_refferral_treatment_required)
            }
        }
    }

    private fun createNCDSummaryData(
        json: JSONObject,
        isTranslationEnabled: Boolean,
    ): MutableList<AssessmentSummaryModel>? =
        viewModel.formLayoutsLiveData.value
            ?.data
            ?.formLayout
            ?.filter { it.isSummary == true }
            ?.mapNotNull { formLayout ->
                val value = getValueFromJson(formLayout, json, isTranslationEnabled)

                value?.let {
                    AssessmentSummaryModel(
                        title = formLayout.titleSummary ?: formLayout.title,
                        id = formLayout.id,
                        cultureValue = formLayout.titleSummaryCulture ?: formLayout.titleCulture,
                        value = it,
                    )
                }
            }?.toMutableList()

    private fun getValueFromJson(
        layout: FormLayout,
        jsonObject: JSONObject,
        isTranslationEnabled: Boolean,
    ): String? {
        val selectedValue = findValueByKey(jsonObject, layout.id)?.toString()

        return if (layout.id == EYE_TEST_OUTCOME || layout.id == TYPE_OF_GLASS) {
            layout.optionsList
                ?.find { (it[ID] as String) == selectedValue }
                ?.let { item ->
                    if (isTranslationEnabled) {
                        item[CULTURE_VALUE] as String
                    } else {
                        item[NAME] as String
                    }
                }
        } else {
            selectedValue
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
        value: String?,
        valueTextColor: Int? = null,
    ) {
        binding.parentLayout.addView(
            AssessmentCommonUtils.addViewSummaryLayout(
                title,
                value,
                valueTextColor,
                requireContext(),
            ),
        )
    }

    fun getCurrentAnsweredStatus(): Boolean = viewModel.otherAssessmentDetails.isNotEmpty()
}
