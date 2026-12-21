package org.medtroniclabs.uhis.ui.assessment.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.common.CVDRiskCalculator
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.EntityMapper.getResultSpinnerMapList
import org.medtroniclabs.uhis.data.model.RecommendedDosageListModel
import org.medtroniclabs.uhis.databinding.FragmentAssessmentBinding
import org.medtroniclabs.uhis.formgeneration.FormGenerator
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.formgeneration.listener.FormEventListener
import org.medtroniclabs.uhis.formgeneration.model.FormLayout
import org.medtroniclabs.uhis.formgeneration.ui.FormResultComposer
import org.medtroniclabs.uhis.mappingkey.HouseHoldRegistration.SHASTHYA_KORMI_ID
import org.medtroniclabs.uhis.mappingkey.HouseHoldRegistration.SHASTHYA_SHEBIKA_ID
import org.medtroniclabs.uhis.mappingkey.Screening
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.ui.BaseFragment
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.CATARACT
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.NCD_SERVICE_PROVIDED
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.YES
import org.medtroniclabs.uhis.ui.assessment.referrallogic.ReferralResultGenerator
import org.medtroniclabs.uhis.ui.assessment.utils.AssessmentUtil
import org.medtroniclabs.uhis.ui.assessment.utils.BpBgHighRiskHighlighter
import org.medtroniclabs.uhis.ui.assessment.viewmodel.AssessmentViewModel
import org.medtroniclabs.uhis.ui.household.viewmodel.HouseRegistrationViewModel

@AndroidEntryPoint
class CataractAssessmentFragment() : BaseFragment<FragmentAssessmentBinding>(), FormEventListener {
    private lateinit var formGenerator: FormGenerator
    private lateinit var bpBgHighlighter: BpBgHighRiskHighlighter
    private val viewModel: AssessmentViewModel by activityViewModels()
    private val householdRegistrationViewModel: HouseRegistrationViewModel by activityViewModels()

    companion object {
        const val TAG: String = "CataractAssessmentFragment"

        fun newInstance(): CataractAssessmentFragment = CataractAssessmentFragment()
    }

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ): FragmentAssessmentBinding = FragmentAssessmentBinding.inflate(inflater, container, false)

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        viewModel.eventName = AnalyticsDefinedParams.CATARACT_ASSESSMENT
        initView()
        getFormDataForWorkflow()
        setListeners()
        attachObservers()
    }

    override fun getUserJourney(): String = "${viewModel.eventName} ${AnalyticsDefinedParams.SCREEN}"

    private fun getFormDataForWorkflow() {
        viewModel.getFormData(MenuConstants.CATARACT_MENU_ID)
        viewModel.getNearestHealthFacility()
    }

    private fun initView() {
        replaceFragmentInId<BioDataFragment>(
            binding.bioDataFragmentContainer.id,
            tag = BioDataFragment.TAG,
        )
        formGenerator = FormGenerator(
            requireContext(),
            binding.llForm,
            this,
            binding.scrollView,
            translate = isTranslationEnabled,
        ) { map, id ->
            when (id) {
                Screening.Weight, Screening.Height -> {
                    viewModel.renderBMIValue(requireContext(), formGenerator, map)
                }

                else -> {
                    bpBgHighlighter.onValueChanged(id, map)
                }
            }
        }
        bpBgHighlighter = BpBgHighRiskHighlighter(requireContext(), formGenerator, isTranslationEnabled)
    }

    private fun setListeners() {
        binding.btnSubmit.safeClickListener {
            formGenerator.formSubmitAction(binding.btnSubmit)
        }
    }

    private fun attachObservers() {
        viewModel.formLayoutsLiveData.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showProgress()
                }

                ResourceState.SUCCESS -> {
                    hideProgress()
                    resourceState.data?.let { data ->
                        formGenerator.populateViews(data.formLayout)
                    }
                }

                ResourceState.ERROR -> {
                    hideProgress()
                }
            }
        }

        householdRegistrationViewModel.shasthyaKormiListResponse.observe(viewLifecycleOwner) { resourceState ->
            if (resourceState.state == ResourceState.SUCCESS) {
                resourceState.data?.let { data ->
                    val mapList = getResultSpinnerMapList(data)
                    if (mapList.isNotEmpty()) {
                        formGenerator.spinnerDataInjection(data, mapList)
                    }
                }
            }
        }

        householdRegistrationViewModel.shasthyaShebikaListResponse.observe(viewLifecycleOwner) { resourceState ->
            if (resourceState.state == ResourceState.SUCCESS) {
                resourceState.data?.let { data ->
                    val mapList = getResultSpinnerMapList(data)
                    if (mapList.isNotEmpty()) {
                        formGenerator.spinnerDataInjection(data, mapList)
                    }
                }
            }
        }
    }

    override fun loadLocalCache(
        id: String,
        localDataCache: Any,
        selectedParent: Long?,
    ) {
        if (localDataCache !is String || !CommonUtils.isFoOrPo()) return
        // "Not available" SK/SS option is for FO only (UHIS-3383).
        val notAvailableLabel = if (CommonUtils.isFo()) getString(R.string.not_available) else null
        when (id) {
            SHASTHYA_KORMI_ID -> {
                householdRegistrationViewModel.loadAllShasthyaKormis(notAvailableLabel)
            }

            SHASTHYA_SHEBIKA_ID -> {
                selectedParent?.let {
                    householdRegistrationViewModel.loadShasthyaShebikaForKormiId(it, notAvailableLabel)
                }
            }
        }
    }

    override fun onPopulate(targetId: String) {
    }

    override fun onCheckBoxDialogueClicked(
        id: String,
        formLayout: FormLayout,
        resultMap: Any?,
    ) {
    }

    override fun onInstructionClicked(
        id: String,
        title: String,
        informationList: ArrayList<String>?,
        description: String?,
        dosageListModel: ArrayList<RecommendedDosageListModel>?,
    ) {
    }

    override fun onFormSubmit(
        resultMap: HashMap<String, Any>?,
        serverData: List<FormLayout>?,
    ) {
        resultMap?.let { details ->
            val result = serverData?.let {
                FormResultComposer().groupValues(
                    serverData = it,
                    details,
                    MenuConstants.CATARACT_MENU_ID,
                )
            }

            viewModel.memberDetailsLiveData.value?.data?.let { memberDetail ->
                result?.second?.let { assessmentMap ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        val ncdMap = assessmentMap[CATARACT] as HashMap<String, Any>
                        val bpResult = AssessmentUtil.calculateAverageBloodPressure(ncdMap)
                        val bgResult = AssessmentUtil.addDateAndTimeForGlucose(ncdMap)

                        viewModel.isFollowupVisit = viewModel.getLastServiceHistory(MenuConstants.CATARACT_MENU_ID) != null
                        val referralResult =
                            ReferralResultGenerator().computeReferralResultForBDNCD(
                                ncdMap,
                                bpResult,
                                bgResult,
                                AssessmentUtil.getSymptomsList(ncdMap),
                                viewModel.isFollowupVisit,
                                isNcd360Facility = viewModel.isNCD360Facility(),
                            )

                        val riskModels = viewModel.loadRiskClassificationModels()
                        CVDRiskCalculator.calculateCVDRiskFactor(
                            ncdMap,
                            riskModels,
                            memberDetail.dateOfBirth,
                            memberDetail.gender,
                        )
                        viewModel.setAnalyticsData(
                            eventName = "${viewModel.eventName} ${AnalyticsDefinedParams.SUBMIT_BUTTON_TRIGGERED}",
                            isCompleted = true,
                        )
                        viewModel.saveAssessment(serverData, assessmentMap, referralResult, viewModel.menuId)
                    }
                }
            }
        }
    }

    fun getCurrentAnsweredStatus(): Boolean = formGenerator.getResultMap().isNotEmpty()

    override fun onRenderingComplete() {
        viewLifecycleOwner.lifecycleScope.launch {
            // Cataract submit never uses the NCD risk algorithm, so useNcdRiskAlgorithm stays false;
            // a follow-up visit only switches glucose to the follow-up thresholds, as on submit.
            bpBgHighlighter.isFollowUpVisit = viewModel.getLastServiceHistory(MenuConstants.CATARACT_MENU_ID) != null
            prefillHeightAndWeightFromObservations()
        }
    }

    override fun onUpdateInstruction(
        id: String,
        selectedId: Any?,
    ) {
        if (id == NCD_SERVICE_PROVIDED && YES.equals(selectedId?.toString(), true)) {
            viewLifecycleOwner.lifecycleScope.launch {
                prefillHeightAndWeightFromObservations()
            }
        }
    }

    private suspend fun prefillHeightAndWeightFromObservations() {
        val (height, weight) = viewModel.getLatestHeightWeightFromServiceHistory() ?: return
        AssessmentUtil.prefillHeightAndWeight(
            formGenerator,
            height,
            weight,
            isHeightReadOnly = height != null,
        )
        viewModel.renderBMIValue(requireContext(), formGenerator, formGenerator.getResultMap())
    }

    override fun onInformationHandling(
        id: String,
        noOfDays: Int,
        enteredDays: Int?,
        resultMap: HashMap<String, Any>?,
    ) {
    }

    override fun onAgeCheckForPregnancy() {
    }

    override fun handleMandatoryCondition(formLayout: FormLayout?) {
    }

    override fun onAgeUpdateListener(
        age: Int,
        serverData: List<FormLayout>?,
        resultHashMap: HashMap<String, Any>,
    ) {
    }

    override fun onQRScanRequested() {
    }
}
