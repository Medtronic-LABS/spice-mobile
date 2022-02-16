package com.mdtlabs.ncd.ui.assessment

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Point
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.ViewParent
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.children
import androidx.core.widget.NestedScrollView
import androidx.core.widget.addTextChangedListener
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.appextensions.dp
import com.mdtlabs.ncd.appextensions.markMandatory
import com.mdtlabs.ncd.appextensions.textSizeSsp
import com.mdtlabs.ncd.common.DateUtils
import com.mdtlabs.ncd.common.ViewUtil
import com.mdtlabs.ncd.data.model.ScreeningDetailsModel
import com.mdtlabs.ncd.data.ui.BPModel
import com.mdtlabs.ncd.databinding.ActivityAssessmentBinding
import com.mdtlabs.ncd.formgeneration.FormGenerator
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.formgeneration.formsupport.ValidationUIModel
import com.mdtlabs.ncd.formgeneration.listener.FormEventListener
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AssessmentActivity : BaseActivity(), View.OnClickListener, FormEventListener {

    lateinit var binding: ActivityAssessmentBinding

    private val viewModel: AssessmentViewModel by viewModels()

    private var isDOBNeedToChange: Boolean = true

    private lateinit var formGenerator: FormGenerator


    private var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val data: Intent? = result.data
                data?.let { resultIntent ->
                    formGenerator.onSpinnerActivityResult(resultIntent)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAssessmentBinding.inflate(layoutInflater)
        setMainContentView(binding.root, true, getString(R.string.assessment))
        initializeView()
        initializeFormGenerator()
        attachObserver()
        loadListeners()
    }

    private fun initializeFormGenerator() {
        formGenerator =
            FormGenerator(this, binding.llForm, resultLauncher, this, binding.scrollView)
        viewModel.fetchWorkFlow(DefinedParams.Assessment)
    }

    private fun loadListeners() {
        binding.llGender.rgGroup.setOnCheckedChangeListener { rgGroup, checkedId ->
            rgGroup.children.iterator().forEach {
                val child = it as RadioButton
                if (child.id == checkedId) {
                    child.typeface = ResourcesCompat.getFont(this, R.font.inter_bold)
                    child.setTextColor(getColor(R.color.purple))
                } else {
                    child.typeface = ResourcesCompat.getFont(this, R.font.inter_regular)
                    child.setTextColor(getColor(R.color.navy_blue))
                }
            }
        }
    }

    private fun attachObserver() {
        viewModel.nationalId.observe(this) { nationalID ->
            handleConfirmAction(nationalID)
        }

        viewModel.nationalIdDetails.observe(this) { resourceData ->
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
        viewModel.patientIdDetails.observe(this) { resourceData ->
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
        viewModel.formResponseLiveData.observe(this) { resourceState ->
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
    }

    private fun autoPopulateDetails(
        data: ScreeningDetailsModel? = null,
    ) {
        data?.message?.let {
            hidePatientInfoCard()
            displayNationalIdError(it)
        } ?: kotlin.run {
            data?.let {
                showPatientInfoCard(data)
            }
        }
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

    private fun openDatePicker(
        year: Int? = null,
        month: Int? = null,
        date: Int? = null
    ) {
        ViewUtil.showDatePicker(
            context = this,
            disableFutureDate = true,
            year = year, month = month, date = date
        ) { _, year, month, dayOfMonth ->
            val stringDate = "$dayOfMonth-$month-$year"
            val parsedDate = DateUtils.getDatePatternDDMMYYYY().parse(stringDate)
            parsedDate?.let {
                isDOBNeedToChange = false
                binding.llAge.etDateOfBirth.text = DateUtils.getDatePatternDDMMYY().format(it)
                binding.llAge.etAgeInYears.setText(DateUtils.getAge(stringDate))
            }
        }
    }

    private fun initializeView() {
        binding.tvNationIdTitle.markMandatory()
        binding.ivNationalIDConfirm.isEnabled = false
        binding.etNationalIdUserInput.hint = getString(R.string.enter_national_id)
        binding.ivNationalIDConfirm.setOnClickListener(this)
        attachListeners()
        loadPatientEditView()
    }

    private fun loadPatientEditView() {
        binding.llName.tvTitle.text = getString(R.string.name)
        binding.llName.etUserInput.hint = getString(R.string.enter_name)
        binding.llName.ivConfirm.visibility = View.GONE
        binding.llName.tvErrorMessage.visibility = View.GONE
        binding.llGender.tvTitle.text = getString(R.string.gender)
        binding.llGender.rgGroup.orientation = LinearLayout.HORIZONTAL
        binding.llAge.etAgeInYears.inputType = 2

        val rbList = arrayListOf("Male", "Female", "Non-Binary")
        rbList.forEach { rbText ->
            val radioButton = RadioButton(this)
            radioButton.text = rbText
            radioButton.setPadding(20.dp, 0, 20.dp, 0)
            val colorStateList = ColorStateList(
                arrayOf(
                    intArrayOf(-android.R.attr.state_checked),
                    intArrayOf(android.R.attr.state_checked)
                ), intArrayOf(
                    getColor(R.color.purple),
                    getColor(R.color.purple)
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
            radioButton.setTextColor(getColor(R.color.navy_blue))
            radioButton.typeface = ResourcesCompat.getFont(this, R.font.inter_regular)
            binding.llGender.rgGroup.addView(radioButton)
        }


    }

    private fun attachListeners() {
        binding.etNationalIdUserInput.addTextChangedListener { nationalID ->
            binding.ivNationalIDConfirm.isEnabled = true
            binding.tvNationalIdErrorMessage.visibility = View.GONE
            if (nationalID.isNullOrEmpty()) {
                viewModel.nationalId.value = null
            } else {
                viewModel.nationalId.value = nationalID.toString()
            }
        }
    }

    private fun handleConfirmAction(nationalID: String?) {
        binding.ivNationalIDConfirm.isEnabled = !nationalID.isNullOrEmpty()
        binding.llPatientInfo.visibility = View.GONE
        binding.llPatientEdit.visibility = View.GONE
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

    private fun fetchDataFromNationalId() {
        binding.etNationalIdUserInput.text?.toString()?.let {
            if (it.isNotEmpty()) {
                viewModel.searchPatient(it.trim())
            }
        }
    }

    private fun validateAssessmentInput() {
        val nationalId = binding.etNationalIdUserInput.text
        if (nationalId.isNullOrEmpty()) {
            showErrorMessage(
                getString(R.string.default_user_input_error),
                binding.tvNationalIdErrorMessage,
                binding.tvNationIdTitle
            )
        } else {
            hideErrorMessage(binding.tvNationalIdErrorMessage)
        }

        if (binding.llPatientEdit.visibility == View.VISIBLE) {
            var isValid = true

            isValid = binding.llName.etUserInput.text?.toString()?.isNotEmpty() ?: false
            if (isValid)
                hideErrorMessage(binding.llName.tvErrorMessage)
            else {
                showErrorMessage(
                    getString(R.string.default_user_input_error),
                    binding.llName.tvErrorMessage
                )
            }

            isValid = binding.llGender.rgGroup.checkedRadioButtonId > 0
            if (isValid)
                hideErrorMessage(binding.llGender.tvErrorMessage)
            else
                showErrorMessage(
                    getString(R.string.default_user_input_error),
                    binding.llGender.tvErrorMessage
                )

            isValid = binding.llAge.etDateOfBirth.text?.toString()?.isNotEmpty() ?: false
            isValid = binding.llAge.etAgeInYears.text?.toString()?.isNotEmpty() ?: isValid
            if (isValid)
                hideErrorMessage(binding.llAge.tvErrorMessage)
            else
                showErrorMessage(
                    getString(R.string.default_user_input_error),
                    binding.llAge.tvErrorMessage
                )
        }
    }

    private fun hideErrorMessage(view: TextView) {
        view.visibility = View.GONE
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

    private fun checkValidBpInput(list: ArrayList<BPModel>): ValidationUIModel {
        list.forEach {
            if (it.diastolic == null || it.systolic == null || it.pulse == null) {
                return ValidationUIModel(false)
            } else {
                val minValue = 50
                val maxValue = 300
                val pulseMinValue = 35
                val pulseMaxValue = 300
                minValue.let { _ ->
                    if (it.diastolic!! < minValue || it.systolic!! < minValue) {
                        return ValidationUIModel(
                            false,
                            getString(
                                R.string.systolic_diastolic_min_validation,
                                minValue.toString()
                            )
                        )
                    }
                }
                maxValue.let { _ ->
                    if (it.diastolic!! > maxValue || it.systolic!! > maxValue) {
                        return ValidationUIModel(
                            false,
                            getString(
                                R.string.systolic_diastolic_max_validation,
                                maxValue.toString()
                            )
                        )
                    }
                }

                if (it.diastolic!! > it.systolic!!) {
                    return ValidationUIModel(
                        false,
                        getString(R.string.systolic_greater_than_diastolic)
                    )
                }

                pulseMinValue.let { _ ->
                    if (it.pulse!! < pulseMinValue) {
                        return ValidationUIModel(
                            false,
                            getString(R.string.pulse_min_validation, pulseMinValue.toString())
                        )
                    }
                }
                pulseMaxValue.let { _ ->
                    if (it.pulse!! > pulseMaxValue) {
                        return ValidationUIModel(
                            false,
                            getString(R.string.pulse_max_validation, pulseMaxValue.toString())
                        )
                    }
                }

            }
        }
        return ValidationUIModel(true)
    }

    private fun showPatientInfoCard(screeningDetailsModel: ScreeningDetailsModel) {
        binding.llPatientInfo.visibility = View.VISIBLE
        binding.llPatientEdit.visibility = View.GONE

        binding.patientName.tvKey.text = getString(R.string.name)
        screeningDetailsModel.first_name?.let {
            binding.patientName.tvValue.text = it
        }

        binding.gender.tvKey.text = getString(R.string.gender)
        screeningDetailsModel.gender?.let {
            binding.gender.tvValue.text = it
        }

        binding.dobAge.tvKey.text = getString(R.string.dob_age)
        var date: String? = null
        screeningDetailsModel.date_of_birth?.let { dob ->
            date = DateUtils.convertDateToString(dob)
        }
        screeningDetailsModel.age?.let { age ->
            date?.let {
                date = "$date - $age"
            } ?: kotlin.run {
                date = "$age"
            }
        }
        binding.dobAge.tvValue.text = date
    }

    private fun hidePatientInfoCard() {
        binding.llPatientInfo.visibility = View.GONE
    }

    override fun onFormSubmit(resultHashMap: HashMap<String, Any>) {

    }

    override fun fieldAction(id: String, value: Any) {

    }

    override fun onBPInstructionClicked(informationList: ArrayList<String>) {

    }


}