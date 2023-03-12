package com.medtroniclabs.spice.ui.patientedit.fragment

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.activityViewModels
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.databinding.FragmentPatientEditBinding
import com.medtroniclabs.spice.formgeneration.FormGenerator
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.definedproperties.ViewType
import com.medtroniclabs.spice.formgeneration.listener.FormEventListener
import com.medtroniclabs.spice.formgeneration.model.FormLayout
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.BaseFragment
import com.medtroniclabs.spice.ui.UIConstants
import com.medtroniclabs.spice.ui.medicalreview.dialog.GeneralSuccessDialog
import com.medtroniclabs.spice.ui.patientedit.PatientEditActivity
import com.medtroniclabs.spice.ui.patientedit.viewmodel.PatientEditViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class PatientEditFragment : BaseFragment(), FormEventListener, View.OnClickListener {

    lateinit var binding: FragmentPatientEditBinding

    private val viewModel: PatientEditViewModel by activityViewModels()

    private lateinit var formGenerator: FormGenerator

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentPatientEditBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeFormBuilder()
        attachObserver()
        setListener()
    }

    private fun setListener() {
        binding.actionButton.safeClickListener(this)
    }

    private fun initializeFormBuilder() {
        formGenerator = FormGenerator(
            requireContext(),
            binding.llForm,
            resultLauncher,
            this,
            binding.scrollView,
            SecuredPreference.getIsTranslationEnabled()
        )
        viewModel.fetchWorkFlow(UIConstants.enrollmentUniqueID)
    }

    private fun attachObserver() {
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
                    formList?.let { list ->
                        val data = list.filter { it.viewType != ViewType.VIEW_TYPE_FORM_CARD_FAMILY && it.isEditable }
                        binding.actionButton.visibility = View.VISIBLE
                        binding.actionButton.isEnabled = data.isNotEmpty()
                        formGenerator.populateEditableViews(list)
                        viewModel.patientID?.let { detail ->
                            viewModel.getPatientBasicDetail(detail)
                        }
                    }
                }
            }
        }
        viewModel.patientDetailMap.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    formGenerator.onValidationCompleted(
                        screeningDetails = resourceState.data,
                        isAssessmentRequired = false
                    )
                }
            }
        }

        viewModel.updatePatientMap.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                    resourceState.message?.let {
                        (activity as BaseActivity).showErrorDialogue(
                            getString(R.string.error),
                            it,
                            isNegativeButtonNeed = false
                        ) {}
                    }
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    showSuccessDialog()
                }
            }
        }
    }

    private fun showSuccessDialog(){
        GeneralSuccessDialog.newInstance(
            requireContext(),
            getString(R.string.patient_details),
            getString(R.string.patient_detail_updated_successfully),
            needHomeNav = false,
            callback = {
                if (it){
                    if (viewModel.fromMedicalReview && activity is PatientEditActivity){
                        activity?.finish()
                    }else{
                        (activity as BaseActivity).redirectToHome()
                    }
                }
            }).show(childFragmentManager, GeneralSuccessDialog.TAG)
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

    override fun onFormSubmit(resultHashMap: HashMap<String, Any>, serverData: List<FormLayout?>?) {
        viewModel.patient_tracker_id?.let { patientTrackerId ->
            val map = HashMap<String,Any>()
            map.putAll(resultHashMap)
            viewModel.patientID?.let { patientId ->
                map[DefinedParams.ID] = patientId
            }
            map[DefinedParams.PatientTrackId] = patientTrackerId
            viewModel.updatePatientDetail(requireContext(),map)
        }
    }

    override fun onBPInstructionClicked(
        title: String,
        informationList: ArrayList<String>,
        description: String?
    ) {
        /**
         * this method is not used
         */
    }

    override fun onRenderingComplete() {
        /**
         * this method is not used
         */
    }

    override fun loadLocalCache(id: String, localDataCache: Any, selectedParent: Long?) {
        /**
         * this method is not used
         */
    }

    override fun onFormError() {
        /**
         * this method is not used
         */
    }

    override fun onJsonMismatchError() {
        /**
         * this method is not used
         */
    }

    override fun onClick(view: View) {
        when (view.id) {
            binding.actionButton.id -> {
                formGenerator.formSubmitAction(view)
            }
        }
    }
    companion object {
        const val TAG = "PatientEditFragment"
    }
}