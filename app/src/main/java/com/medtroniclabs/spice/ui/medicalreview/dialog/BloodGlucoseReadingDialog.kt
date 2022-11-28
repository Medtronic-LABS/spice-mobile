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
import com.medtroniclabs.spice.appextensions.setError
import com.medtroniclabs.spice.appextensions.setSuccess
import com.medtroniclabs.spice.common.DateUtils
import com.medtroniclabs.spice.common.ViewUtil
import com.medtroniclabs.spice.databinding.FragmentBloodGlucoseReadingBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.network.utils.ConnectivityManager
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.TagListCustomView
import com.medtroniclabs.spice.ui.UIConstants
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.AssessmentReadingViewModel
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.PatientDetailViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class BloodGlucoseReadingDialog : DialogFragment(), View.OnClickListener {

    private lateinit var binding: FragmentBloodGlucoseReadingBinding
    private lateinit var tagListCustomView: TagListCustomView
    private var datePickerDialog: DatePickerDialog? = null
    private val viewModel: AssessmentReadingViewModel by activityViewModels()
    private val patientDetailViewModel: PatientDetailViewModel by activityViewModels()
    @Inject
    lateinit var connectivityManager: ConnectivityManager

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
        viewModel.getRiskEntityList()
        setupView()
        attachObservers()
        setClickListeners()
        initializeTagView()
    }

    private fun attachObservers() {

        patientDetailViewModel.createBloodGlucoseResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                    resourceState?.message?.let { message ->
                        (activity as BaseActivity).showErrorDialogue(
                            getString(R.string.error),
                            message,
                            false
                        ) {}
                    }
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    patientDetailViewModel.createBloodGlucoseResponse.setError()
                    GeneralSuccessDialog.newInstance(
                        requireContext(), getString(R.string.blood_glucose), getString(
                            R.string.blood_glucose_saved_successfully
                        ), needHomeNav = false
                    )
                        .show(parentFragmentManager, GeneralSuccessDialog.TAG)
                    if (patientDetailViewModel.isSubmitAndAdd) {
                        clearValues()
                    } else {
                        closeDialog()
                    }
                }
            }
        }

        viewModel.formResponseLiveData.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> showLoading()
                ResourceState.ERROR -> hideLoading()
                ResourceState.SUCCESS -> {
                    hideLoading()
                    val formList = resourceState.data?.formLayout
                    formList?.let {
                        patientDetailViewModel.bloodGlucose = it.find { formLayout ->
                            formLayout.id == DefinedParams.BloodGlucoseID
                        }
                        patientDetailViewModel.hbA1c = it.find { formLayout ->
                            formLayout.id == DefinedParams.Hemoglobin
                        }
                        populateFields()
                    }
                }
            }
        }
    }

    private fun closeDialog() {
        patientDetailViewModel.refreshGraphDetails.setSuccess(data = true)
        dismiss()
    }

    private fun populateFields() {
        patientDetailViewModel.bloodGlucose?.let { bloodGlucose->
            binding.tvBloodGlucoseTitle.text = bloodGlucose.title+" (${bloodGlucose.unitMeasurement})"
            bloodGlucose.hint?.let { hint ->
                binding.etBloodGlucose.hint = hint
            }
        }
        patientDetailViewModel.hbA1c?.let { hbA1c->
            binding.tvHbA1c.text = hbA1c.title+" (${hbA1c.unitMeasurement})"
            hbA1c.hint?.let {hint ->
                binding.etHbA1c.hint = hint
            }
        }
        binding.tvBloodGlucoseTitle.markMandatory()
    }

    private fun showLoading() {
        binding.loadingProgress.visibility = View.VISIBLE
    }

    private fun hideLoading() {
        binding.loadingProgress.visibility = View.GONE
    }

    private fun setClickListeners() {
        binding.labelHeader.ivClose.safeClickListener(this)
        binding.btnAddNew.safeClickListener(this)
        binding.btnAddReading.safeClickListener(this)
        binding.etAssessmentDate.safeClickListener(this)
    }

    private fun initializeTagView() {
        tagListCustomView = TagListCustomView(requireContext(), binding.cgSelectType) {}
        val bgChipList = mutableListOf("FBS", "RBS")
        val hm: HashMap<String, MutableList<String>> = HashMap()
        hm[DefinedParams.BloodGlucoseID] = bgChipList
        tagListCustomView.addChipItemList(bgChipList,null,hm)
    }

    private fun setupView() {
        binding.tvAssessmentDate.markMandatory()
        binding.tvSelectType.markMandatory()
    }

    override fun onClick(mView: View?) {
        when (mView?.id) {
            binding.btnAddNew.id -> {
                patientDetailViewModel.isSubmitAndAdd = true
                validateInputs()
            }

            binding.btnAddReading.id -> {
                patientDetailViewModel.isSubmitAndAdd = false
                validateInputs()
            }

            binding.labelHeader.ivClose.id -> {
                if(patientDetailViewModel.isSubmitAndAdd)
                {
                    patientDetailViewModel.isSubmitAndAdd = false
                    closeDialog()
                }
                else {
                    dismiss()
                }
            }

            binding.etAssessmentDate.id -> showDatePickerDialog()
        }
    }

    private fun clearValues() {
        binding.apply {
            etBloodGlucose.text?.clear()
            etHbA1c.text?.clear()
            tagListCustomView.clearSelection()
            etAssessmentDate.text = ""
        }
    }

    private fun showDatePickerDialog() {
        var yearMonthDate: Triple<Int?, Int?, Int?>? = null
        if (!binding.etAssessmentDate.text.isNullOrBlank())
            yearMonthDate = DateUtils.getYearMonthAndDate(binding.etAssessmentDate.text.toString())

        if (datePickerDialog == null) {
            datePickerDialog = ViewUtil.showDatePicker(
                context = requireContext(),
                maxDate = System.currentTimeMillis(),
                date = yearMonthDate,
                cancelCallBack = { datePickerDialog = null }
            ) { _, year, month, dayOfMonth ->
                val stringDate = "$dayOfMonth-$month-$year"
                binding.etAssessmentDate.text =
                    DateUtils.convertDateTimeToDate(
                        stringDate,
                        DateUtils.DATE_FORMAT_ddMMyyyy,
                        DateUtils.DATE_FORMAT_ddMMyy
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
            isValid = setErrorView(
                binding.etBloodGlucose.text.toString().toDouble(),
                patientDetailViewModel.bloodGlucose?.minValue,
                patientDetailViewModel.bloodGlucose?.maxValue,
                binding.tvBloodGlucoseErrorMessage,
                isValid
            )
        }

        if (!binding.etHbA1c.text.isNullOrBlank()) {
            isValid = setErrorView(
                binding.etHbA1c.text.toString().toDouble(),
                patientDetailViewModel.hbA1c?.minValue,
                patientDetailViewModel.hbA1c?.maxValue,
                binding.tvHbA1cErrorMessage,
                isValid
            )
        }

        if (binding.etAssessmentDate.text.isNullOrBlank()) {
            isValid = false
            binding.tvAssessmentDateErrorMessage.visibility = View.VISIBLE
        } else
            binding.tvAssessmentDateErrorMessage.visibility = View.GONE

        if(tagListCustomView.getSelectedTags().isEmpty()){
            isValid = false
            binding.tvSelectTypeErrorMessage.visibility = View.VISIBLE
        }else{
            binding.tvSelectTypeErrorMessage.visibility = View.GONE
        }

        if (isValid) {
            processResultandProceed()
        }
    }

    private fun setErrorView(
        value: Double,
        minValue: Double?,
        maxValue: Double?,
        tvErrorMessage: AppCompatTextView,
        validOrNot: Boolean,
    ):Boolean {
        var isValid = validOrNot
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
                isValid = minMaxValueCheck(value, minValue, 0,isValid,tvErrorMessage)
            }else if(maxValue!=null){
                isValid = minMaxValueCheck(value, maxValue, 1,isValid,tvErrorMessage)
            }
        } else {
            tvErrorMessage.visibility = View.GONE
        }
        return isValid
    }

    private fun minMaxValueCheck(
        value: Double,
        minOrMaxValue: Double,
        minMaxFlg: Int,
        validOrNot: Boolean,
        tvErrorMessage: AppCompatTextView
    ):Boolean {
        var isValid = validOrNot
        if (minMaxFlg == 0)
        {
            if(value < minOrMaxValue)
            {
                isValid = false
                tvErrorMessage.visibility = View.VISIBLE
                tvErrorMessage.text =
                    getString(
                        R.string.general_min_validation,
                        CommonUtils.getDecimalFormatted(minOrMaxValue)
                    )
            }else {
                tvErrorMessage.visibility = View.GONE
            }
        }else{
            if(value > minOrMaxValue)
            {
                isValid = false
                tvErrorMessage.visibility = View.VISIBLE
                tvErrorMessage.text = getString(
                    R.string.general_max_validation,
                    CommonUtils.getDecimalFormatted(minOrMaxValue)
                )
            }else {
                tvErrorMessage.visibility = View.GONE
            }
        }
        return isValid
    }

    private fun processResultandProceed() {
        patientDetailViewModel.bloodGlucose?.unitMeasurement?.let { bgUnit ->
            patientDetailViewModel.bgResultHashMap[DefinedParams.BloodGlucoseUnit] = bgUnit
        }
        patientDetailViewModel.hbA1c?.unitMeasurement?.let { hbA1Unit ->
            patientDetailViewModel.bgResultHashMap[DefinedParams.HBA1CUnit] = hbA1Unit
        }
        patientDetailViewModel.bgResultHashMap[DefinedParams.BloodGlucoseID] = binding.etBloodGlucose.text.toString().toDouble()
        patientDetailViewModel.bgResultHashMap[DefinedParams.Glucose_Value] = binding.etBloodGlucose.text.toString().toDouble()
        patientDetailViewModel.bgResultHashMap[DefinedParams.patient_track_id] = patientDetailViewModel.patientTrackId
        patientDetailViewModel.bgResultHashMap[DefinedParams.Glucose_Type] = tagListCustomView.getSelectedTags()[0]
        if(!binding.etHbA1c.text.isNullOrBlank())
        {
            patientDetailViewModel.bgResultHashMap[DefinedParams.Hemoglobin] = binding.etHbA1c.text.toString().toDouble()
        }
        patientDetailViewModel.bgResultHashMap[DefinedParams.Glucose_Date_Time] = DateUtils.getDateStringInFormat(
            binding.etAssessmentDate.text.toString(),
            DateUtils.DATE_FORMAT_ddMMyy,
            DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ
        )

        patientDetailViewModel.bgResultHashMap[DefinedParams.BGTakenOn] = DateUtils.getDateStringInFormat(
            binding.etAssessmentDate.text.toString(),
            DateUtils.DATE_FORMAT_ddMMyy,
            DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ
        )

        if(connectivityManager.isNetworkAvailable())
        {
            patientDetailViewModel.createBloodGlucose(patientDetailViewModel.bgResultHashMap)
        }else{
            (activity as BaseActivity).showErrorDialogue(
                getString(R.string.error),
                UIConstants.noInternetMessage, false
            ) {}
        }
    }
}