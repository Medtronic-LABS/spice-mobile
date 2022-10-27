package com.medtroniclabs.spice.ui.enrollment

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.activityViewModels
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.setSuccess
import com.medtroniclabs.spice.custom.GeneralInfoDialog
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.ScreeningDetail
import com.medtroniclabs.spice.data.model.ScreeningRequestModel
import com.medtroniclabs.spice.databinding.FragmentEnrollmentFormBinding
import com.medtroniclabs.spice.formgeneration.FormGenerator
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.listener.FormEventListener
import com.medtroniclabs.spice.formgeneration.model.FormLayout
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.BaseFragment
import com.medtroniclabs.spice.ui.FormResultGenerator
import com.medtroniclabs.spice.ui.enrollment.viewmodel.EnrollmentFormBuilderViewModel
import com.medtroniclabs.spice.ui.landing.LandingActivity
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.PatientDetailViewModel

class EnrollmentFormFragment : BaseFragment(), FormEventListener {

    private lateinit var binding: FragmentEnrollmentFormBinding
    private val viewModel: EnrollmentFormBuilderViewModel by activityViewModels()
    private val patientDetailsViewModel: PatientDetailViewModel by activityViewModels()
    private lateinit var formGenerator: FormGenerator

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val callback = requireActivity().onBackPressedDispatcher.addCallback(this) {
            (activity as EnrollmentFormBuilderActivity).showOnBackPressedAlert()
        }

        callback.isEnabled = true
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentEnrollmentFormBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeFormGenerator()
    }

    private fun initializeFormGenerator() {
        formGenerator =
            FormGenerator(
                requireActivity(),
                binding.llForm,
                resultLauncher,
                this,
                binding.scrollView
            )
        viewModel.fetchWorkFlow(DefinedParams.Enrolment,DefinedParams.Workflow)
        attachObservers()
    }

    private fun attachObservers() {
        viewModel.formResponseLiveData.observe(viewLifecycleOwner) { resourceState ->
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
                    formList?.let {
                        formGenerator.populateViews(it)
                        if (viewModel.isFromDirectEnrollment) {
                            viewModel.assessment_required = true
                            viewModel.patient_track_id = null
                            formGenerator.changeButtonTitle(viewModel.assessment_required)
                        } else {
                            patientDetailsViewModel.patientId?.let { patientId ->
                                if (patientId.isNotEmpty()) {
                                    viewModel.screeningId?.let { screeningID ->
                                        val request = ScreeningDetail(patientId, screeningID, true)
                                        patientDetailsViewModel.getScreeningDetails(
                                            request
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        viewModel.formResponseListLiveData.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    val formList = resourceState.data
                    formList?.let {
                        formGenerator.combineAccountWorkflows(it,DefinedParams.Enrolment)
                        if (viewModel.isFromDirectEnrollment) {
                            viewModel.assessment_required = true
                            viewModel.patient_track_id = null
                            formGenerator.changeButtonTitle(viewModel.assessment_required)
                        } else {
                            patientDetailsViewModel.patientId?.let { patientId ->
                                if (patientId.isNotEmpty()) {
                                    viewModel.screeningId?.let { screeningID ->
                                        val request = ScreeningDetail(patientId, screeningID, true)
                                        patientDetailsViewModel.getScreeningDetails(
                                            request
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        patientDetailsViewModel.screeningDetailResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let { responseData ->
                        if (responseData.containsKey(DefinedParams.assessment_required)) {
                            viewModel.assessment_required =
                                responseData[DefinedParams.assessment_required] as Boolean
                        }
                        if (responseData.containsKey(DefinedParams.Patient_Track_Id)) {
                            viewModel.patient_track_id =
                                responseData[DefinedParams.Patient_Track_Id] as String
                        }
                    }
                    formGenerator.onValidationCompleted(
                        screeningDetails = resourceState.data,
                        isAssessmentRequired = viewModel.assessment_required
                    )
                }
                ResourceState.ERROR -> {
                    hideLoading()
                    resourceState.message?.let {
                        (activity as BaseActivity).showErrorDialogue(getString(R.string.error),it, false) { ok ->
                            if (ok) {
                                (activity as BaseActivity).startAsNewActivity(
                                    Intent(
                                        context,
                                        LandingActivity::class.java
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        viewModel.enrollPatientLiveData.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                    resourceState.message?.let {
                        (activity as BaseActivity).showErrorDialogue(getString(R.string.error),it, false, {})
                    }
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    (activity as EnrollmentFormBuilderActivity).replaceFragmentInId<EnrollmentAssessmentFragment>()
                }
            }
        }

        viewModel.localDataCacheResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.SUCCESS -> {
                    resourceState.data?.let {
                        formGenerator.setSpinnerData(it)
                    }
                }
                else -> {
                    //Invoked if response state is not success
                }
            }
        }

        viewModel.programListResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.SUCCESS -> {
                    resourceState.data?.let {
                        formGenerator.setSpinnerData(it)
                    }
                }
                else -> {
                    //Invoked if response state is not success
                }
            }
        }
    }

    companion object {
        @JvmStatic
        fun newInstance() =
            EnrollmentFormFragment().apply {
            }
    }

    override fun onFormSubmit(resultHashMap: HashMap<String, Any>, serverData: List<FormLayout?>?) {
        val map = HashMap<String, Any>(resultHashMap)
        SecuredPreference.getSelectedSiteEntity()?.let {
            map.put(DefinedParams.Site, it.id)
        }
        map[DefinedParams.Initial] = viewModel.patientInitial
        val result = serverData?.let {
            FormResultGenerator().groupValues(
                context = requireContext(),
                serverData = it,
                map
            )
        }
        result?.second?.let {
            viewModel.groupedEnrollmentHashMap = it
        }
        viewModel.formResponseLiveData.setSuccess(data = null)
        result?.first?.let {
            if (viewModel.assessment_required) {
                hideLoading()
                (activity as EnrollmentFormBuilderActivity).replaceFragmentInId<EnrollmentAssessmentFragment>()
            } else
                viewModel.enrollPatient(requireContext(), it)
        }
    }

    override fun fieldAction(id: String, value: Any) {
        if (id.equals(DefinedParams.National_Id, ignoreCase = true)) {
            val model = ScreeningRequestModel(nationalId = (value as String))
            viewModel.getScreeningDetails(requireContext(), model)
        }
    }

    override fun onBPInstructionClicked(
        title: String,
        informationList: ArrayList<String>,
        description: String?
    ) {
        GeneralInfoDialog.newInstance(
            title,
            description,
            informationList
        ).show(childFragmentManager, GeneralInfoDialog.TAG)
    }

    override fun onRenderingComplete() {
        if (viewModel.isFromDirectEnrollment) {
            formGenerator.showFormSubmitButton(DefinedParams.btnSubmit)
        } else {
            formGenerator.hideFormSubmitButton(DefinedParams.btnSubmit)
        }
    }

    override fun loadLocalCache(id: String, localDataCache: Any, selectedParent: String?) {
        if (localDataCache is String) {
            viewModel.loadDataCacheByType(id, localDataCache, selectedParent)
        }
    }

    override fun onFormError() {
        /**
         * this method is not used
         */
    }

    override fun onJsonMismatchError() {
        showAlertWith(
            message = getString(R.string.check_form_attribute),
            isNegativeButtonNeed = false,
            positiveButtonName = getString(
                R.string.ok
            )
        ) {

        }
    }

    private var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val data: Intent? = result.data
                data?.let { resultIntent ->
                    formGenerator.onSpinnerActivityResult(resultIntent)
                }
            }
        }
}