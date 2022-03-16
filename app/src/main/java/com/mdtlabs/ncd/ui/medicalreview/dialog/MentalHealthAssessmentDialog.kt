package com.mdtlabs.ncd.ui.medicalreview.dialog

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.FragmentDialogMentalHealthAssessmentBinding
import com.mdtlabs.ncd.formgeneration.FormGenerator
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.formgeneration.definedproperties.ViewType
import com.mdtlabs.ncd.formgeneration.listener.FormEventListener
import com.mdtlabs.ncd.formgeneration.model.FormLayout
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.assessment.AssessmentViewModel

class MentalHealthAssessmentDialog(private val assessmentType: String) : DialogFragment(),
    View.OnClickListener, FormEventListener {

    private lateinit var mentalHealthAssessmentBinding: FragmentDialogMentalHealthAssessmentBinding

    private val viewModel: AssessmentViewModel by activityViewModels()

    private lateinit var formGenerator: FormGenerator

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isCancelable = false
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        mentalHealthAssessmentBinding =
            FragmentDialogMentalHealthAssessmentBinding.inflate(inflater, container, false)

        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        return mentalHealthAssessmentBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initializeView()
        initializeFormGenerator()
        setObserver()
    }

    private fun initializeView() {
        mentalHealthAssessmentBinding.btnClose.setOnClickListener(this)
        mentalHealthAssessmentBinding.labelHeader.text = "$assessmentType Assessment"
    }

    private fun initializeFormGenerator() {
        formGenerator =
            FormGenerator(
                requireContext(),
                mentalHealthAssessmentBinding.llAssessments,
                resultLauncher,
                this,
                mentalHealthAssessmentBinding.nslAssessments
            )
        populateViews()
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

    private fun setObserver() {
        viewModel.mentalHealthQuestions.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                }
                ResourceState.ERROR -> {
                }
                ResourceState.SUCCESS -> {
                    formGenerator.loadMentalHealthQuestions(resourceState.data)
                }
            }
        }
    }

    private fun populateViews() {
        val lists = ArrayList<FormLayout>()

        lists.add(
            FormLayout(
                ViewType.VIEW_TYPE_FORM_TEXTLABEL,
                id = DefinedParams.Health_Text,
                title = getString(R.string.mental_health_title),
                visibility = DefinedParams.VISIBLE,
                optionsList = ArrayList()
            )
        )

        lists.add(
            FormLayout(
                ViewType.VIEW_TYPE_METAL_HEALTH,
                id = getAssessmentId(),
                title = getString(R.string.mental_health),
                visibility = DefinedParams.VISIBLE,
                isMandatory = true,
                optionsList = ArrayList(),
                localDataCache = assessmentType
            )
        )

        lists.add(
            FormLayout(
                ViewType.VIEW_TYPE_FORM_BUTTON,
                id = DefinedParams.btnSubmit,
                title = getString(R.string.fp_submit),
                visibility = DefinedParams.VISIBLE,
                optionsList = ArrayList(),
                action = DefinedParams.ACTION_FORM_SUBMISSION
            )
        )

        formGenerator.populateViews(lists)
    }

    private fun getAssessmentId(): String {
        var assessmentId = ""
        when (assessmentType) {
            DefinedParams.PHQ4 -> assessmentId = DefinedParams.PHQ4_Mental_Health
            DefinedParams.PHQ9 -> assessmentId = DefinedParams.PHQ9_Mental_Health
        }
        return assessmentId
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.btnClose -> {
                this.dismiss()
            }
        }
    }

    override fun onFormSubmit(resultHashMap: HashMap<String, Any>, serverData: List<FormLayout?>?) {
        //response
    }

    override fun fieldAction(id: String, value: Any) {
    }

    override fun onBPInstructionClicked(informationList: ArrayList<String>) {
    }

    override fun onRenderingComplete() {
    }

    override fun loadLocalCache(id: String, localDataCache: Any, selectedParent: String?) {
        if (localDataCache is String) {
            when (localDataCache) {
                DefinedParams.PHQ4, DefinedParams.PHQ9 -> {
                    viewModel.fetchMentalHealthQuestions(id, localDataCache)
                }
            }
        }
    }

    override fun onFormError() {
    }
}

/*
MentalHealthAssessmentDialog(DefinedParams.PHQ4).show(
                    parentFragmentManager,
                    MentalHealthAssessmentDialog::class.java.name.toString()
                )
 */