package com.mdtlabs.ncd.ui.assessment

import android.graphics.Point
import android.os.Bundle
import android.text.InputFilter
import android.view.View
import android.view.ViewGroup
import android.view.ViewParent
import android.widget.TextView
import androidx.activity.viewModels
import androidx.core.widget.NestedScrollView
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.Observer
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.appextensions.markMandatory
import com.mdtlabs.ncd.data.ui.BPModel
import com.mdtlabs.ncd.databinding.ActivityAssessmentBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.formgeneration.formsupport.ValidationUIModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AssessmentActivity : BaseActivity(), View.OnClickListener {

    lateinit var binding: ActivityAssessmentBinding

    private val viewModel: AssessmentViewModel by viewModels()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAssessmentBinding.inflate(layoutInflater)
        setMainContentView(binding.root, true, getString(R.string.assessment))
        initializeView()
        attachObserver()
    }

    private fun attachObserver() {
        viewModel.nationalId.observe(this, Observer { nationalID ->
            handleConfirmAction(nationalID)
        })
    }

    private fun initializeView() {
        binding.tvNationIdTitle.markMandatory()
        binding.ivNationalIDConfirm.isEnabled = false
        binding.assessmentTimeLayout.tvTitle.text = getString(R.string.time_last_meal)
        binding.bloodGlucoseLayout.etUserInput.hint = getString(R.string.enter_bool_glucose_reading)
        binding.bloodGlucoseLayout.tvTitle.text = getString(R.string.blood_glucose_with_unit)
        binding.hba1cLayout.etUserInput.hint = getString(R.string.enter_hbA1c_reading)
        binding.etNationalIdUserInput.hint = getString(R.string.enter_national_id)
        binding.hba1cLayout.tvTitle.text = getString(R.string.hba1c)
        binding.btnSubmitLayout.actionButton.text = getString(R.string.fp_submit)
        binding.btnSubmitLayout.actionButton.setOnClickListener(this)
        binding.ivNationalIDConfirm.setOnClickListener(this)
        handleBPView()
        enableDisableTimeView(false)
        handleBloodGlucoseView()
        attachListeners()
    }

    private fun attachListeners() {
        binding.etNationalIdUserInput.addTextChangedListener { nationalID ->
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
    }

    private fun handleBloodGlucoseView() {
        binding.bloodGlucoseLayout.etUserInput.addTextChangedListener {
            if (it.isNullOrEmpty()) {
                enableDisableTimeView(false)
            } else {
                enableDisableTimeView(true)
            }
        }

    }

    private fun enableDisableTimeView(status: Boolean) {
        binding.assessmentTimeLayout.etHour.isEnabled = status
        binding.assessmentTimeLayout.etMinute.isEnabled = status
        binding.assessmentTimeLayout.rbToday.isEnabled = status
        binding.assessmentTimeLayout.rbYesterday.isEnabled = status
        binding.assessmentTimeLayout.amBtn.isEnabled = status
        binding.assessmentTimeLayout.pmBtn.isEnabled = status
    }


    private fun handleBPView() {
        binding.BPLayout.tvSnoReadingTwo.isEnabled = false
        binding.BPLayout.etSystolicTwo.isEnabled = false
        binding.BPLayout.etDiastolicTwo.isEnabled = false
        binding.BPLayout.etPulseTwo.isEnabled = false
        binding.BPLayout.separatorRowTwo.isEnabled = false
        binding.BPLayout.tvSnoReadingThree.isEnabled = false
        binding.BPLayout.etSystolicThree.isEnabled = false
        binding.BPLayout.etDiastolicThree.isEnabled = false
        binding.BPLayout.etPulseThree.isEnabled = false
        binding.BPLayout.separatorRowThree.isEnabled = false
        binding.BPLayout.bpReadingThree.visibility = View.VISIBLE
        viewModel.list = DefinedParams.getEmptyBPReading(3)
        val inputFilter = arrayListOf<InputFilter>()
        inputFilter.add(InputFilter.LengthFilter(3))
        if (inputFilter.isNotEmpty()) {
            binding.BPLayout.etSystolicOne.filters = inputFilter.toTypedArray()
            binding.BPLayout.etDiastolicOne.filters = inputFilter.toTypedArray()
            binding.BPLayout.etPulseOne.filters = inputFilter.toTypedArray()
            binding.BPLayout.etSystolicTwo.filters = inputFilter.toTypedArray()
            binding.BPLayout.etDiastolicTwo.filters = inputFilter.toTypedArray()
            binding.BPLayout.etPulseTwo.filters = inputFilter.toTypedArray()
            binding.BPLayout.etSystolicThree.filters = inputFilter.toTypedArray()
            binding.BPLayout.etDiastolicThree.filters = inputFilter.toTypedArray()
            binding.BPLayout.etPulseThree.filters = inputFilter.toTypedArray()
        }
        binding.BPLayout.etSystolicOne.addTextChangedListener {
            viewModel.list?.let { list ->
                checkInputsAndEnableNextField(binding.BPLayout.tvSnoReading.text, list)
            }
        }
        binding.BPLayout.etDiastolicOne.addTextChangedListener {
            viewModel.list?.let { list ->
                checkInputsAndEnableNextField(binding.BPLayout.tvSnoReading.text, list)
            }
        }
        binding.BPLayout.etPulseOne.addTextChangedListener {
            viewModel.list?.let { list ->
                checkInputsAndEnableNextField(binding.BPLayout.tvSnoReading.text, list)
            }
        }

        binding.BPLayout.etSystolicTwo.addTextChangedListener {
            viewModel.list?.let { list ->
                checkInputsAndEnableNextField(binding.BPLayout.tvSnoReadingTwo.text, list)
            }
        }
        binding.BPLayout.etDiastolicTwo.addTextChangedListener {
            viewModel.list?.let { list ->
                checkInputsAndEnableNextField(binding.BPLayout.tvSnoReadingTwo.text, list)
            }
        }
        binding.BPLayout.etPulseTwo.addTextChangedListener {
            viewModel.list?.let { list ->
                checkInputsAndEnableNextField(binding.BPLayout.tvSnoReadingTwo.text, list)
            }
        }
        binding.BPLayout.etSystolicThree.addTextChangedListener {
            viewModel.list?.let { list ->
                checkInputsAndEnableNextField(binding.BPLayout.tvSnoReadingThree.text, list)
            }
        }
        binding.BPLayout.etDiastolicThree.addTextChangedListener {
            viewModel.list?.let { list ->
                checkInputsAndEnableNextField(binding.BPLayout.tvSnoReadingThree.text, list)
            }
        }
        binding.BPLayout.etPulseThree.addTextChangedListener {
            viewModel.list?.let { list ->
                checkInputsAndEnableNextField(binding.BPLayout.tvSnoReadingThree.text, list)
            }
        }
    }

    private fun checkInputsAndEnableNextField(
        text: CharSequence,
        list: ArrayList<BPModel>
    ) {
        when (text) {
            getString(R.string.sno_1) -> {
                val systolicReadingOne = binding.BPLayout.etSystolicOne.text?.toString()
                val diastolicReadingOne = binding.BPLayout.etDiastolicOne.text?.toString()
                val pulseReadingOne = binding.BPLayout.etPulseOne.text?.toString()
                if (list.size > 0) {
                    val model = list[0]
                    model.systolic = systolicReadingOne?.toDoubleOrNull()
                    model.diastolic = diastolicReadingOne?.toDoubleOrNull()
                    model.pulse = pulseReadingOne?.toDoubleOrNull()
                }
                if (!systolicReadingOne.isNullOrEmpty() && !diastolicReadingOne.isNullOrEmpty() && !pulseReadingOne.isNullOrEmpty()) {
                    binding.BPLayout.tvSnoReadingTwo.isEnabled = true
                    binding.BPLayout.etSystolicTwo.isEnabled = true
                    binding.BPLayout.etDiastolicTwo.isEnabled = true
                    binding.BPLayout.etPulseTwo.isEnabled = true
                    binding.BPLayout.separatorRowTwo.isEnabled = true
                }

            }

            getString(R.string.sno_2) -> {
                val systolicReading = binding.BPLayout.etSystolicTwo.text?.toString()
                val diastolicReading = binding.BPLayout.etDiastolicTwo.text?.toString()
                val pulseReading = binding.BPLayout.etPulseTwo.text?.toString()
                if (list.size > 1) {
                    val model = list[1]
                    model.systolic = systolicReading?.toDoubleOrNull()
                    model.diastolic = diastolicReading?.toDoubleOrNull()
                    model.pulse = pulseReading?.toDoubleOrNull()
                }
                if (!systolicReading.isNullOrEmpty() && !diastolicReading.isNullOrEmpty() && !pulseReading.isNullOrEmpty()) {
                    binding.BPLayout.tvSnoReadingThree.isEnabled = true
                    binding.BPLayout.etSystolicThree.isEnabled = true
                    binding.BPLayout.etDiastolicThree.isEnabled = true
                    binding.BPLayout.etPulseThree.isEnabled = true
                    binding.BPLayout.separatorRowThree.isEnabled = true
                }
            }
            getString(R.string.sno_3) -> {
                val systolicReading = binding.BPLayout.etSystolicThree.text?.toString()
                val diastolicReading = binding.BPLayout.etDiastolicThree.text?.toString()
                val pulseReading = binding.BPLayout.etPulseThree.text?.toString()
                if (list.size > 2) {
                    val model = list[2]
                    model.systolic = systolicReading?.toDoubleOrNull()
                    model.diastolic = diastolicReading?.toDoubleOrNull()
                    model.pulse = pulseReading?.toDoubleOrNull()
                }
            }

        }
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            binding.btnSubmitLayout.actionButton.id -> {
                validateAssessmentInput()
            }
            R.id.ivNationalIDConfirm -> {
                binding.ivNationalIDConfirm.isEnabled = false
                showPatientInfoCard()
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
        viewModel.list?.let {
            val validationBPResultModel = checkValidBpInput(it)
            if (validationBPResultModel.status) {
                hideErrorMessage(binding.BPLayout.tvErrorMessage)
            } else {
                showErrorMessage(
                    validationBPResultModel.message ?: getString(R.string.default_user_input_error),
                    binding.BPLayout.tvErrorMessage,
                    binding.BPLayout.tvInstructionBloodPressure
                )
            }
        } ?: kotlin.run {
            showErrorMessage(
                getString(R.string.default_user_input_error),
                binding.BPLayout.tvErrorMessage,
                binding.BPLayout.tvInstructionBloodPressure
            )
        }

        val bloodGlucose = binding.bloodGlucoseLayout.etUserInput.text
        if (!bloodGlucose.isNullOrEmpty()) {
            if (binding.assessmentTimeLayout.radioGrpDate.checkedRadioButtonId != -1) {
                val hour = binding.assessmentTimeLayout.etHour.text
                val minute = binding.assessmentTimeLayout.etMinute.text
                if (hour.isNullOrEmpty() || minute.isNullOrEmpty()) {
                    showErrorMessage(
                        getString(R.string.default_user_input_error),
                        binding.assessmentTimeLayout.tvErrorMessage
                    )
                } else {
                    if (binding.assessmentTimeLayout.timeRadioGroup.checkedRadioButtonId != -1) {
                        if (((hour.toString()).toInt() > DefinedParams.MaxHourLimit) ||
                            ((minute.toString()).toInt() > DefinedParams.MaxMinutesLimit)
                        ) {
                            showErrorMessage(
                                getString(R.string.default_user_input_error),
                                binding.assessmentTimeLayout.tvErrorMessage
                            )
                        } else
                            hideErrorMessage(binding.assessmentTimeLayout.tvErrorMessage)
                    } else {
                        showErrorMessage(
                            getString(R.string.default_user_input_error),
                            binding.assessmentTimeLayout.tvErrorMessage
                        )
                    }
                }
            } else {
                showErrorMessage(
                    getString(R.string.default_user_input_error),
                    binding.assessmentTimeLayout.tvErrorMessage
                )
            }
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

    private fun showPatientInfoCard() {
        binding.llPatientInfo.visibility = View.VISIBLE
        binding.patientName.tvKey.text = getString(R.string.name)
        binding.patientName.tvValue.text = getString(R.string.name)
        binding.gender.tvValue.text = getString(R.string.gender)
        binding.gender.tvKey.text = getString(R.string.gender)
        binding.dobAge.tvValue.text = getString(R.string.dob_age)
        binding.dobAge.tvKey.text = getString(R.string.dob_age)
    }

    private fun hidePatientInfoCard() {
        binding.llPatientInfo.visibility = View.GONE
    }


}