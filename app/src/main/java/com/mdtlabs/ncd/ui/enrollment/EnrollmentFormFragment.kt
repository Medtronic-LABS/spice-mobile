package com.mdtlabs.ncd.ui.enrollment

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.activityViewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.appextensions.setSuccess
import com.mdtlabs.ncd.custom.GeneralInfoDialog
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.ScreeningRequestModel
import com.mdtlabs.ncd.databinding.FragmentEnrollmentFormBinding
import com.mdtlabs.ncd.formgeneration.FormGenerator
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.formgeneration.listener.FormEventListener
import com.mdtlabs.ncd.formgeneration.model.FormLayout
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseFragment
import com.mdtlabs.ncd.ui.FormResultGenerator
import com.mdtlabs.ncd.ui.enrollment.viewmodel.EnrollmentFormBuilderViewModel
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.PatientDetailViewModel
import timber.log.Timber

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
        viewModel.fetchWorkFlow(DefinedParams.Enrolment)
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
                        formGenerator.initialPopulateView(it)
                        patientDetailsViewModel.patientId?.let { patientId ->
                            if (patientId.isNotEmpty()) {
                                patientDetailsViewModel.getPatientDetails(true)
                            }
                        }
                    }
                }
            }
        }
        patientDetailsViewModel.patientDetailsResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let { responseData ->
                        viewModel.assessment_required = responseData.assessment_required ?: true
                        viewModel.patient_track_id = responseData.patient_track_id
                    }
                    formGenerator.onValidationCompleted(
                        screeningDetails = resourceState.data,
                        isAssessmentRequired = viewModel.assessment_required
                    )
                }
                ResourceState.ERROR -> {
                    hideLoading()
                    resourceState.message?.let {
                        Toast.makeText(
                            requireContext(),
                            it,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
        viewModel.screeningDetailsLiveData.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                    resourceState.message?.let {
                        Toast.makeText(
                            requireContext(),
                            it,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let { responseData ->
                        viewModel.assessment_required = responseData.assessment_required ?: true
                        viewModel.patient_track_id = responseData.patient_track_id
                    }
                    //formGenerator.onValidationCompleted(screeningDetails = resourceState.data, isAssessmentRequired = viewModel.assessment_required)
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
                        Toast.makeText(
                            requireContext(),
                            it,
                            Toast.LENGTH_SHORT
                        ).show()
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
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                    Toast.makeText(requireContext(), "Some error occurred", Toast.LENGTH_SHORT)
                        .show()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let {
                        formGenerator.setSpinnerData(it)
                    }
                }
            }
        }

        viewModel.programListResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let {
                        formGenerator.setSpinnerData(it)
                    }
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
            Timber.i("Site name = ${it.name} & id ${it.id}")
            map.put(DefinedParams.Site, it.id)
        }
        viewModel.patient_track_id?.let {
            map[DefinedParams.Patient_Track_Id] = it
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
            val model = ScreeningRequestModel(national_id = (value as String))
            viewModel.getScreeningDetails(requireContext(), model)
        }
    }

    override fun onBPInstructionClicked(informationList: ArrayList<String>) {
        GeneralInfoDialog.newInstance(
            getString(R.string.bp_check_instructions_line_breaking),
            getString(R.string.bp_measure),
            informationList
        ).show(childFragmentManager, GeneralInfoDialog.TAG)
    }

    override fun onRenderingComplete() {
        formGenerator.hideFormSubmitButton(DefinedParams.btnSubmit)
    }

    override fun loadLocalCache(id: String, localDataCache: Any, selectedParent: String?) {
        if (localDataCache is String) {
            viewModel.loadDataCacheByType(id, localDataCache, selectedParent)
        }
    }

    override fun onFormError() {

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