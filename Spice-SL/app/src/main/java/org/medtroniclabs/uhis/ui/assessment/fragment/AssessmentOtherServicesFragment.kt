package org.medtroniclabs.uhis.ui.assessment.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import dagger.hilt.android.AndroidEntryPoint
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.databinding.FragmentAssessmentBinding
import org.medtroniclabs.uhis.formgeneration.FormGenerator
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.formgeneration.listener.FormEventListener
import org.medtroniclabs.uhis.formgeneration.model.FormLayout
import org.medtroniclabs.uhis.formgeneration.ui.FormResultComposer
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.ui.BaseFragment
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.assessment.OtherServices
import org.medtroniclabs.uhis.ui.assessment.referrallogic.OtherServicesReferralEvaluator
import org.medtroniclabs.uhis.ui.assessment.viewmodel.AssessmentViewModel

@AndroidEntryPoint
class AssessmentOtherServicesFragment : BaseFragment<FragmentAssessmentBinding>(), FormEventListener, View.OnClickListener {
    private lateinit var formGenerator: FormGenerator
    private val viewModel: AssessmentViewModel by activityViewModels()

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ): FragmentAssessmentBinding = FragmentAssessmentBinding.inflate(inflater, container, false)

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        viewModel.eventName = AnalyticsDefinedParams.OTHER_SERVICES
        initView()
        getFormDataForWorkflow()
        setListeners()
        attachObservers()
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
        )
    }

    private fun getFormDataForWorkflow() {
        viewModel.getFormData(MenuConstants.OTHER_SERVICES)
    }

    override fun getUserJourney(): String = "${viewModel.eventName} ${AnalyticsDefinedParams.SCREEN}"

    private fun setListeners() {
        binding.btnSubmit.safeClickListener(this)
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
    }

    override fun onFormSubmit(
        resultMap: HashMap<String, Any>?,
        serverData: List<FormLayout>?,
    ) {
        resultMap?.let { details ->
            val referralResult =
                OtherServicesReferralEvaluator().evaluate(
                    details,
                    requireContext(),
                )
            viewModel.otherAssessmentDetails[OtherServices.MATCHED_LOGIC_IDS] =
                referralResult.matchedLogicIds
            viewModel.otherAssessmentDetails[OtherServices.FACILITY_OPTIONS] =
                referralResult.facilityOptions
            viewModel.otherAssessmentDetails[OtherServices.SK_FACING_MESSAGE] =
                referralResult.skFacingMessage
            viewModel.otherAssessmentDetails[OtherServices.SERVICE_HISTORY_REASON] =
                referralResult.serviceHistoryReason

            val referralPair =
                Pair(referralResult.referralStatus, referralResult.referralReasons)

            val result =
                serverData?.let {
                    FormResultComposer().groupValues(
                        serverData = it,
                        details,
                        MenuConstants.OTHER_SERVICES.lowercase(),
                    )
                }

            result?.second?.let {
                viewModel.setAnalyticsData(
                    eventName = "${viewModel.eventName} ${AnalyticsDefinedParams.SUBMIT_BUTTON_TRIGGERED}",
                    isCompleted = true,
                )
                viewModel.saveAssessment(serverData, it, referralPair, viewModel.menuId)
            }
        }
    }

    override fun loadLocalCache(
        id: String,
        localDataCache: Any,
        selectedParent: Long?,
    ) {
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
        dosageListModel: ArrayList<org.medtroniclabs.uhis.data.model.RecommendedDosageListModel>?,
    ) {
    }

    override fun onRenderingComplete() {
    }

    override fun onUpdateInstruction(
        id: String,
        selectedId: Any?,
    ) {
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

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.btnSubmit -> {
                withLocationCheck({
                    viewModel.fetchCurrentLocation(requireContext())
                    formGenerator.formSubmitAction(view)
                })
            }
        }
    }

    fun getCurrentAnsweredStatus(): Boolean = formGenerator.getResultMap().isNotEmpty()

    companion object {
        const val TAG = "AssessmentOtherServicesFragment"
    }
}
