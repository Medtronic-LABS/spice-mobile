package com.medtroniclabs.spice.ui.medicalreview.dialog

import android.app.DatePickerDialog
import android.os.Build
import android.os.Bundle
import android.view.*
import androidx.appcompat.widget.AppCompatTextView
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.markMandatory
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.DateUtils
import com.medtroniclabs.spice.common.ViewUtil
import com.medtroniclabs.spice.databinding.FragmentBloodGlucoseReadingBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.formgeneration.model.FormLayout
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.TagListCustomView
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.AssessmentReadingViewModel

class BloodGlucoseReadingDialog : DialogFragment(), View.OnClickListener {

    private lateinit var binding: FragmentBloodGlucoseReadingBinding
    private lateinit var tagListCustomView: TagListCustomView
    private var datePickerDialog: DatePickerDialog? = null
    private val viewModel: AssessmentReadingViewModel by activityViewModels()
    private var bloodGlucoseEt: FormLayout? = null
    private var hbA1cEt: FormLayout? = null

    companion object{
        val TAG = "BloodGlucoseReadingDialog"
        fun newInstance(): BloodGlucoseReadingDialog {
            return BloodGlucoseReadingDialog()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = FragmentBloodGlucoseReadingBinding.inflate(inflater, container, false)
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
        initializeTagView()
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
                        bloodGlucoseEt = it.find { formLayout ->
                            formLayout.id == DefinedParams.BloodGlucoseID
                        }
                        hbA1cEt = it.find { formLayout ->
                            formLayout.id == DefinedParams.Hemoglobin
                        }
                        populateFields()
                    }
                }
            }
        }
    }

    private fun populateFields() {
        bloodGlucoseEt?.let {bloodGlucoseEt->
            binding.tvBloodGlucoseTitle.text = bloodGlucoseEt.title+" (${bloodGlucoseEt.unitMeasurement})"
            bloodGlucoseEt.hint?.let { hint ->
                binding.etBloodGlucose.hint = hint
            }
        }
        hbA1cEt?.let {hbA1cEt->
            binding.tvHbA1c.text = hbA1cEt.title+" (${hbA1cEt.unitMeasurement})"
            hbA1cEt.hint?.let {hint ->
                binding.etHbA1c.hint = hint
            }
        }
        binding.tvBloodGlucoseTitle.markMandatory()
        binding.tvHbA1c.markMandatory()
    }


    private fun fetchAssessmentData() {

    }

    private fun setClickListeners() {
        binding.labelHeader.ivClose.safeClickListener(this)
        binding.btnAddNew.safeClickListener(this)
        binding.btnAddReading.safeClickListener(this)
        binding.etAssessmentDate.safeClickListener(this)
    }

    private fun initializeTagView() {
        tagListCustomView = TagListCustomView(requireContext(), binding.cgSelectType) { _ ->
            enableConfirm()
        }
        val bgChipList = mutableListOf("FBS", "RBS")
        val hm: HashMap<String, MutableList<String>> = HashMap()
        hm[DefinedParams.BloodGlucoseID] = bgChipList
        tagListCustomView.addChipItemList(bgChipList,null,hm)
    }

    private fun enableConfirm() {

    }

    private fun setupView() {
        binding.tvAssessmentDate.markMandatory()
        binding.tvSelectType.markMandatory()
    }

    override fun onClick(mView: View?) {
        when (mView?.id) {
            binding.btnAddReading.id, binding.btnAddNew.id -> {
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
                maxDate = (System.currentTimeMillis()-(1000 * 60 * 60 * 24)),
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

        if (binding.etBloodGlucose.text.isNullOrBlank()) {
            isValid = false
            binding.tvBloodGlucoseErrorMessage.visibility = View.VISIBLE
        } else {
            setErrorView(
                binding.etBloodGlucose.text.toString().toDouble(),
                bloodGlucoseEt?.minValue,
                bloodGlucoseEt?.maxValue,
                binding.tvBloodGlucoseErrorMessage,
            )
        }

        if (binding.etAssessmentDate.text.isNullOrBlank()) {
            isValid = false
            binding.tvAssessmentDateErrorMessage.visibility = View.VISIBLE
        } else
            binding.tvAssessmentDateErrorMessage.visibility = View.GONE

        if (binding.etHbA1c.text.isNullOrBlank()) {
            isValid = false
            binding.tvHbA1cErrorMessage.visibility = View.VISIBLE
        } else {
            setErrorView(
                binding.etHbA1c.text.toString().toDouble(),
                hbA1cEt?.minValue,
                hbA1cEt?.maxValue,
                binding.tvHbA1cErrorMessage
            )
        }

        if(tagListCustomView.getSelectedTags().isEmpty()){
            isValid = false
            binding.tvSelectTypeErrorMessage.visibility = View.VISIBLE
        }else{
            binding.tvSelectTypeErrorMessage.visibility = View.GONE
        }

        if (isValid) {
            submitRequest()
        }
    }

    private fun setErrorView(
        value: Double,
        minValue: Double?,
        maxValue: Double?,
        tvErrorMessage: AppCompatTextView,
    ):Boolean {
        var isValid = true
        if (minValue != null || maxValue != null) {
            if(minValue != null && maxValue != null) {
                if (value < minValue || value > maxValue) {
                    isValid = false
                    tvErrorMessage.visibility = View.VISIBLE
                    tvErrorMessage.text =
                        getString(
                            R.string.general_min_max_validation,
                            CommonUtils.getDecimalFormatted(minValue),
                            CommonUtils.getDecimalFormatted(maxValue))
                }else {
                    tvErrorMessage.visibility = View.GONE
                }
            }else if(minValue !=null)
            {
                if(value < minValue)
                {
                    isValid = false
                    tvErrorMessage.visibility = View.VISIBLE
                    tvErrorMessage.text =
                        getString(
                            R.string.general_min_validation,
                            CommonUtils.getDecimalFormatted(minValue)
                        )
                }else {
                    tvErrorMessage.visibility = View.GONE
                }
            }else if(maxValue!=null){
                if(value > maxValue)
                {
                    isValid = false
                    tvErrorMessage.visibility = View.VISIBLE
                    tvErrorMessage.text = getString(
                        R.string.general_max_validation,
                        CommonUtils.getDecimalFormatted(maxValue)
                    )
                }else {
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