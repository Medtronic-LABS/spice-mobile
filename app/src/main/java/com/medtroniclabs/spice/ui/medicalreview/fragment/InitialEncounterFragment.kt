package com.medtroniclabs.spice.ui.medicalreview.fragment

import android.graphics.Point
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewParent
import android.widget.AdapterView
import android.widget.TextView
import androidx.core.widget.NestedScrollView
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.*
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.markMandatory
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.CustomSpinnerAdapter
import com.medtroniclabs.spice.common.MedicalReviewConstant
import com.medtroniclabs.spice.common.MedicalReviewConstant.DefaultID
import com.medtroniclabs.spice.common.MedicalReviewConstant.DefaultIDLabel
import com.medtroniclabs.spice.common.MedicalReviewConstant.DiabetesGestational
import com.medtroniclabs.spice.common.MedicalReviewConstant.DiabetesPoorControlled
import com.medtroniclabs.spice.common.MedicalReviewConstant.DiabetesPreDiabetic
import com.medtroniclabs.spice.common.MedicalReviewConstant.DiabetesWellControlled
import com.medtroniclabs.spice.common.MedicalReviewConstant.Yes_Currently
import com.medtroniclabs.spice.common.MedicalReviewConstant.Yes_Past
import com.medtroniclabs.spice.common.MedicalReviewConstant.otherTypeText
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.*
import com.medtroniclabs.spice.databinding.ChildViewLifeStyleBinding
import com.medtroniclabs.spice.databinding.FragmentInitialEncounterBinding
import com.medtroniclabs.spice.databinding.LayoutLifeStyleBinding
import com.medtroniclabs.spice.db.tables.*
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.TagListCustomView
import com.medtroniclabs.spice.ui.medicalreview.LifeStyleCustomView
import com.medtroniclabs.spice.ui.medicalreview.MedicalReviewBaseActivity
import com.medtroniclabs.spice.ui.medicalreview.PregnancySubmitListener
import com.medtroniclabs.spice.ui.medicalreview.dialog.MentalHealthAssessmentDialog
import com.medtroniclabs.spice.ui.medicalreview.dialog.PregnantDetailsDialogFragment
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.MedicalReviewBaseViewModel
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.PatientDetailViewModel
import java.util.*
import kotlin.collections.ArrayList

class InitialEncounterFragment : Fragment(), View.OnClickListener, PregnancySubmitListener {

    lateinit var binding: FragmentInitialEncounterBinding

    private lateinit var comorbidityTagListCustomView: TagListCustomView
    private lateinit var complicationTagListCustomView: TagListCustomView
    private lateinit var currentMedicationTagListCustomView: TagListCustomView

    private val viewModel: MedicalReviewBaseViewModel by activityViewModels()
    private val patientViewModel: PatientDetailViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentInitialEncounterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeView()
        setListeners()
        getDataList()
        attachObserver()
    }

    private fun setListeners() {
        binding.btnStartGAD7Assessment.safeClickListener(this)
        binding.btnStartPHQ9Assessment.safeClickListener(this)
        binding.btnStartPhq4Assessment.safeClickListener(this)
        binding.btnEditPregnancy.safeClickListener(this)
        binding.cardMentalHealthHolder.visibility =
            if (SecuredPreference.isPHQ4Enabled()) View.VISIBLE else View.GONE
    }

    private fun attachObserver() {

        patientViewModel.patientDetailsResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {

                }
                ResourceState.ERROR -> {

                }
                ResourceState.SUCCESS -> {
                    loadPatientInformation(resourceState.data)
                }
            }
        }

        patientViewModel.isMentalHealthUpdated.observe(viewLifecycleOwner) { isMentalHealthEdit ->
            patientViewModel.getPatientDetails(false)
        }

        viewModel.currentMedicationResponse.observe(viewLifecycleOwner) { list ->
            list?.let {
                loadCurrentMedicationList(list)
            }
        }

        viewModel.comorbidityListResponse.observe(viewLifecycleOwner) { list ->
            list?.let {
                loadComorbidityList(it)
            }
        }

        viewModel.complicationListResponse.observe(viewLifecycleOwner) { list ->
            list?.let {
                loadComplicationList(it)
            }
        }

        viewModel.lifeStyleListResponse.observe(viewLifecycleOwner) { list ->
            getLifeStyleUIModel(list).let { UIList ->
                viewModel.lifeStyleListUIModel = UIList
                loadLifeStyle(UIList)
            }
        }

        viewModel.validateValues.observe(viewLifecycleOwner) { statusCode ->
            if (statusCode == 1) {
                if (validateValues()) {
                    if (viewModel.medicalReviewEditModel.patient_track_id.isNullOrBlank()) {
                        (context as BaseActivity).showAlertWith(
                            getString(R.string.pull_down_refresh_message),
                            getString(R.string.refresh),
                            false
                        ) {
                            if (activity is MedicalReviewBaseActivity) {
                                (activity as MedicalReviewBaseActivity).swipeRefresh(true)
                            }
                        }
                    } else {
                        updateCommorbiditiesList()
                        updateCurrentMedicationsList()
                        updateComplications()
                        viewModel.medicalReviewEditModel.initial_medical_review =
                            viewModel.initialEncounterRequest
                        (activity as MedicalReviewBaseActivity).replaceFragmentInId<FirstContinuousMedicalReviewFragment>(
                            R.id.fragmentContainer,
                            backStack = FirstContinuousMedicalReviewFragment.TAG
                        )
                    }
                } else {
                    viewModel.validateValues.value = 0
                }
            }
        }
    }

    private fun updateCommorbiditiesList() {
        val selectedList = comorbidityTagListCustomView.getSelectedTags()
        val updatedList = ArrayList<InitialComorbidities>()
        viewModel.initialEncounterRequest.comorbidities?.forEach { commorbidity ->
            selectedList.find { it is ComorbidityEntity && it._id == commorbidity.comorbidity_id }
                ?.let {
                    updatedList.add(commorbidity)
                }
        }
        viewModel.initialEncounterRequest.comorbidities = updatedList
    }

    private fun updateComplications() {
        val selectedList = complicationTagListCustomView.getSelectedTags()
        val updateList = ArrayList<InitialComplications>()
        viewModel.initialEncounterRequest.complications?.forEach { complications ->
            selectedList.find {
                it is ComplicationEntity && it._id == complications.complication_id
            }
                ?.let {
                    updateList.add(complications)
                }
        }
        viewModel.initialEncounterRequest.complications = updateList
    }

    private fun updateCurrentMedicationsList() {
        val selectedList = currentMedicationTagListCustomView.getSelectedTags()
        val updateList = ArrayList<CurrentMedicationRequest>()
        viewModel.initialEncounterRequest.current_medication_details?.medications?.forEach { currentMedication ->
            selectedList.find { it is CurrentMedicationEntity && it._id == currentMedication.currentmedication_id }
                ?.let {
                    updateList.add(currentMedication)
                }
        }
        viewModel.initialEncounterRequest.current_medication_details?.medications = updateList
    }

    private fun getLifeStyleUIModel(list: List<LifestyleEntity>?): List<LifeStyleUIModel> {
        val lifeStyle = ArrayList<LifeStyleUIModel>()
        list?.forEach { model ->
            lifeStyle.add(
                LifeStyleUIModel(
                    model._id,
                    model.display_order,
                    model.lifestyle,
                    getAnswerLifeStyle(model.lifestyle_answer),
                    model.lifestyle_type
                )
            )
        }
        return lifeStyle
    }

    private fun getAnswerLifeStyle(lifestyleAnswer: ArrayList<LifeStyleAnswer>): ArrayList<LifeStyleAnswerUIModel> {
        val lifeStyleUIAnswer = ArrayList<LifeStyleAnswerUIModel>()
        lifestyleAnswer.forEach {
            lifeStyleUIAnswer.add(
                LifeStyleAnswerUIModel(
                    name = it.name,
                    is_answer_dependent = it.is_answer_dependent
                )
            )
        }
        return lifeStyleUIAnswer
    }

    private fun  loadCurrentMedicationList(list: List<Any>) {
        binding.etOtherCurrentMedication.visibility = View.GONE
        var selectedMedicines: List<String>? = null
        viewModel.initialEncounterRequest.current_medication_details?.medications?.let { medications ->
            selectedMedicines = medications.map { it.name }.toList()
            medications.find { it.name.startsWith(otherTypeText, true) }?.let {
                binding.etOtherCurrentMedication.setText(it.other_complication)
            }
        }
        currentMedicationTagListCustomView.addChipItemList(list, selectedMedicines)
    }

    private fun loadLifeStyle(list: List<LifeStyleUIModel>?) {
        binding.llLifeStyleParentHolder.removeAllViews()
        list?.forEach { style ->
            val lifeStyleBinding = LayoutLifeStyleBinding.inflate(LayoutInflater.from(context))
            lifeStyleBinding.tvTitle.text = style.lifestyle
            lifeStyleBinding.tvTitle.markMandatory()
            val selectedItem =
                viewModel.medicalReviewEditModel.initial_medical_review?.lifestyle?.find { it.lifestyle_id == style._id }
            selectedItem?.let { style.lifestyle_answer.find { it.name == selectedItem.lifestyle_answer } }
                ?.apply {
                    isSelected = true
                    comments = selectedItem.comments
                }
            val answerView = getAnswersView(style) { model, answerModel ->
                loadDependant(model, lifeStyleBinding, list, answerModel)
            }
            lifeStyleBinding.llLifeStyleHolder.addView(answerView)
            binding.llLifeStyleParentHolder.addView(lifeStyleBinding.root)
        }
    }

    private fun loadDependant(
        model: LifeStyleUIModel,
        lifeStyleBinding: LayoutLifeStyleBinding,
        list: List<LifeStyleUIModel>,
        answerModel: LifeStyleAnswerUIModel
    ) {
        if (answerModel.is_answer_dependent) {
            lifeStyleBinding.llDependentHolder.visibility = View.VISIBLE
            lifeStyleBinding.llDependentHolder.removeAllViews()
            lifeStyleBinding.llDependentHolder.addView(getDependView(model, answerModel, list))
        } else {
            lifeStyleBinding.llDependentHolder.visibility = View.GONE
        }
    }

    private fun getDependView(
        model: LifeStyleUIModel,
        answerModel: LifeStyleAnswerUIModel,
        list: List<LifeStyleUIModel>
    ): View {
        val binding = ChildViewLifeStyleBinding.inflate(LayoutInflater.from(context))
        when (model.lifestyle_type) {
            DefinedParams.LIFE_STYLE_SMOKE -> {
                when (answerModel.name) {
                    Yes_Currently -> {
                        binding.tvChildTitle.text = getString(R.string.tobacoo_question_child_one)
                    }
                    Yes_Past -> {
                        binding.tvChildTitle.text =
                            getString(R.string.tobacoo_question_child_one_smoke)
                    }
                    else -> {
                        binding.tvChildTitle.text = getString(R.string.tobacoo_question_comment)
                    }
                }
            }
            DefinedParams.LIFE_STYLE_ALCOHOL -> {
                when (answerModel.name) {
                    Yes_Currently -> {
                        binding.tvChildTitle.text = getString(R.string.drinks_per_week)
                    }
                    Yes_Past -> {
                        binding.tvChildTitle.text =
                            getString(R.string.tobacoo_question_child_one_smoke)
                    }
                    else -> {
                        binding.tvChildTitle.text = getString(R.string.alcohol_question_comment)
                    }
                }
            }
            DefinedParams.LIFE_STYLE_NUT -> {
                binding.tvChildTitle.text = getString(R.string.comments_diet_nutrition)
            }
        }
        binding.tvChildTitle.markMandatory()
        if (!answerModel.comments.isNullOrBlank())
            binding.etChildUserInput.setText(answerModel.comments)
        binding.etChildUserInput.addTextChangedListener { childAnswer ->
            if (childAnswer.isNullOrBlank()) {
                answerModel.comments = null
            } else {
                answerModel.comments = childAnswer.toString()
            }
            addLifestyleAnswer(model, answerModel)
        }
        return binding.root
    }

    private fun addLifestyleAnswer(
        questionModel: LifeStyleUIModel,
        answerModel: LifeStyleAnswerUIModel
    ) {
        val model =
            viewModel.initialEncounterRequest.lifestyle?.find { it.lifestyle_id == questionModel._id }
        if (model == null) {
            val listItem = InitialLifeStyle(
                answerModel.name,
                questionModel._id,
                is_answer_dependent = answerModel.is_answer_dependent,
                comments = answerModel.comments
            )
            viewModel.initialEncounterRequest.lifestyle?.add(listItem)
        } else {
            model.comments = answerModel.comments
        }
    }

    private fun getSelectedLifeStyleList(list: List<LifeStyleUIModel>): ArrayList<InitialLifeStyle> {
        val resultList = ArrayList<InitialLifeStyle>()
        list.forEach { model ->
            val selectedModel = model.lifestyle_answer.filter { it.isSelected }
            if (selectedModel.isNotEmpty()) {
                resultList.add(
                    InitialLifeStyle(
                        selectedModel[0].name,
                        model._id,
                        is_answer_dependent = selectedModel[0].is_answer_dependent,
                        comments = selectedModel[0].comments
                    )
                )
            } else {
                resultList.add(InitialLifeStyle(lifestyle_id = model._id))
            }
        }
        return resultList
    }

    private fun getAnswersView(
        style: LifeStyleUIModel,
        callback: ((model: LifeStyleUIModel, answerModel: LifeStyleAnswerUIModel) -> Unit?)? = null
    ): View {
        val view = LifeStyleCustomView(requireContext())
        view.tag = style._id
        view.addViewElements(style, callback)
        return view
    }

    private fun loadComplicationList(list: List<Any>) {
        var selectedComplications: List<String>? = null
        viewModel.initialEncounterRequest.complications?.let { complications ->
            selectedComplications = complications.map { it.name }.toList()
            complications.find { it.name.startsWith(otherTypeText, true) }?.let{
                binding.etOtherComplications.setText(it.other_complication)
            }
        }
        complicationTagListCustomView.addChipItemList(list, selectedComplications)
    }

    private fun loadComorbidityList(list: List<Any>) {
        var selectedcomorbidities: List<String>? = null
        viewModel.initialEncounterRequest.comorbidities?.let { comorbidities ->
            selectedcomorbidities = comorbidities.map { it.name }.toList()
            comorbidities.find { it.name.startsWith(otherTypeText, true) }?.let {
                binding.etOtherComorbidity.setText(it.other_comorbidity)
            }
        }
        comorbidityTagListCustomView.addChipItemList(list, selectedcomorbidities)
    }

    private fun getDataList() {
        viewModel.getComorbidityList()
        viewModel.getComplicationList()
        viewModel.getLifeStyleList()
    }

    private fun initializeView() {
        markMandatoryTitles()
        comorbidityTagListCustomView =
            TagListCustomView(
                requireContext(),
                binding.llComorbidityRoot, otherCallBack = { selectedName, isChecked ->
                    if (viewModel.initialEncounterRequest.comorbidities == null) {
                        viewModel.initialEncounterRequest.comorbidities = ArrayList()
                    }
                    var item = viewModel.initialEncounterRequest.comorbidities?.find { it.name == selectedName }

                    if (isChecked && item == null) {
                        viewModel.comorbidityListResponse.value?.find { it.comorbidity.lowercase() == selectedName.lowercase() }
                            ?.let { comorbidity ->
                                item = InitialComorbidities(
                                    comorbidity._id,
                                    name = comorbidity.comorbidity
                                )
                                viewModel.initialEncounterRequest.comorbidities?.add(item!!)
                            }
                    } else if (!isChecked && item != null) {
                        viewModel.initialEncounterRequest.comorbidities?.remove(item)
                    }

                    if (selectedName.startsWith(otherTypeText, ignoreCase = true)) {
                        if (isChecked) {
                            binding.etOtherComorbidityHolder.visibility = View.VISIBLE
                        } else {
                            binding.etOtherComorbidityHolder.visibility = View.GONE
                            binding.etOtherComorbidity.setText("")
                        }
                    }
                }
            )

        binding.etOtherComorbidity.addTextChangedListener { otherComorbidity ->
            if (otherComorbidity.isNullOrBlank()) {
                addOrUpdateOtherComorbidity(null)
            } else {
                if (otherComorbidity.isBlank()) {
                    addOrUpdateOtherComorbidity(null)
                } else {
                    addOrUpdateOtherComorbidity(otherComorbidity.trim().toString())
                }
            }
        }

        complicationTagListCustomView =
            TagListCustomView(
                requireContext(),
                binding.llComplicationsRoot, otherCallBack = { selectedName, isChecked ->
                    if (viewModel.initialEncounterRequest.complications == null)
                        viewModel.initialEncounterRequest.complications = ArrayList()
                    var item =
                        viewModel.initialEncounterRequest.complications?.find { it.name == selectedName }

                    if (isChecked && item == null) {
                        viewModel.complicationListResponse.value?.find { it.complication.lowercase() == selectedName.lowercase() }
                            ?.let { complications ->
                                item = InitialComplications(
                                    complications._id,
                                    name = complications.complication
                                )
                                viewModel.initialEncounterRequest.complications?.add(item!!)
                            }
                    } else if (!isChecked && item != null) {
                        viewModel.initialEncounterRequest.complications?.remove(item)
                    }

                    if (selectedName.startsWith(otherTypeText, ignoreCase = true)) {
                        if (isChecked) {
                            binding.etOtherComplicationsHolder.visibility = View.VISIBLE
                        } else {
                            binding.etOtherComplicationsHolder.visibility = View.GONE
                            binding.etOtherComplications.setText("")
                        }
                    }
                }
            )

        binding.etOtherComplications.addTextChangedListener { otherComplication ->
            if (otherComplication.isNullOrBlank()) {
                addOrUpdateOtherComplication(null)
            } else {
                if (otherComplication.isBlank()) {
                    addOrUpdateOtherComplication(null)
                } else {
                    addOrUpdateOtherComplication(otherComplication.trim().toString())
                }
            }
        }

        currentMedicationTagListCustomView =
            TagListCustomView(
                requireContext(),
                binding.currentMedicationTags, otherCallBack = {
                    selectedName, isChecked ->
                    var currentMedicationObject = viewModel.initialEncounterRequest.current_medication_details
                    if (currentMedicationObject == null) {
                             viewModel.initialEncounterRequest.current_medication_details =
                                 InitialCurrentMedicationDetails()
                             currentMedicationObject = viewModel.initialEncounterRequest.current_medication_details
                             currentMedicationObject?.medications = ArrayList()
                     }
                    var item = viewModel.initialEncounterRequest.current_medication_details?.medications?.find { it.name == selectedName }

                    if(isChecked && item == null){
                        viewModel.currentMedicationResponse.value?.find {
                            it.medication_name.lowercase() == selectedName.lowercase()
                        }?.let {
                            medications ->
                            item = CurrentMedicationRequest(
                                currentmedication_id = medications._id,
                                name = medications.medication_name
                            )
                            currentMedicationObject?.medications?.add(item!!)
                        }

                    }else if(!isChecked && item != null) {
                        viewModel.initialEncounterRequest.current_medication_details?.medications?.remove(item)
                    }

                    if(selectedName.startsWith(otherTypeText, ignoreCase = true)) {
                        if (isChecked) {
                            binding.etOtherCurrentMedication.visibility = View.VISIBLE
                        } else {
                            binding.etOtherCurrentMedication.visibility = View.GONE
                            binding.etOtherCurrentMedication.setText("")
                        }
                    }
                }
            )

        binding.etOtherCurrentMedication.addTextChangedListener { otherCurrentMedication ->
            if (otherCurrentMedication.isNullOrBlank()) {
                addOrUpdateOtherCurrentMedication(null)
            } else {
                if (otherCurrentMedication.isBlank()) {
                    addOrUpdateOtherCurrentMedication(null)
                } else {
                    addOrUpdateOtherCurrentMedication(otherCurrentMedication.trim().toString())
                }
            }
        }

        binding.tvYearOfDiabetesDiagnosisTitle.markMandatory()
        binding.tvYearOfHTNDiagnosisTitle.markMandatory()
        trackDiagnosisInformation()
        addTextChangeListener()
        addCurrentMedicationListener()
        loadDiabetesControlledType()
    }

    private fun markMandatoryTitles() {
        binding.tvDiabetesRootTitle.markMandatory()
        binding.tvHypertensionLabel.markMandatory()
        binding.tvCurrentMedicationsTitle.markMandatory()
        binding.tvAllergiesToDrugsTitle.markMandatory()
        binding.tvDiabetesControlledTypeTitle.markMandatory()
        binding.tvDiabetesTypeTitle.markMandatory()
        binding.tvPregnancyLabel.markMandatory()
        binding.tvComplicationLbl.markMandatory()
        binding.tvComorbidityLbl.markMandatory()
    }

    private fun loadDiabetesType(gender: String?) {
        val dropDownList = ArrayList<Map<String, Any>>()
        dropDownList.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to DefaultIDLabel,
                DefinedParams.ID to DefaultID
            )
        )
        dropDownList.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to MedicalReviewConstant.DiabetesType1,
                DefinedParams.ID to MedicalReviewConstant.DiabetesType1
            )
        )
        dropDownList.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to MedicalReviewConstant.DiabetesType2,
                DefinedParams.ID to MedicalReviewConstant.DiabetesType2
            )
        )
        if (gender == DefinedParams.Female) {
            dropDownList.add(
                hashMapOf<String, Any>(
                    DefinedParams.NAME to DiabetesGestational,
                    DefinedParams.ID to DiabetesGestational
                )
            )
        }
        val adapter = CustomSpinnerAdapter(requireContext())
        adapter.setData(dropDownList)
        binding.etDiabetesTypeUserInput.adapter = adapter
        binding.etDiabetesTypeUserInput.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    adapterView: AdapterView<*>?,
                    view: View?,
                    pos: Int,
                    itemId: Long
                ) {
                    val selectedItem = adapter.getData(position = pos)
                    selectedItem?.let {
                        var diagnosis = viewModel.initialEncounterRequest.diagnosis
                        if (diagnosis == null) {
                            viewModel.initialEncounterRequest.diagnosis = InitialDiagnosis()
                            diagnosis = viewModel.initialEncounterRequest.diagnosis
                        }
                        val selectedId = it[DefinedParams.id] as String?
                        if (selectedId != "-1") {
                            diagnosis?.diabetes_diagnosis = selectedId
                        } else {
                            diagnosis?.diabetes_diagnosis = null
                        }
                    }
                }

                override fun onNothingSelected(p0: AdapterView<*>?) {
                }

            }
        if (binding.etDiabetesTypeUserInput.visibility == View.VISIBLE || viewModel.initialEncounterRequest.diagnosis?.diabetes_diagnosis != null) {
            viewModel.initialEncounterRequest.diagnosis?.diabetes_diagnosis?.let { diagnosisType ->
                val index =
                    dropDownList.indexOfFirst { (it[DefinedParams.id] as String?) == diagnosisType }
                binding.etDiabetesTypeUserInput.setSelection(index)
            }
        }
    }

    private fun loadDiabetesControlledType() {
        val dropDownList = ArrayList<Map<String, Any>>()
        dropDownList.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to DefaultIDLabel,
                DefinedParams.ID to DefaultID
            )
        )
        dropDownList.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to DiabetesPreDiabetic,
                DefinedParams.ID to DiabetesPreDiabetic
            )
        )
        dropDownList.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to DiabetesWellControlled,
                DefinedParams.ID to DiabetesWellControlled
            )
        )
        dropDownList.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to DiabetesPoorControlled,
                DefinedParams.ID to DiabetesPoorControlled
            )
        )
        val adapter = CustomSpinnerAdapter(requireContext())
        adapter.setData(dropDownList)
        binding.etDiabetesControlledUserInput.adapter = adapter
        binding.etDiabetesControlledUserInput.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    adapterView: AdapterView<*>?,
                    view: View?,
                    pos: Int,
                    itemId: Long
                ) {
                    var diagnosis = viewModel.initialEncounterRequest.diagnosis
                    if (diagnosis == null) {
                        viewModel.initialEncounterRequest.diagnosis = InitialDiagnosis()
                        diagnosis = viewModel.initialEncounterRequest.diagnosis
                    }
                    val selectedItem = adapter.getData(position = pos)
                    selectedItem?.let {
                        val selectedId = it[DefinedParams.id] as String?
                        if (selectedId != "-1") {
                            diagnosis?.diabetes_diag_controlled_type = selectedId
                        } else {
                            diagnosis?.diabetes_diag_controlled_type = null
                        }
                        showOrHideDiabetesType(diagnosis?.diabetes_diag_controlled_type)
                    }
                }

                override fun onNothingSelected(p0: AdapterView<*>?) {
                }
            }
    }

    private fun showOrHideDiabetesType(diabetesDiagnosis: String?) {
        if (diabetesDiagnosis == "Pre-Diabetic" || diabetesDiagnosis == "-1" || diabetesDiagnosis == null) {
            binding.tvDiabetesTypeTitle.visibility = View.GONE
            binding.etDiabetesTypeUserInput.visibility = View.GONE
            binding.etDiabetesTypeUserInput.setSelection(0)
        } else {
            binding.tvDiabetesTypeTitle.visibility = View.VISIBLE
            binding.etDiabetesTypeUserInput.visibility = View.VISIBLE
        }

    }

    private fun addOrUpdateOtherCurrentMedication(otherCurrentMedication: String?) {
        val medication =
            viewModel.initialEncounterRequest.current_medication_details?.medications
        if (!medication.isNullOrEmpty()) {
            val otherModel = medication.find { it.name.startsWith(otherTypeText, true) }
            otherModel?.let {
                it.other_complication = otherCurrentMedication
            }
        }
    }

    private fun setSelectedCurrentMedication() {
        val selectedTag = currentMedicationTagListCustomView.getSelectedTags()
        val list: ArrayList<CurrentMedicationRequest> = ArrayList()
        selectedTag.forEach {
            if (it is CurrentMedicationEntity) {
                list.add(CurrentMedicationRequest(it._id, name = it.medication_name))
            }
        }
        var currentMedicationObject = viewModel.initialEncounterRequest.current_medication_details
        if (currentMedicationObject == null) {
            viewModel.initialEncounterRequest.current_medication_details =
                InitialCurrentMedicationDetails()
            currentMedicationObject = viewModel.initialEncounterRequest.current_medication_details
        }
        currentMedicationObject?.medications = list
        val otherModel = selectedTag.filter {
            it is CurrentMedicationEntity && it.medication_name.startsWith(
                otherTypeText,
                true
            )
        }
        if (otherModel.isNotEmpty()) {
            binding.etOtherCurrentMedication.visibility = View.VISIBLE
        } else {
            binding.etOtherCurrentMedication.visibility = View.GONE
            binding.etOtherCurrentMedication.setText("")
        }
    }

    private fun setSelectedComplication() {
        val selectedTag = complicationTagListCustomView.getSelectedTags()
        val list: ArrayList<InitialComplications> = ArrayList()
        selectedTag.forEach {
            if (it is ComplicationEntity) {
                list.add(InitialComplications(it._id, name = it.complication))
            }
        }
        viewModel.initialEncounterRequest.complications = list

        val otherModel = selectedTag.filter {
            it is ComplicationEntity && it.complication.startsWith(
                otherTypeText,
                true
            )
        }
        if (otherModel.isNotEmpty()) {
            binding.etOtherComplicationsHolder.visibility = View.VISIBLE
            binding.tvComplicationLbl.visibility = View.VISIBLE
        } else {
            binding.etOtherComplicationsHolder.visibility = View.GONE
            binding.tvComplicationLbl.visibility = View.GONE
            binding.etOtherComplications.setText("")
        }
    }

    private fun addOrUpdateOtherComplication(otherComplication: String?) {
        val complicationList = viewModel.initialEncounterRequest.complications
        if (!complicationList.isNullOrEmpty()) {
            val otherModel = complicationList.find { it.name.startsWith(otherTypeText, true) }
            otherModel?.let {
                it.other_complication = otherComplication
            }
        }
    }

    private fun setSelectedComorbidity(selectedTag: List<Any>) {
        var list: ArrayList<InitialComorbidities>? = viewModel.initialEncounterRequest.comorbidities
        if (list == null)
            list = ArrayList()

        selectedTag.forEach { chip ->
            if (chip is ComorbidityEntity) {
                val item = list.find { it.comorbidity_id == chip._id }
                if (item == null)
                    list.add(InitialComorbidities(chip._id, name = chip.comorbidity))
            }
        }
    }


    private fun addOrUpdateOtherComorbidity(otherComorbidity: String?) {
        val comorbidityList = viewModel.initialEncounterRequest.comorbidities
        if (!comorbidityList.isNullOrEmpty()) {
            val otherModel = comorbidityList.find { it.name.startsWith(otherTypeText, true) }
            otherModel?.let {
                it.other_comorbidity = otherComorbidity
            }
        }
    }

    private fun addCurrentMedicationListener() {
        binding.rgCurrentMedications.setOnCheckedChangeListener { _, _ ->
            when (binding.rgCurrentMedications.checkedRadioButtonId) {
                R.id.rbCurrentMedicationYes -> {
                    addOrUpdateCurrentMedicationInformation(true, 1)
                }
                R.id.rbCurrentMedicationNo -> {
                    addOrUpdateCurrentMedicationInformation(false, 1)
                }
            }
        }
        binding.rgAllergiesToDrugs.setOnCheckedChangeListener { _, _ ->
            when (binding.rgAllergiesToDrugs.checkedRadioButtonId) {
                R.id.rbAllergiesToDrugsYes -> {
                    addOrUpdateCurrentMedicationInformation(true, 2)
                }
                R.id.rbAllergiesToDrugsNo -> {
                    addOrUpdateCurrentMedicationInformation(false, 2)

                }
            }
        }

        binding.etCommentCurrentMedication.addTextChangedListener { commentCurrentMedicaiton ->
            var currentMedication = viewModel.initialEncounterRequest.current_medication_details
            if (currentMedication == null) {
                viewModel.initialEncounterRequest.current_medication_details =
                    InitialCurrentMedicationDetails()
                currentMedication = viewModel.initialEncounterRequest.current_medication_details
            }
            if (commentCurrentMedicaiton.isNullOrBlank()) {
                currentMedication?.adhering_med_comment = null
            } else {
                currentMedication?.adhering_med_comment = commentCurrentMedicaiton.toString()
            }
        }

        binding.etCommentAllergies.addTextChangedListener { commentAllergies ->
            var currentMedication = viewModel.initialEncounterRequest.current_medication_details
            if (currentMedication == null) {
                viewModel.initialEncounterRequest.current_medication_details =
                    InitialCurrentMedicationDetails()
                currentMedication = viewModel.initialEncounterRequest.current_medication_details
            }
            if (commentAllergies.isNullOrBlank()) {
                currentMedication?.allergies_comment = null
            } else {
                currentMedication?.allergies_comment = commentAllergies.toString()
            }

        }

    }

    private fun addOrUpdateCurrentMedicationInformation(status: Boolean, type: Int) {
        var currentMedication = viewModel.initialEncounterRequest.current_medication_details
        if (currentMedication == null) {
            viewModel.initialEncounterRequest.current_medication_details =
                InitialCurrentMedicationDetails()
            currentMedication = viewModel.initialEncounterRequest.current_medication_details
        }
        if (type == 1) {
            currentMedication?.is_adhering_current_med = status
            if (status) {
                binding.etCommentCurrentMedication.visibility = View.VISIBLE
            } else {
                binding.etCommentCurrentMedication.visibility = View.GONE
                binding.etCommentCurrentMedication.setText("")
            }
        } else {
            currentMedication?.is_drug_allergies = status
            if (status) {
                binding.etCommentAllergies.visibility = View.VISIBLE
            } else {
                binding.etCommentAllergies.visibility = View.GONE
                binding.etCommentAllergies.setText("")
            }
        }
    }

    private fun addTextChangeListener() {
        binding.etUserInputDiabetes.addTextChangedListener { editable ->
            if (editable.isNullOrBlank()) {
                addOrUpdateYearOfDiagnosis(null, 1)
            } else {
                addOrUpdateYearOfDiagnosis(editable.toString(), 1)
            }
        }

        binding.etUserInputHTN.addTextChangedListener { editable ->
            if (editable.isNullOrBlank()) {
                addOrUpdateYearOfDiagnosis(null, 2)
            } else {
                addOrUpdateYearOfDiagnosis(editable.toString(), 2)
            }
        }

        binding.rgPregnancy.setOnCheckedChangeListener { _, _ ->
            when (binding.rgPregnancy.checkedRadioButtonId) {
                R.id.rbPregnancy -> {
                    addOrUpdatePregnancyDetail(true)
                }
                R.id.rbPregnancyNa -> {
                    addOrUpdatePregnancyDetail(false)
                }
            }
        }
    }

    private fun addOrUpdatePregnancyDetail(status: Boolean) {
        viewModel.initialEncounterRequest.is_pregnant = status
        binding.btnEditPregnancy.visibility = View.GONE
        if (status) {
            binding.btnEditPregnancy.visibility = View.VISIBLE
        }
    }

    private fun addOrUpdateYearOfDiagnosis(text: String?, value: Int) {
        var diagnosis = viewModel.initialEncounterRequest.diagnosis
        if (diagnosis == null) {
            viewModel.initialEncounterRequest.diagnosis = InitialDiagnosis()
            diagnosis = viewModel.initialEncounterRequest.diagnosis
        }
        if (value == 2) {
            diagnosis?.htn_year_of_diagnosis = text
        } else {
            diagnosis?.diabetes_year_of_diagnosis = text
        }
    }

    private fun trackDiagnosisInformation() {
        binding.rgDiabetes.setOnCheckedChangeListener { _, _ ->
            when (binding.rgDiabetes.checkedRadioButtonId) {
                R.id.rbDiabetesNa -> {
                    updateDiabetesDiagnosesInformation(false, DefinedParams.N_A)
                }
                R.id.rbDiabetesNewPatient -> {
                    updateDiabetesDiagnosesInformation(true, DefinedParams.NEW)
                }
                R.id.rbDiabetesKnownPatient -> {
                    updateDiabetesDiagnosesInformation(true, DefinedParams.KNOWN)
                }
            }
        }

        binding.rgHypertension.setOnCheckedChangeListener { _, _ ->
            when (binding.rgHypertension.checkedRadioButtonId) {
                R.id.rbHypertensionNa -> {
                    updateHyperTensionInformation(false, DefinedParams.N_A)
                }
                R.id.rbHypertensionNewPatient -> {
                    updateHyperTensionInformation(true, DefinedParams.NEW)
                }
                R.id.rbHypertensionKnownPatient -> {
                    updateHyperTensionInformation(true, DefinedParams.KNOWN)
                }
            }

        }
    }

    private fun updateHyperTensionInformation(status: Boolean, DiabetesType: String) {
        var diagnosis = viewModel.initialEncounterRequest.diagnosis
        if (diagnosis == null) {
            viewModel.initialEncounterRequest.diagnosis = InitialDiagnosis()
            diagnosis = viewModel.initialEncounterRequest.diagnosis
        }
        diagnosis?.is_htn_diagnosis = status
        diagnosis?.htn_patient_type = DiabetesType
        showHideHyperTensionYearOfDiagnosis(DiabetesType)
    }

    private fun showHideHyperTensionYearOfDiagnosis(diabetesType: String) {
        if (diabetesType == DefinedParams.KNOWN) {
            binding.llHTNYearDiagnosisHolder.visibility = View.VISIBLE
            showHyperTensionMedicationList()
        } else {
            binding.llHTNYearDiagnosisHolder.visibility = View.GONE
            binding.etUserInputHTN.setText("")
            hideHyperTensionMedication()
        }
    }

    private fun hideHyperTensionMedication() {
        if (binding.rgDiabetes.checkedRadioButtonId == R.id.rbDiabetesKnownPatient) {
            viewModel.getCurrentMedicationList(DefinedParams.Compliance_Type_Diabetes)
        } else {
            binding.cardCurrentMedicationDetailsHolder.visibility = View.GONE
        }
    }

    private fun showHyperTensionMedicationList() {
        if (binding.cardCurrentMedicationDetailsHolder.visibility != View.VISIBLE) {
            binding.cardCurrentMedicationDetailsHolder.visibility = View.VISIBLE
        }
        if (binding.rgDiabetes.checkedRadioButtonId == R.id.rbDiabetesKnownPatient) {
            viewModel.getCurrentMedicationList()
        } else {
            viewModel.getCurrentMedicationList(DefinedParams.Compliance_Type_Hypertension)
        }
    }

    private fun showHideDiabetesYearOfDiagnoses(DiabetesType: String) {
        if (DiabetesType == DefinedParams.KNOWN) {
            binding.llDiabetesYearDiagnosisHolder.visibility = View.VISIBLE
            showDiabetesMedicationList()
        } else {
            binding.llDiabetesYearDiagnosisHolder.visibility = View.GONE
            binding.etUserInputDiabetes.setText("")
            binding.etDiabetesControlledUserInput.setSelection(0, true)
            binding.etDiabetesTypeUserInput.setSelection(0, true)
            hideDiabetesMedicationList()
        }
    }

    private fun hideDiabetesMedicationList() {
        if (binding.rgHypertension.checkedRadioButtonId == R.id.rbHypertensionKnownPatient) {
            viewModel.getCurrentMedicationList(DefinedParams.Compliance_Type_Hypertension)
        } else {
            binding.cardCurrentMedicationDetailsHolder.visibility = View.GONE
        }
    }

    private fun showDiabetesMedicationList() {
        if (binding.cardCurrentMedicationDetailsHolder.visibility != View.VISIBLE) {
            binding.cardCurrentMedicationDetailsHolder.visibility = View.VISIBLE
        }
        if (binding.rgHypertension.checkedRadioButtonId == R.id.rbHypertensionKnownPatient) {
            viewModel.getCurrentMedicationList()
        } else {
            viewModel.getCurrentMedicationList(DefinedParams.Compliance_Type_Diabetes)
        }
    }

    private fun updateDiabetesDiagnosesInformation(status: Boolean, DiabetesType: String) {
        var diagnosis = viewModel.initialEncounterRequest.diagnosis
        if (diagnosis == null) {
            viewModel.initialEncounterRequest.diagnosis = InitialDiagnosis()
            diagnosis = viewModel.initialEncounterRequest.diagnosis
        }
        diagnosis?.is_diabetes_diagnosis = status
        showHideDiabetesYearOfDiagnoses(DiabetesType)
        diagnosis?.diabetes_patient_type = DiabetesType
    }

    private fun showErrorMessage(message: String, view: TextView) {
        view.visibility = View.VISIBLE
        view.text = message
    }

    private fun hideErrorMessage(view: TextView) {
        view.visibility = View.GONE
    }

    private fun validateValues(): Boolean {
        var isValid = true
        var errorView: TextView? = null
        val initialEncounterRequest = viewModel.initialEncounterRequest
        if (initialEncounterRequest.diagnosis == null) {
            if (errorView == null) {
                errorView = binding.tvDiabetesTypeTitle
            }
            isValid = false
            showErrorMessage(
                getString(R.string.default_user_input_error),
                binding.tvDiabetesErrorMessage
            )
            showErrorMessage(
                getString(R.string.default_user_input_error),
                binding.tvHypertensionErrorMessage
            )
        } else {
            val diagnosis = initialEncounterRequest.diagnosis!!
            if (diagnosis.is_diabetes_diagnosis == null) {
                isValid = false
                if (errorView == null) {
                    errorView = binding.tvDiabetesTypeTitle
                }
                showErrorMessage(
                    getString(R.string.default_user_input_error),
                    binding.tvDiabetesErrorMessage
                )
            } else if (diagnosis.diabetes_patient_type == DefinedParams.KNOWN && (diagnosis.diabetes_diag_controlled_type == null ||
                        diagnosis.diabetes_year_of_diagnosis == null)
            ) {
                isValid = false
                if (errorView == null) {
                    errorView = binding.tvDiabetesTypeTitle
                }
                showErrorMessage(
                    getString(R.string.default_user_input_error),
                    binding.tvDiabetesErrorMessage
                )
            } else if (diagnosis.diabetes_year_of_diagnosis != null && !isYearInLimit(diagnosis.diabetes_year_of_diagnosis)) {
                isValid = false
                if (errorView == null) {
                    errorView = binding.tvDiabetesTypeTitle
                }
                showErrorMessage(
                    getString(R.string.default_user_input_error),
                    binding.tvDiabetesErrorMessage
                )
            } else {
                if (diagnosis.diabetes_diag_controlled_type != null &&
                    diagnosis.diabetes_diag_controlled_type != DiabetesPreDiabetic
                    && diagnosis.diabetes_diagnosis == null
                ) {
                    isValid = false
                    if (errorView == null) {
                        errorView = binding.tvDiabetesTypeTitle
                    }
                    showErrorMessage(
                        getString(R.string.default_user_input_error),
                        binding.tvDiabetesErrorMessage
                    )
                } else {
                    hideErrorMessage(binding.tvDiabetesErrorMessage)
                }

            }

            if (diagnosis.is_htn_diagnosis == null) {
                isValid = false
                if (errorView == null) {
                    errorView = binding.tvYearOfHTNDiagnosisTitle
                }
                showErrorMessage(
                    getString(R.string.default_user_input_error),
                    binding.tvHypertensionErrorMessage
                )
            } else if (diagnosis.htn_patient_type == DefinedParams.KNOWN && (diagnosis.htn_year_of_diagnosis == null)) {
                isValid = false
                if (errorView == null) {
                    errorView = binding.tvYearOfHTNDiagnosisTitle
                }
                showErrorMessage(
                    getString(R.string.default_user_input_error),
                    binding.tvHypertensionErrorMessage
                )
            } else if (diagnosis.htn_year_of_diagnosis != null && !isYearInLimit(diagnosis.htn_year_of_diagnosis)) {
                isValid = false
                if (errorView == null) {
                    errorView = binding.tvYearOfHTNDiagnosisTitle
                }
                showErrorMessage(
                    getString(R.string.default_user_input_error),
                    binding.tvHypertensionErrorMessage
                )
            } else {
                hideErrorMessage(binding.tvHypertensionErrorMessage)
            }
        }
        if (binding.cardCurrentMedicationDetailsHolder.visibility == View.VISIBLE) {

            if (initialEncounterRequest.current_medication_details == null) {
                isValid = false
                if (errorView == null) {
                    errorView = binding.tvAllergiesToDrugsTitle
                }
                showErrorMessage(
                    getString(R.string.default_user_input_error),
                    binding.tvErrorAllergiesToDrugs
                )
                showErrorMessage(
                    getString(R.string.default_user_input_error),
                    binding.tvErrorCurrentMedications
                )
            } else {
                val currentMedicationDetails = initialEncounterRequest.current_medication_details!!
                if (currentMedicationDetails.is_adhering_current_med == null) {
                    isValid = false
                    if (errorView == null) {
                        errorView = binding.tvCurrentMedicationsTitle
                    }
                    showErrorMessage(
                        getString(R.string.default_user_input_error),
                        binding.tvErrorCurrentMedications
                    )
                } else if (currentMedicationDetails.is_adhering_current_med == true && currentMedicationDetails.adhering_med_comment == null) {
                    isValid = false
                    if (errorView == null) {
                        errorView = binding.tvCurrentMedicationsTitle
                    }
                    showErrorMessage(
                        getString(R.string.default_user_input_error),
                        binding.tvErrorCurrentMedications
                    )
                } else {
                    hideErrorMessage(binding.tvErrorCurrentMedications)
                }

                if (currentMedicationDetails.is_drug_allergies == null) {
                    isValid = false
                    if (errorView == null) {
                        errorView = binding.tvAllergiesToDrugsTitle
                    }
                    showErrorMessage(
                        getString(R.string.default_user_input_error),
                        binding.tvErrorAllergiesToDrugs
                    )
                } else if (currentMedicationDetails.is_drug_allergies == true && currentMedicationDetails.allergies_comment == null) {
                    isValid = false
                    if (errorView == null) {
                        errorView = binding.tvAllergiesToDrugsTitle
                    }
                    showErrorMessage(
                        getString(R.string.default_user_input_error),
                        binding.tvErrorAllergiesToDrugs
                    )
                } else {
                    hideErrorMessage(binding.tvErrorAllergiesToDrugs)
                }
                val currentMedicationList = currentMedicationDetails.medications
                if (currentMedicationList != null) {
                    val selectedOtherMedication =
                        currentMedicationList.filter { it.name.startsWith(otherTypeText, true) }
                    if (selectedOtherMedication.isNotEmpty()) {
                        if (selectedOtherMedication[0].other_complication == null) {
                            isValid = false
                            if (errorView == null) {
                                errorView = binding.tvCurrentMedicationDetailsTitle
                            }
                            showErrorMessage(
                                getString(R.string.default_user_input_error),
                                binding.tvErrorOtherCurrentMedications
                            )
                        } else {
                            hideErrorMessage(binding.tvErrorOtherCurrentMedications)
                        }
                    } else {
                        hideErrorMessage(binding.tvErrorOtherCurrentMedications)
                    }
                } else {
                    showErrorMessage(
                        getString(R.string.default_user_input_error),
                        binding.tvErrorOtherCurrentMedications
                    )
                    isValid = false
                }
            }
        }

        if (binding.cardPregnancyHolder.visibility == View.VISIBLE) {
            if (initialEncounterRequest.is_pregnant == null) {
                isValid = false
                if (errorView == null) {
                    errorView = binding.tvPregnancyLabel
                }
                showErrorMessage(
                    getString(R.string.default_user_input_error),
                    binding.tvPregnancyErrorMessage
                )
            } else {
                hideErrorMessage(binding.tvPregnancyErrorMessage)
            }
        }

        val comorbidityList = viewModel.initialEncounterRequest.comorbidities
        if (comorbidityList != null) {
            val selectedComorbidity =
                comorbidityList.filter { it.name.startsWith(otherTypeText, true) }
            if (selectedComorbidity.isNotEmpty()) {
                if (selectedComorbidity[0].other_comorbidity == null) {
                    isValid = false
                    if (errorView == null) {
                        errorView = binding.tvComorbidityTitle
                    }
                    showErrorMessage(
                        getString(R.string.default_user_input_error),
                        binding.tvErrorOtherComorbidity
                    )
                } else {
                    hideErrorMessage(binding.tvErrorOtherComorbidity)
                }
            } else {
                hideErrorMessage(binding.tvErrorOtherComorbidity)
            }
        } else {
            hideErrorMessage(binding.tvErrorOtherComorbidity)
        }

        val complicationList = viewModel.initialEncounterRequest.complications

        if (complicationList != null) {
            val selectedOtherComplication =
                complicationList.filter { it.name.startsWith(otherTypeText, true) }
            if (selectedOtherComplication.isNotEmpty()) {
                if (selectedOtherComplication[0].other_complication == null) {
                    isValid = false
                    if (errorView == null) {
                        errorView = binding.tvComplicationsTitle
                    }
                    showErrorMessage(
                        getString(R.string.default_user_input_error),
                        binding.tvErrorOtherComplication
                    )
                } else {
                    hideErrorMessage(binding.tvErrorOtherComplication)
                }
            } else {
                hideErrorMessage(binding.tvErrorOtherComplication)
            }
        } else {
            hideErrorMessage(binding.tvErrorOtherComplication)
        }

        viewModel.lifeStyleListUIModel?.let {
            viewModel.initialEncounterRequest.lifestyle = getSelectedLifeStyleList(it)
        }

        val resultLifeStyleList = viewModel.initialEncounterRequest.lifestyle
        if (resultLifeStyleList == null) {
            isValid = false
            if (errorView == null) {
                errorView = binding.tvLifeStyleTitle
            }
            showErrorMessage(
                getString(R.string.validation_message_lifestyle),
                binding.tvErrorLifeStyle
            )
        } else {
            val unAnsweredList = resultLifeStyleList.filter { it.lifestyle_answer == null }
            if (unAnsweredList.isNotEmpty()) {
                isValid = false
                if (errorView == null) {
                    errorView = binding.tvLifeStyleTitle
                }
                showErrorMessage(
                    getString(R.string.validation_message_lifestyle),
                    binding.tvErrorLifeStyle
                )
            } else {
                val unCommentedList =
                    resultLifeStyleList.filter { it.is_answer_dependent && it.comments == null }
                if (unCommentedList.isNotEmpty()) {
                    isValid = false
                    if (errorView == null) {
                        errorView = binding.tvLifeStyleTitle
                    }
                    showErrorMessage(
                        getString(R.string.validation_message_lifestyle),
                        binding.tvErrorLifeStyle
                    )
                } else {
                    hideErrorMessage(binding.tvErrorLifeStyle)
                }
            }
        }
        errorView?.let {
            if (activity is MedicalReviewBaseActivity) {
                val scrollView = (activity as MedicalReviewBaseActivity).getScrollview()
                scrollToView(scrollView, it)
            }
        }

        return isValid
    }

    private fun isYearInLimit(inputYr: String?): Boolean {
        val cal = Calendar.getInstance()
        val calYr = cal.get(Calendar.YEAR)
        var age: Int? = null
        patientViewModel.patientDetailsResponse.value?.data?.age?.let {
            cal.add(Calendar.YEAR, -it.toInt())
            age = cal.get(Calendar.YEAR)
        }
        inputYr?.toInt()?.let {
            return (it <= calYr && it > (age ?: 0))
        }
        return false
    }

    private fun loadPatientInformation(data: PatientDetailsModel?) {
        data?.apply {
            viewModel.medicalReviewEditModel.patient_track_id = _id
            if (SecuredPreference.isPregnancyWorkFlowEnabled() && gender == DefinedParams.Female) {
                binding.cardPregnancyHolder.visibility = View.VISIBLE
                binding.btnEditPregnancy.text = getString(R.string.add_pregnancy_details)
                binding.btnEditPregnancy.visibility = View.GONE
                if (is_pregnant) {
                    binding.rbPregnancy.isChecked = true
                    binding.btnEditPregnancy.visibility = View.VISIBLE
                } else {
                    binding.rbPregnancyNa.isChecked = true
                }
            } else {
                binding.cardPregnancyHolder.visibility = View.GONE
            }
            loadDiabetesType(gender)
            renderMentalHealthCardDetails(this)
        }

        if (binding.cardPregnancyHolder.visibility == View.VISIBLE)
            binding.cardMentalHealthHolder.visibility =
                if (SecuredPreference.isPHQ4Enabled()) View.VISIBLE else View.INVISIBLE
        else
            binding.cardMentalHealthHolder.visibility =
                if (SecuredPreference.isPHQ4Enabled()) View.VISIBLE else View.GONE
    }

    private fun renderMentalHealthCardDetails(data: PatientDetailsModel) {
        binding.phq9Holder.visibility = View.GONE
        binding.gad7Holder.visibility = View.GONE
        binding.phq4Holder.visibility = View.GONE
        binding.tvNoAssessmentLabel.visibility = View.GONE
        if ((SecuredPreference.isPHQ4Enabled())) {
            if (data.is_phq9 && data.is_gad7) {
                binding.phq9Holder.visibility = View.VISIBLE
                binding.gad7Holder.visibility = View.VISIBLE
            } else if (data.is_phq9) {
                binding.phq9Holder.visibility = View.VISIBLE
            } else if (data.is_gad7) {
                binding.gad7Holder.visibility = View.VISIBLE
            } else {
                if (data.phq4_score == null) {
                    binding.phq4Holder.visibility = View.VISIBLE
                } else {
                    binding.tvNoAssessmentLabel.visibility = View.VISIBLE
                }
            }
            binding.tvPHQ4Score.visibility = View.GONE
            binding.tvPHQ9Score.visibility = View.GONE
            binding.tvGAD7Score.visibility = View.GONE
            val phq9Score = CommonUtils.getMentalHealthScoreWithRisk(data, DefinedParams.PHQ9)
            if (phq9Score != getString(R.string.separator_hyphen)) {
                binding.tvPHQ9Score.visibility = View.VISIBLE
                binding.tvPHQ9Score.text = "- $phq9Score"
                binding.btnStartPHQ9Assessment.text = getString(R.string.view_detail)
            }
            val gad7Score = CommonUtils.getMentalHealthScoreWithRisk(data, DefinedParams.GAD7)
            if (gad7Score != getString(R.string.separator_hyphen)) {
                binding.tvGAD7Score.visibility = View.VISIBLE
                binding.tvGAD7Score.text = "- $gad7Score"
                binding.btnStartGAD7Assessment.text = getString(R.string.view_detail)
            }
        } else {
            binding.phq4Holder.visibility = View.VISIBLE
        }
    }

    override fun onClick(mView: View?) {
        when (mView?.id) {
            binding.btnStartPHQ9Assessment.id -> {
                val isViewOnly =
                    binding.btnStartPHQ9Assessment.text == getString(R.string.view_detail)
                showMentalHealthAssessmentDialog(DefinedParams.PHQ9, isViewOnly)
            }
            binding.btnStartGAD7Assessment.id -> {
                val isViewOnly =
                    binding.btnStartGAD7Assessment.text == getString(R.string.view_detail)
                showMentalHealthAssessmentDialog(DefinedParams.GAD7, isViewOnly)
            }
            binding.btnStartPhq4Assessment.id -> {
                showMentalHealthAssessmentDialog(DefinedParams.PHQ4, false)
            }
            binding.btnEditPregnancy.id -> {
                patientViewModel.allowDismiss = false
                PregnantDetailsDialogFragment.newInstance(this).show(
                    childFragmentManager,
                    PregnantDetailsDialogFragment.TAG
                )
            }
        }
    }

    private fun showMentalHealthAssessmentDialog(assessmentType: String, isViewOnly: Boolean) {
        MentalHealthAssessmentDialog.newInstance(assessmentType = assessmentType, isViewOnly).show(
            childFragmentManager,
            MentalHealthAssessmentDialog.TAG
        )
    }

    /**
     * Used to scroll to the given view.
     *
     * @param scrollViewParent Parent ScrollView
     * @param view View to which we need to scroll.
     */
    private fun scrollToView(scrollViewParent: NestedScrollView, view: View) {
        // Get deepChild Offset
        val childOffset = Point()
        getDeepChildOffset(scrollViewParent, view.parent, view, childOffset)
        // Scroll to child.
        scrollViewParent.smoothScrollTo(0, childOffset.y)
    }

    /**
     * Used to get deep child offset.
     *
     *
     * 1. We need to scroll to child in scrollview, but the child may not the direct child to scrollview.
     * 2. So to get correct child position to scroll, we need to iterate through all of its parent views till the main parent.
     *
     * @param mainParent        Main Top parent.
     * @param parent            Parent.
     * @param child             Child.
     * @param accumulatedOffset Accumulated Offset.
     */
    private fun getDeepChildOffset(
        mainParent: ViewGroup,
        parent: ViewParent,
        child: View,
        accumulatedOffset: Point
    ) {
        val parentGroup = parent as ViewGroup
        accumulatedOffset.x += child.left
        accumulatedOffset.y += child.top
        if (parentGroup == mainParent) {
            return
        }
        getDeepChildOffset(mainParent, parentGroup.parent, parentGroup, accumulatedOffset)
    }

    override fun onSubmit(gestationalAge: String?) {
        gestationalAge?.let { age ->
            patientViewModel.pregnancyDetails.postValue(age)
        }
    }

    companion object {
        const val TAG = "InitialEncounterFragment"
    }
}