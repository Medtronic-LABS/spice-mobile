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
import com.mdtlabs.ncd.common.StringConverter
import com.mdtlabs.ncd.custom.GeneralInfoDialog
import com.mdtlabs.ncd.data.model.ScreeningRequestModel
import com.mdtlabs.ncd.databinding.FragmentEnrollmentAssessmentBinding
import com.mdtlabs.ncd.formgeneration.FormGenerator
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.formgeneration.formsupport.CommonUtils
import com.mdtlabs.ncd.formgeneration.formsupport.CommonUtils.calculateCVDRiskFactor
import com.mdtlabs.ncd.formgeneration.listener.FormEventListener
import com.mdtlabs.ncd.formgeneration.model.FormLayout
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseFragment
import com.mdtlabs.ncd.ui.FormResultGenerator
import com.mdtlabs.ncd.ui.enrollment.viewmodel.EnrollmentFormBuilderViewModel
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.PatientDetailViewModel
import timber.log.Timber

class EnrollmentAssessmentFragment : BaseFragment(), FormEventListener {

    lateinit var binding: FragmentEnrollmentAssessmentBinding

    private val viewModel: EnrollmentFormBuilderViewModel by activityViewModels()

    private val patientDetailsViewModel: PatientDetailViewModel by activityViewModels()

    private lateinit var formGenerator: FormGenerator

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val callback = requireActivity().onBackPressedDispatcher.addCallback(this) {
            (activity as EnrollmentFormBuilderActivity).showOnBackPressedAlert()
        }
        callback.isEnabled = true
        viewModel.getRiskEntityList()
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentEnrollmentAssessmentBinding.inflate(inflater, container, false)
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
        viewModel.fetchWorkFlow(DefinedParams.Assessment)
        attachObservers()
    }

    private fun attachObservers() {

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
                    (activity as EnrollmentFormBuilderActivity).replaceFragmentInId<EnrollmentSummaryFragment>()
                }
            }
        }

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
                        patientDetailsViewModel.patientDetailsResponse.value?.data?.let { search ->
                            formGenerator.showHeightWeight(search.height, search.weight)
                        }
                    }
                }
            }
        }

        viewModel.mentalHealthQuestions.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    formGenerator.loadMentalHealthQuestions(resourceState.data)
                }
            }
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

    companion object {
        @JvmStatic
        fun newInstance() =
            EnrollmentAssessmentFragment().apply {
                arguments = Bundle().apply {
                }
            }
    }

    override fun onFormSubmit(resultHashMap: HashMap<String, Any>, serverData: List<FormLayout?>?) {
        val map = HashMap<String, Any>(resultHashMap)
        CommonUtils.processLastMealTime(map)
        CommonUtils.calculateBloodGlucose(map, formGenerator)
        CommonUtils.calculateBMI(map)
        CommonUtils.calculateAverageBloodPressure(requireContext(), map)
        patientDetailsViewModel.patientDetailsResponse.value?.data?.let { searchResponse ->
            CommonUtils.calculateProvisionalDiagnosis(
                map, searchResponse.is_confirm_diagnosis,
                formGenerator.getSystolicAverage(), formGenerator.getDiastolicAverage(),
                formGenerator.getFbsBloodGlucose(), formGenerator.getRbsBloodGlucose()
            )
        }
        formGenerator.setPhQ4Score(CommonUtils.calculatePHQScore(map))
        val enrollmentMap = viewModel.groupedEnrollmentHashMap
        Timber.i("$enrollmentMap")
        val bioMetricMap = enrollmentMap[DefinedParams.Bio_Metrics] as HashMap<String, Any>
        map.putAll(bioMetricMap)
        calculateCVDRiskFactor(map, viewModel.list, formGenerator.getSystolicAverage())

        val result = serverData?.let {
            FormResultGenerator().groupValues(
                context = requireContext(),
                serverData = it,
                map,
                requestFrom = DefinedParams.Enrolment
            )
        }
        result?.second?.let {
            it.putAll(enrollmentMap)
            StringConverter.convertGivenMapToString(it)?.let { str ->
                viewModel.enrollPatient(requireContext(), str)
            }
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
        formGenerator.onValidationCompleted(
            screeningDetails = patientDetailsViewModel.patientDetailsResponse.value?.data,
            isAssessmentRequired = viewModel.assessment_required
        )
        patientDetailsViewModel.patientDetailsResponse.value?.data?.let {
            formGenerator.showHeightWeight(it.height, it.weight)
        }
    }

    override fun loadLocalCache(id: String, localDataCache: Any, selectedParent: String?) {
        if (localDataCache is String) {
            when (localDataCache) {
                DefinedParams.PHQ4, DefinedParams.PHQ9 -> {
                    viewModel.fetchMentalHealthQuestions(id, localDataCache)
                }
                DefinedParams.Fetch_MH_Questions -> {
                    formGenerator.fetchMHQuestions(viewModel.mentalHealthQuestions.value?.data)
                }
            }
        }
    }

    override fun onFormError() {

    }

}