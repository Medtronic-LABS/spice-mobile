package com.medtroniclabs.spice.ui.medicalreview.dialog

import android.app.DatePickerDialog
import android.os.Build
import android.os.Bundle
import android.view.*
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.markMandatory
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.DateUtils
import com.medtroniclabs.spice.common.Validator
import com.medtroniclabs.spice.common.ViewUtil
import com.medtroniclabs.spice.data.ui.BPModel
import com.medtroniclabs.spice.databinding.FragmentBloodPressureVitalsBinding
import com.medtroniclabs.spice.formgeneration.FormGenerator
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.formgeneration.model.FormLayout
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.AssessmentReadingViewModel
import java.util.HashMap


class BloodPressureVitalsDialog : DialogFragment(), View.OnClickListener {

    private lateinit var binding: FragmentBloodPressureVitalsBinding
    private var datePickerDialog: DatePickerDialog? = null
    private val viewModel: AssessmentReadingViewModel by activityViewModels()
    private var heightEt: FormLayout? = null
    private var weightEt: FormLayout? = null
    private var bpLogEt: FormLayout? = null
    private val resultHashMap = HashMap<String, Any>()
    private var formGenerator:FormGenerator? = null

    companion object{
        val TAG = "BloodPressureVitalsDialog"
        fun newInstance():BloodPressureVitalsDialog{
            return BloodPressureVitalsDialog()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = FragmentBloodPressureVitalsBinding.inflate(inflater, container, false)
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        window?.attributes?.apply {
            width = WindowManager.LayoutParams.MATCH_PARENT
            height = WindowManager.LayoutParams.MATCH_PARENT
            gravity = Gravity.CENTER
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window?.setDecorFitsSystemWindows(false)
        }
        binding.root.setOnApplyWindowInsetsListener { _, windowInsets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val imeHeight = windowInsets.getInsets(WindowInsets.Type.ime()).bottom
                binding.root.setPadding(0, 0, 0, imeHeight)
                windowInsets.getInsets(WindowInsets.Type.ime() or WindowInsets.Type.systemGestures())
            }
            windowInsets
        }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        isCancelable =false
        viewModel.fetchWorkFlow(DefinedParams.Assessment)
        setupView()
        attachObservers()
        setClickListeners()
    }

    private fun attachObservers() {
        viewModel.formResponseLiveData.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                }
                ResourceState.ERROR -> {
                }
                ResourceState.SUCCESS -> {
                    val formList = resourceState.data?.formLayout
                    formList?.let {
                        heightEt = it.find { formLayout ->
                            formLayout.id == DefinedParams.Height
                        }
                        weightEt = it.find { formLayout ->
                            formLayout.id == DefinedParams.Weight
                        }
                        bpLogEt = it.find {formLayout ->
                            formLayout.id == DefinedParams.BPLog_Details
                        }
                        populateFields()
                    }
                }
            }
        }
    }

    private fun populateFields() {
        heightEt?.let {heightEt ->
            binding.tvHeight.text = heightEt.title
            heightEt.hint?.let { hint ->
                binding.tvHeight.hint = hint
            }
        }
        weightEt?.let {weightEt->
            binding.tvWeight.text = weightEt.title
            weightEt.hint?.let {hint ->
                binding.tvWeight.hint = hint
            }
        }
        binding.tvHeight.markMandatory()
        binding.tvWeight.markMandatory()
    }

    private fun setClickListeners() {
        binding.labelHeader.ivClose.safeClickListener(this)
        binding.etAssessmentDate.safeClickListener(this)
        binding.btnAddNew.safeClickListener(this)
        binding.btnAddReading.safeClickListener(this)
    }

    private fun setupView() {
        binding.tvAssessmentDate.markMandatory()
        binding.llBpReading.apply {
            instructionsLayout.visibility = View.GONE
            tvSnoReadingTwo.isEnabled = false
            etSystolicTwo.isEnabled = false
            etDiastolicTwo.isEnabled = false
            etPulseTwo.isEnabled = false
            separatorRowTwo.isEnabled = false
            tvSnoReadingThree.isEnabled = false
            etSystolicThree.isEnabled = false
            etDiastolicThree.isEnabled = false
            etPulseThree.isEnabled = false
            separatorRowThree.isEnabled = false
        }

        val list = DefinedParams.getEmptyBPReading(bpLogEt?.totalCount ?: 2)
        resultHashMap[DefinedParams.BPLog_Details] = list
        if (list.size > 2) {
            binding.llBpReading.bpReadingThree.visibility = View.VISIBLE
        } else {
            binding.llBpReading.bpReadingThree.visibility = View.GONE
        }

        binding.llBpReading.etSystolicOne.addTextChangedListener {
            checkInputsAndEnableNextField(binding.llBpReading.tvSnoReading.text, binding, list)
        }
        binding.llBpReading.etDiastolicOne.addTextChangedListener {
            checkInputsAndEnableNextField(binding.llBpReading.tvSnoReading.text, binding, list)
        }
        binding.llBpReading.etPulseOne.addTextChangedListener {
            checkInputsAndEnableNextField(binding.llBpReading.tvSnoReading.text, binding, list)
        }

        binding.llBpReading.etSystolicTwo.addTextChangedListener {
            checkInputsAndEnableNextField(binding.llBpReading.tvSnoReadingTwo.text, binding, list)
        }
        binding.llBpReading.etDiastolicTwo.addTextChangedListener {
            checkInputsAndEnableNextField(binding.llBpReading.tvSnoReadingTwo.text, binding, list)
        }
        binding.llBpReading.etPulseTwo.addTextChangedListener {
            checkInputsAndEnableNextField(binding.llBpReading.tvSnoReadingTwo.text, binding, list)
        }
        binding.llBpReading.etSystolicThree.addTextChangedListener {
            checkInputsAndEnableNextField(binding.llBpReading.tvSnoReadingThree.text, binding, list)
        }
        binding.llBpReading.etDiastolicThree.addTextChangedListener {
            checkInputsAndEnableNextField(binding.llBpReading.tvSnoReadingThree.text, binding, list)
        }
        binding.llBpReading.etPulseThree.addTextChangedListener {
            checkInputsAndEnableNextField(binding.llBpReading.tvSnoReadingThree.text, binding, list)
        }
    }

    private fun checkInputsAndEnableNextField(text: CharSequence?, binding: FragmentBloodPressureVitalsBinding, list: ArrayList<BPModel>) {
        if (text == getString(R.string.sno_1)) {
            val systolicReadingOne = binding.llBpReading.etSystolicOne.text?.toString()
            val diastolicReadingOne = binding.llBpReading.etDiastolicOne.text?.toString()
            val pulseReadingOne = binding.llBpReading.etPulseOne.text?.toString()
            if (list.size > 0) {
                val model = list[0]
                model.systolic = systolicReadingOne?.toDoubleOrNull()
                model.diastolic = diastolicReadingOne?.toDoubleOrNull()
                model.pulse = pulseReadingOne?.toDoubleOrNull()
            }
            if (!systolicReadingOne.isNullOrBlank() && !diastolicReadingOne.isNullOrBlank()) {
                binding.llBpReading.tvSnoReadingTwo.isEnabled = true
                binding.llBpReading.etSystolicTwo.isEnabled = true
                binding.llBpReading.etDiastolicTwo.isEnabled = true
                binding.llBpReading.etPulseTwo.isEnabled = true
                binding.llBpReading.separatorRowTwo.isEnabled = true
            }
        } else if (text == getString(R.string.sno_2)) {
            val systolicReading = binding.llBpReading.etSystolicTwo.text?.toString()
            val diastolicReading = binding.llBpReading.etDiastolicTwo.text?.toString()
            val pulseReading = binding.llBpReading.etPulseTwo.text?.toString()
            if (list.size > 1) {
                val model = list[1]
                model.systolic = systolicReading?.toDoubleOrNull()
                model.diastolic = diastolicReading?.toDoubleOrNull()
                model.pulse = pulseReading?.toDoubleOrNull()
            }
            if (!systolicReading.isNullOrBlank() && !diastolicReading.isNullOrBlank()) {
                binding.llBpReading.tvSnoReadingThree.isEnabled = true
                binding.llBpReading.etSystolicThree.isEnabled = true
                binding.llBpReading.etDiastolicThree.isEnabled = true
                binding.llBpReading.etPulseThree.isEnabled = true
                binding.llBpReading.separatorRowThree.isEnabled = true
            }
        } else if (text == getString(R.string.sno_3)) {
            val systolicReading = binding.llBpReading.etSystolicThree.text?.toString()
            val diastolicReading = binding.llBpReading.etDiastolicThree.text?.toString()
            val pulseReading = binding.llBpReading.etPulseThree.text?.toString()
            if (list.size > 2) {
                val model = list[2]
                model.systolic = systolicReading?.toDoubleOrNull()
                model.diastolic = diastolicReading?.toDoubleOrNull()
                model.pulse = pulseReading?.toDoubleOrNull()
            }
        }
    }

    override fun onClick(mView: View?) {
        when(mView?.id) {
            binding.btnAddNew.id, binding.btnAddReading.id -> {
                validateInputs()
            }

            binding.labelHeader.ivClose.id -> {
                dismiss()
            }

            binding.etAssessmentDate.id -> showDatePickerDialog()
        }
    }

    private fun showDatePickerDialog() {
        var yearMonthDate: Triple<Int?, Int?, Int?>? = null
        if (!binding.etAssessmentDate.text.isNullOrBlank())
            yearMonthDate = DateUtils.getYearMonthAndDate(binding.etAssessmentDate.text.toString())

        if (datePickerDialog == null) {
            datePickerDialog = ViewUtil.showDatePicker(
                context = requireContext(),
                maxDate = (System.currentTimeMillis() - (1000 * 60 * 60 * 24)),
                date = yearMonthDate,
                cancelCallBack = { datePickerDialog = null }
            ) { _, year, month, dayOfMonth ->
                val stringDate = "$dayOfMonth-$month-$year"
                binding.etAssessmentDate.text =
                    DateUtils.convertDateTimeToDate(
                        stringDate,
                        DateUtils.DATE_FORMAT_ddMMyyyy,
                        DateUtils.DATE_FORMAT_ddMMMyyyy
                    )
                datePickerDialog = null
            }
        }
    }

    private fun validateInputs() {
        var isValid = true

        if (binding.etHeight.text.isNullOrBlank()) {
            isValid = false
            binding.tvHeightErrorMessage.visibility = View.VISIBLE
        } else {
            setErrorView(
                binding.etHeight.text.toString().toDouble(),
                heightEt?.minValue,
                heightEt?.maxValue,
                binding.tvHeightErrorMessage
            )
        }

        if (binding.etWeight.text.isNullOrBlank()) {
            isValid = false
            binding.tvWeightErrorMessage.visibility = View.VISIBLE
        } else
        {
            setErrorView(
            binding.etWeight.text.toString().toDouble(),
            weightEt?.minValue,
            weightEt?.maxValue,
            binding.tvWeightErrorMessage
            )
        }

        if (binding.etAssessmentDate.text.isNullOrBlank()) {
            isValid = false
            binding.tvAssessmentDateErrorMessage.visibility = View.VISIBLE
        } else
            binding.tvAssessmentDateErrorMessage.visibility = View.GONE

        if(binding.llBpReading.etSystolicOne.text.isNullOrBlank() ||
                binding.llBpReading.etDiastolicOne.text.isNullOrBlank() ||
                binding.llBpReading.etPulseOne.text.isNullOrBlank())
        {
            isValid = false
            binding.tvBpLogErrorMessage.text = bpLogEt?.errorMessage
            binding.tvBpLogErrorMessage.visibility = View.VISIBLE
        }else{
            val list = resultHashMap[DefinedParams.BPLog_Details] as ArrayList<BPModel>
            val validationBPResultModel =
                Validator.checkValidBPInput(requireContext(), list, bpLogEt)
            if (validationBPResultModel.status) {
                bpLogEt?.let { formGenerator?.calculateBPValues(formLayout = it, resultHashMap) }
                binding.tvBpLogErrorMessage.visibility = View.GONE
            } else {
                isValid = false
                binding.tvBpLogErrorMessage.text = validationBPResultModel.message
                binding.tvBpLogErrorMessage.visibility = View.VISIBLE
            }
        }

        if (isValid) {
            submitRequest()
        }
    }

    private fun setErrorView(
        value: Double,
        minValue: Double?,
        maxValue: Double?,
        tvErrorMessage: AppCompatTextView
    ): Boolean {
        var isValid = true
        if (minValue != null || maxValue != null) {
            if (minValue != null && maxValue != null) {
                if (value < minValue || value > maxValue) {
                    isValid = false
                    tvErrorMessage.visibility = View.VISIBLE
                    tvErrorMessage.text =
                        getString(
                            R.string.general_min_max_validation,
                            CommonUtils.getDecimalFormatted(minValue),
                            CommonUtils.getDecimalFormatted(maxValue)
                        )
                } else {
                    tvErrorMessage.visibility = View.GONE
                }
            } else if (minValue != null) {
                if (value < minValue) {
                    isValid = false
                    tvErrorMessage.visibility = View.VISIBLE
                    tvErrorMessage.text =
                        getString(
                            R.string.general_min_validation,
                            CommonUtils.getDecimalFormatted(minValue)
                        )
                } else {
                    tvErrorMessage.visibility = View.GONE
                }
            } else if (maxValue != null) {
                if (value > maxValue) {
                    isValid = false
                    tvErrorMessage.visibility = View.VISIBLE
                    tvErrorMessage.text = getString(
                        R.string.general_max_validation,
                        CommonUtils.getDecimalFormatted(maxValue)
                    )
                } else {
                    tvErrorMessage.visibility = View.GONE
                }
            }
        } else {
            tvErrorMessage.visibility = View.GONE
        }
        return isValid
    }

    private fun submitRequest() {

    }

}