package com.mdtlabs.ncd.ui.assessment

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Point
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewParent
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.children
import androidx.core.widget.NestedScrollView
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.activityViewModels
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.appextensions.dp
import com.mdtlabs.ncd.appextensions.markMandatory
import com.mdtlabs.ncd.appextensions.textSizeSsp
import com.mdtlabs.ncd.common.DateUtils
import com.mdtlabs.ncd.common.StringConverter
import com.mdtlabs.ncd.common.ViewUtil
import com.mdtlabs.ncd.custom.GeneralInfoDialog
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.SearchResponse
import com.mdtlabs.ncd.databinding.FragmentAssessmentBinding
import com.mdtlabs.ncd.formgeneration.FormGenerator
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams.btnSubmit
import com.mdtlabs.ncd.formgeneration.formsupport.CommonUtils
import com.mdtlabs.ncd.formgeneration.formsupport.CommonUtils.calculateProvisionalDiagnosis
import com.mdtlabs.ncd.formgeneration.listener.FormEventListener
import com.mdtlabs.ncd.formgeneration.model.FormLayout
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseFragment
import com.mdtlabs.ncd.ui.FormResultGenerator
import java.text.DecimalFormat
import java.util.*
import kotlin.collections.HashMap

class AssessmentFragment : BaseFragment(), View.OnClickListener, FormEventListener {

    lateinit var binding: FragmentAssessmentBinding

    private val viewModel: AssessmentViewModel by activityViewModels()

    private lateinit var formGenerator: FormGenerator

    private var isDOBNeedToChange: Boolean = true

    private var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val data: Intent? = result.data
                data?.let { resultIntent ->
                    formGenerator.onSpinnerActivityResult(resultIntent)
                }
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentAssessmentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeView()
        initializeFormGenerator()
        attachObserver()
        loadListeners()

    }

    private fun initializeView() {
        binding.tvNationIdTitle.markMandatory()
        binding.ivNationalIDConfirm.isEnabled = false
        binding.etNationalIdUserInput.hint = getString(R.string.enter_national_id)
        binding.ivNationalIDConfirm.setOnClickListener(this)
        binding.llAge.etDateOfBirth.setOnClickListener(this)
        attachListeners()
        loadPatientEditView()
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.ivNationalIDConfirm -> {
                binding.ivNationalIDConfirm.isEnabled = false
                fetchDataFromNationalId()
            }
            binding.llAge.etDateOfBirth.id -> {
                val yearMonthDate =
                    DateUtils.getYearMonthAndDate(binding.llAge.etDateOfBirth.text.toString())
                openDatePicker(
                    yearMonthDate.first,
                    yearMonthDate.second,
                    yearMonthDate.third
                )
            }
            binding.llAge.etAgeInYears.id -> {
                binding.llAge.etAgeInYears.text?.toString()?.let { age ->
                    if (age.isEmpty())
                        binding.llAge.etDateOfBirth.text = ""
                    else
                        binding.llAge.etDateOfBirth.text = DateUtils.getDOBFromAge(age)
                }
            }
        }
    }

    private fun attachListeners() {
        binding.etNationalIdUserInput.addTextChangedListener { nationalID ->
            binding.ivNationalIDConfirm.isEnabled = true
            formGenerator.hideFormSubmitButton(btnSubmit)
            binding.tvNationalIdErrorMessage.visibility = View.GONE
            if (nationalID.isNullOrEmpty()) {
                viewModel.nationalId.value = null
            } else {
                viewModel.nationalId.value = nationalID.toString()
            }
        }
    }

    private fun loadPatientEditView() {
        binding.llName.tvTitle.text = getString(R.string.first_name)
        binding.llName.tvTitle.markMandatory()
        binding.llName.etUserInput.hint = getString(R.string.enter_first_name)
        binding.llName.ivConfirm.visibility = View.GONE
        binding.llName.tvErrorMessage.visibility = View.GONE

        binding.llLastName.tvTitle.text = getString(R.string.last_name)
        binding.llLastName.tvTitle.markMandatory()
        binding.llLastName.etUserInput.hint = getString(R.string.enter_last_name)
        binding.llLastName.ivConfirm.visibility = View.GONE
        binding.llLastName.tvErrorMessage.visibility = View.GONE

        binding.llGender.tvTitle.text = getString(R.string.gender)
        binding.llGender.tvTitle.markMandatory()
        binding.llGender.rgGroup.orientation = LinearLayout.HORIZONTAL
        binding.llAge.etAgeInYears.inputType = 2
        binding.llAge.tvAge.markMandatory()
        binding.llTobacco.tvTitle.text = getString(R.string.tobacoo_question)
        binding.llTobacco.tvTitle.markMandatory()
        binding.llTobacco.rgGroup.orientation = LinearLayout.HORIZONTAL
        val rbList = arrayListOf("Male", "Female", "Non-Binary")
        createRadioButtonGroup(rbList, binding.llGender.rgGroup)
        val rbTobaccoList = arrayListOf("Yes", "No")
        createRadioButtonGroup(rbTobaccoList, binding.llTobacco.rgGroup)
        binding.llAge.llDateOfBirth.visibility = View.GONE
        binding.llAge.spaceView.visibility = View.GONE
    }

    private fun createRadioButtonGroup(rbList: ArrayList<String>, rgGroup: RadioGroup) {
        rbList.forEach { rbText ->
            val radioButton = RadioButton(requireContext())
            radioButton.text = rbText
            radioButton.tag = rbText.lowercase(Locale.getDefault())
            radioButton.setPadding(20.dp, 0, 20.dp, 0)
            val colorStateList = ColorStateList(
                arrayOf(
                    intArrayOf(-android.R.attr.state_checked),
                    intArrayOf(android.R.attr.state_checked)
                ), intArrayOf(
                    requireContext().getColor(R.color.purple),
                    requireContext().getColor(R.color.purple)
                )
            )

            radioButton.buttonTintList = colorStateList
            radioButton.invalidate()
            radioButton.textSizeSsp = DefinedParams.SSP16
            radioButton.layoutParams = RadioGroup.LayoutParams(
                RadioGroup.LayoutParams.WRAP_CONTENT,
                RadioGroup.LayoutParams.WRAP_CONTENT,
                1f
            )
            radioButton.setTextColor(requireContext().getColor(R.color.navy_blue))
            radioButton.typeface = ResourcesCompat.getFont(requireContext(), R.font.inter_regular)
            rgGroup.addView(radioButton)
        }
    }

    private fun initializeFormGenerator() {
        formGenerator =
            FormGenerator(
                requireContext(),
                binding.llForm,
                resultLauncher,
                this,
                binding.scrollView
            )
        viewModel.fetchWorkFlow(DefinedParams.Assessment)
        viewModel.getRiskEntityList()
    }

    override fun onFormSubmit(resultHashMap: HashMap<String, Any>, serverData: List<FormLayout?>?) {
        if (binding.llPatientEdit.visibility == View.VISIBLE) {
            if (validateAssessmentInput()) {
                viewModel.bioDataMap?.let {
                    resultHashMap.putAll(it)
                }
                processValuesAndProceed(resultHashMap, serverData)
            }
        } else {
            viewModel.bioDataMap?.let {
                resultHashMap.putAll(it)
            }
            processValuesAndProceed(resultHashMap, serverData)
        }

    }

    override fun fieldAction(id: String, value: Any) {

    }

    override fun onBPInstructionClicked(informationList: ArrayList<String>) {
        GeneralInfoDialog.newInstance(
            getString(R.string.bp_check_instructions_line_breaking),
            getString(R.string.bp_measure),
            informationList
        ).show(childFragmentManager, GeneralInfoDialog.TAG)
    }

    override fun onRenderingComplete() {
        formGenerator.hideFormSubmitButton(btnSubmit)
    }

    override fun loadLocalCache(id: String, localDataCache: Any, selectedParent: String?) {
        if(localDataCache is String)
        {
            when(localDataCache) {
                DefinedParams.PHQ4, DefinedParams.PHQ9 -> {
                    viewModel.fetchMentalHealthQuestions(id, localDataCache)
                }
            }
        }
    }

    private fun attachObserver() {
        viewModel.nationalId.observe(viewLifecycleOwner) { nationalID ->
            handleConfirmAction(nationalID)
        }

        viewModel.patientIdDetails.observe(viewLifecycleOwner) { resourceData ->
            when (resourceData.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    autoPopulateDetails(data = resourceData.data)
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
                    Toast.makeText(requireContext(), "Some error occurred", Toast.LENGTH_SHORT).show()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    formGenerator.loadMentalHealthQuestions(resourceState.data)
                }
            }
        }
    }

    private fun handleConfirmAction(nationalID: String?) {
        binding.ivNationalIDConfirm.isEnabled = !nationalID.isNullOrEmpty()
        binding.llPatientInfo.visibility = View.GONE
        binding.llPatientEdit.visibility = View.GONE
        formGenerator.hideFormSubmitButton(btnSubmit)
    }

    private fun autoPopulateDetails(
        data: SearchResponse? = null,
    ) {
        data?.message?.let {
            hidePatientInfoCard()
            formGenerator.showFormSubmitButton(btnSubmit)
            displayNationalIdError(it)
        } ?: kotlin.run {
            data?.let {
                formGenerator.showFormSubmitButton(btnSubmit)
                showPatientInfoCard(data)
            }
        }
    }

    private fun hidePatientInfoCard() {
        binding.llPatientInfo.visibility = View.GONE
        viewModel.bioDataMap = null
    }

    private fun displayNationalIdError(errorText: String?) {
        errorText?.let { _ ->
            binding.tvNationalIdErrorMessage.visibility = View.VISIBLE
            binding.tvNationalIdErrorMessage.text = errorText
            binding.llPatientEdit.visibility = View.VISIBLE
        } ?: run {
            binding.tvNationalIdErrorMessage.visibility = View.GONE
            binding.llPatientEdit.visibility = View.GONE
        }
    }

    private fun showPatientInfoCard(screeningDetailsModel: SearchResponse) {
        val df = DecimalFormat("###.#")
        viewModel.bioDataMap = HashMap()
        binding.llPatientInfo.visibility = View.VISIBLE
        binding.llPatientEdit.visibility = View.GONE

        binding.patientName.tvKey.text = getString(R.string.name)
        var name =""
        screeningDetailsModel.first_name?.let {
            name = it
            viewModel.bioDataMap!![DefinedParams.First_Name] = it
        }

        screeningDetailsModel.last_name?.let {
            name = "$name $it"
            viewModel.bioDataMap!![DefinedParams.Last_Name] = it
        }

        binding.patientName.tvValue.text = name

        screeningDetailsModel.national_id?.let {
            viewModel.bioDataMap!![DefinedParams.National_Id] = it
        }

        binding.gender.tvKey.text = getString(R.string.gender)
        screeningDetailsModel.gender?.let {
            binding.gender.tvValue.text = it
            viewModel.bioDataMap!![DefinedParams.Gender] = it
        }

        binding.dobAge.tvKey.text = getString(R.string.age)
        var date: String? = null
        screeningDetailsModel.date_of_birth?.let { dob ->
            date = DateUtils.convertDateTimeToDate(
                dob,
                DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                DateUtils.DATE_FORMAT_ddMMyy
            )
        }
        screeningDetailsModel.age?.let { age ->
            date?.let {
                date = "${df.format(date)} - $age"
            } ?: kotlin.run {
                date = df.format(age)
            }
            val ageMap = HashMap<String, Any>()
            ageMap[DefinedParams.Age] = age
            viewModel.bioDataMap!![DefinedParams.DOB_Details] = ageMap
        }
        screeningDetailsModel.is_regular_smoker?.let {
            viewModel.bioDataMap!![DefinedParams.is_regular_smoker] = it
        }

        screeningDetailsModel._id?.let {
            viewModel.bioDataMap!![DefinedParams.patient_track_id] = it
        }

        binding.dobAge.tvValue.text = date
    }

    private fun loadListeners() {
        binding.llGender.rgGroup.setOnCheckedChangeListener { rgGroup, checkedId ->
            rgGroup.children.iterator().forEach {
                val child = it as RadioButton
                if (child.id == checkedId) {
                    child.typeface = ResourcesCompat.getFont(requireContext(), R.font.inter_bold)
                    child.setTextColor(requireContext().getColor(R.color.purple))
                } else {
                    child.typeface = ResourcesCompat.getFont(requireContext(), R.font.inter_regular)
                    child.setTextColor(requireContext().getColor(R.color.navy_blue))
                }
            }
        }
    }

    private fun fetchDataFromNationalId() {
        binding.etNationalIdUserInput.text?.toString()?.let {
            if (it.isNotEmpty()) {
                viewModel.searchPatient(it.trim())
            }
        }
    }

    private fun openDatePicker(
        year: Int? = null,
        month: Int? = null,
        date: Int? = null
    ) {
        ViewUtil.showDatePicker(
            context = requireContext(),
            disableFutureDate = true,
            year = year, month = month, date = date
        ) { _, mYear, mMonth, mDayOfMonth ->
            val stringDate = "$mDayOfMonth-$mMonth-$mYear"
            val parsedDate = DateUtils.getDatePatternDDMMYYYY().parse(stringDate)
            parsedDate?.let {
                isDOBNeedToChange = false
                binding.llAge.etDateOfBirth.text = DateUtils.getDatePatternDDMMYY().format(it)
                binding.llAge.etAgeInYears.setText(DateUtils.getAge(stringDate))
            }
        }
    }

    private fun validateAssessmentInput(): Boolean {
        var isValidData = true
        viewModel.bioDataMap = HashMap()
        val nationalId = binding.etNationalIdUserInput.text
        if (nationalId.isNullOrEmpty()) {
            showErrorMessage(
                getString(R.string.default_user_input_error),
                binding.tvNationalIdErrorMessage,
                binding.tvNationIdTitle
            )
            isValidData = false
        } else {
            viewModel.bioDataMap!![DefinedParams.National_Id] = nationalId.toString()
            hideErrorMessage(binding.tvNationalIdErrorMessage)
        }

        if (binding.llPatientEdit.visibility == View.VISIBLE) {
            var isValid: Boolean =
                binding.llName.etUserInput.text?.toString()?.isNotEmpty() ?: false
            if (isValid) {
                viewModel.bioDataMap!![DefinedParams.First_Name] =
                    binding.llName.etUserInput.text.toString()
                hideErrorMessage(binding.llName.tvErrorMessage)
            } else {
                isValidData = false
                showErrorMessage(
                    getString(R.string.default_user_input_error),
                    binding.llName.tvErrorMessage
                )
            }
            isValid = binding.llLastName.etUserInput.text?.toString()?.isNotEmpty() ?: false

            if (isValid) {
                viewModel.bioDataMap!![DefinedParams.Last_Name] =
                    binding.llLastName.etUserInput.text.toString()
                hideErrorMessage(binding.llLastName.tvErrorMessage)
            } else {
                isValidData = false
                showErrorMessage(
                    getString(R.string.default_user_input_error),
                    binding.llLastName.tvErrorMessage
                )
            }

            isValid = binding.llGender.rgGroup.checkedRadioButtonId > 0
            if (isValid) {
                viewModel.bioDataMap!![DefinedParams.Gender] =
                    getRadioButtonText(binding.llGender.rgGroup)
                hideErrorMessage(binding.llGender.tvErrorMessage)
            } else {
                isValidData = false
                showErrorMessage(
                    getString(R.string.default_user_input_error),
                    binding.llGender.tvErrorMessage
                )
            }
            isValid = binding.llAge.etDateOfBirth.text?.toString()?.isNotEmpty() ?: false
            isValid = binding.llAge.etAgeInYears.text?.toString()?.isNotEmpty() ?: isValid
            if (isValid) {
                val ageMap = HashMap<String, Any>()
                ageMap[DefinedParams.DateOfBirth] = binding.llAge.etDateOfBirth.text.toString()
                ageMap[DefinedParams.Age] =
                    binding.llAge.etAgeInYears.text.toString().toDouble()
                viewModel.bioDataMap!![DefinedParams.DOB_Details] = ageMap
                hideErrorMessage(binding.llAge.tvErrorMessage)
            } else {
                isValidData = false
                showErrorMessage(
                    getString(R.string.default_user_input_error),
                    binding.llAge.tvErrorMessage
                )
            }

            isValid = binding.llTobacco.rgGroup.checkedRadioButtonId > 0
            if (isValid) {
                viewModel.bioDataMap!![DefinedParams.is_regular_smoker] =
                    getRadioButtonText(binding.llTobacco.rgGroup)
                hideErrorMessage(binding.llTobacco.tvErrorMessage)
            } else {
                isValidData = false
                showErrorMessage(
                    getString(R.string.default_user_input_error),
                    binding.llTobacco.tvErrorMessage
                )
            }

        }

        return isValidData
    }

    private fun showErrorMessage(message: String, view: TextView, titleView: TextView? = null) {
        titleView?.let { title ->
            scrollToView(binding.scrollView, title)
        }
        view.visibility = View.VISIBLE
        view.text = message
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

    private fun hideErrorMessage(view: TextView) {
        view.visibility = View.GONE
    }

    private fun getRadioButtonText(radioGroup: RadioGroup): String {
        val radiobutton = radioGroup.findViewById<RadioButton>(radioGroup.checkedRadioButtonId)
        return radiobutton.tag.toString()
    }

    private fun processValuesAndProceed(
        resultHashMap: HashMap<String, Any>,
        serverData: List<FormLayout?>?
    ) {
        val map = HashMap<String, Any>()
        map.putAll(resultHashMap)
        CommonUtils.processLastMealTime(map)
        CommonUtils.calculateBloodGlucose(map, formGenerator)
        CommonUtils.calculateBMI(map)
        CommonUtils.calculateAverageBloodPressure(requireContext(), map)
        viewModel.patientIdDetails.value?.data?.let { searchResponse ->
            calculateProvisionalDiagnosis(map, searchResponse.is_confirm_diagnosis,
                formGenerator.getSystolicAverage(), formGenerator.getDiastolicAverage(),
                formGenerator.getFbsBloodGlucose(), formGenerator.getRbsBloodGlucose())
        }
        formGenerator.setPhQ4Score(CommonUtils.calculatePHQ4Score(map))
        SecuredPreference.getSelectedSiteEntity()?.apply {
            id.let {
                map[DefinedParams.Site] = it
                calculateCVDRiskFactor(map)
                try {
                    val result = serverData?.let {
                        FormResultGenerator().groupValuesAsMap(
                            context = requireContext(),
                            serverData = it,
                            map
                        )
                    }
                    result?.let { groupedMap ->
                        StringConverter.convertGivenMapToString(groupedMap)?.let {
                            val rootJson: JsonObject = JsonParser().parse(it).asJsonObject
                            viewModel.createPatientAssessment(rootJson)
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    private fun calculateCVDRiskFactor(map: HashMap<String, Any>) {
        if (map.containsKey(DefinedParams.BMI) && viewModel.list.isNotEmpty()) {
            val riskFactor = CommonUtils.calculateRiskFactor(
                map,
                viewModel.list,
                (map[DefinedParams.BMI] as Int),
                formGenerator.getSystolicAverage()
            )

            riskFactor?.let { riskFactorMap ->
                map[DefinedParams.CVD_Risk_Score] =
                    riskFactorMap[DefinedParams.CVD_Risk_Score] as Int
                map[DefinedParams.CVD_Risk_Score_Display] =
                    riskFactorMap[DefinedParams.CVD_Risk_Score_Display] as String
                map[DefinedParams.CVD_Risk_Level] =
                    riskFactorMap[DefinedParams.CVD_Risk_Level] as String
            }
        }
    }

}
