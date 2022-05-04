package com.medtroniclabs.spice.ui.medicalreview.dialog

import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.appcompat.widget.AppCompatTextView
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.markMandatory
import com.medtroniclabs.spice.common.DateUtils
import com.medtroniclabs.spice.common.ViewUtil
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.PatientDetailsModel
import com.medtroniclabs.spice.data.model.PatientPregnancyModel
import com.medtroniclabs.spice.data.model.PregnancyCreateRequest
import com.medtroniclabs.spice.databinding.FragmentPregnantDetailsDialogBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.medicalreview.PregnancySubmitListener
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.PatientDetailViewModel

class PregnantDetailsDialogFragment(private val pregnancySubmitListener: PregnancySubmitListener) :
    DialogFragment(), View.OnClickListener {

    private lateinit var binding: FragmentPregnantDetailsDialogBinding
    private val viewModel: PatientDetailViewModel by activityViewModels()
    private var resultHashMap = HashMap<String, Any>()
    private var patientDetails: PatientDetailsModel? = null

    companion object {
        const val TAG = "PregnantDetails"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isCancelable = false
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentPregnantDetailsDialogBinding.inflate(inflater, container, false)

        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.tvTitleDiagnosis.markMandatory()
        binding.tvPatientOnTreatmentTitle.markMandatory()
        attachListeners()
        setListeners()
        apiCalls()
    }

    private fun apiCalls() {
        val tenantId = SecuredPreference.getSelectedSiteEntity()?.tenantId
        val patientPregnancyId: String? =
            viewModel.pregnancyCreateResponse.value?.data?.get(DefinedParams.Primary_Id)?.toString()
        viewModel.getPatientPregnancyDetails(
            PatientPregnancyModel(
                patientDetails?._id,
                tenantId,
                patientPregnancyId
            )
        )
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    override fun onClick(view: View) {
        when (view.id) {
            R.id.btnClose -> {
                dismiss()
            }
            R.id.btnCancel -> {
                dismiss()
            }
            R.id.btnConfirm -> {
                savePregnancyDetails()
            }
            R.id.etLastMensturalDate -> {
                val yearMonthDate =
                    DateUtils.getYearMonthAndDate(binding.etLastMensturalDate.text.toString())
                openDatePicker(
                    binding.etLastMensturalDate,
                    yearMonthDate.first,
                    yearMonthDate.second,
                    yearMonthDate.third

                )
            }

            R.id.etEstimatedDelivery -> {
                val yearMonthDate =
                    DateUtils.getYearMonthAndDate(binding.etEstimatedDelivery.text.toString())
                openDatePicker(
                    binding.etEstimatedDelivery,
                    yearMonthDate.first,
                    yearMonthDate.second,
                    yearMonthDate.third,
                    disableFutureDate = false
                )
            }
            R.id.etTimeOfDiagnosis -> {
                val yearMonthDate =
                    DateUtils.getYearMonthAndDate(binding.etTimeOfDiagnosis.text.toString())
                openDatePicker(
                    binding.etTimeOfDiagnosis,
                    yearMonthDate.first,
                    yearMonthDate.second,
                    yearMonthDate.third
                )
            }
        }
    }

    private fun attachListeners() {
        viewModel.patientPregnancyDetailResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                    Toast.makeText(requireContext(), "Some error occurred", Toast.LENGTH_SHORT)
                        .show()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    populateData(resourceState.data)
                }
            }
        }
        viewModel.pregnancyCreateResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                    Toast.makeText(requireContext(), "Some error occurred", Toast.LENGTH_SHORT)
                        .show()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let { response ->
                        if (viewModel.allowDismiss) {
                            pregnancySubmitListener.onSubmit(true)
                            dismiss()
                        }
                    }
                }
            }
        }

        viewModel.patientDetailsResponse.value?.data?.let {
            patientDetails = it
        }
    }

    private fun populateData(data: PregnancyCreateRequest?) {
        data?.let {
            binding.apply {
                it.gravida?.let { gravida ->
                    etGravida.setText(gravida.toString())
                }
                it.parity?.let { parity ->
                    etParity.setText(parity.toString())
                }
                it.temperature?.let { temperature ->
                    etTemperature.setText(temperature.toString())
                }
                it.pregnancy_fetuses_number?.let { pregnancy_fetuses_number ->
                    etNoOfFetuses.setText(pregnancy_fetuses_number.toString())
                }
                it.gestational_age?.let { gestational_age ->
                    etGestationalAge.setText(gestational_age.toString())
                }
                it.diagnosis_time?.let { diagnosis_time ->
                    etTimeOfDiagnosis.text = DateUtils.convertDateTimeToDate(
                        diagnosis_time,
                        DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                        DateUtils.DATE_FORMAT_ddMMyy
                    )
                }
                it.last_menstrual_period_date?.let { last_menstrual_period_date ->
                    etLastMensturalDate.text = DateUtils.convertDateTimeToDate(
                        last_menstrual_period_date,
                        DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                        DateUtils.DATE_FORMAT_ddMMyy
                    )
                }
                it.estimated_delivery_date?.let { estimated_delivery_date ->
                    etEstimatedDelivery.text = DateUtils.convertDateTimeToDate(
                        estimated_delivery_date,
                        DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                        DateUtils.DATE_FORMAT_ddMMyy
                    )
                }
                it.diagnosis?.let { diagnosis ->
                    when (diagnosis) {
                        getString(R.string.none) -> rbNone.isChecked = true
                        getString(R.string.eclampsia) -> rbEclampsia.isChecked = true
                        getString(R.string.pre_eclampsia) -> rbPreEclampsia.isChecked = true
                        getString(R.string.gestational_diabetes) -> rbGestationalDiabetes.isChecked =
                            true
                    }
                }
                it.is_on_treatment?.let { is_on_treatment ->
                    val isUnderTreatment = is_on_treatment.equals("true", true)
                    rbYes.isChecked = isUnderTreatment
                    rbNo.isChecked = !isUnderTreatment
                }
            }
        }
    }

    private fun setListeners() {
        binding.etLastMensturalDate.setOnClickListener(this)
        binding.etEstimatedDelivery.setOnClickListener(this)
        binding.etTimeOfDiagnosis.setOnClickListener(this)
        binding.rgDiagnosis.setOnCheckedChangeListener { radionGroup, buttonID ->
            when (buttonID) {
                R.id.rbNone -> {
                    showTreatmentDetails(false)
                    resultHashMap[DefinedParams.diagnosis] =
                        requireContext().getString(R.string.none)
                    resultHashMap.remove(DefinedParams.is_on_treatment)
                }
                else -> {
                    showTreatmentDetails(true)
                    when (buttonID) {
                        R.id.rbEclampsia -> {
                            resultHashMap[DefinedParams.diagnosis] =
                                requireContext().getString(R.string.eclampsia)
                            resultHashMap.remove(DefinedParams.is_on_treatment)
                        }
                        R.id.rbPreEclampsia -> {
                            resultHashMap[DefinedParams.diagnosis] =
                                requireContext().getString(R.string.pre_eclampsia)
                            resultHashMap.remove(DefinedParams.is_on_treatment)
                        }
                        R.id.rbGestationalDiabetes -> {
                            resultHashMap[DefinedParams.diagnosis] =
                                requireContext().getString(R.string.gestational_diabetes)
                            resultHashMap.remove(DefinedParams.is_on_treatment)
                        }
                    }
                }
            }
        }
        binding.rgPatientOnTreatment.setOnCheckedChangeListener { radionGroup, buttonID ->
            when (buttonID) {
                R.id.rbNo -> {
                    resultHashMap[DefinedParams.is_on_treatment] = DefinedParams.No
                    showDiagnosisDetails(false)
                }
                R.id.rbYes -> {
                    resultHashMap[DefinedParams.is_on_treatment] = DefinedParams.Yes
                    showDiagnosisDetails(true)
                }
            }
        }
        binding.btnClose.setOnClickListener(this)
        binding.btnCancel.setOnClickListener(this)
        binding.btnConfirm.setOnClickListener(this)
    }

    private fun openDatePicker(
        editView: AppCompatTextView,
        year: Int? = null,
        month: Int? = null,
        date: Int? = null,
        disableFutureDate: Boolean = true
    ) {
        ViewUtil.showDatePicker(
            context = requireContext(),
            disableFutureDate = disableFutureDate,
            year = year, month = month, date = date
        ) { _, mYear, mMonth, mDayOfMonth ->
            val stringDate = "$mDayOfMonth-$mMonth-$mYear"
            val parsedDate = DateUtils.getDatePatternDDMMYYYY().parse(stringDate)
            parsedDate?.let {
                editView.text = DateUtils.getDatePatternDDMMYY().format(it)
            }
        }
    }

    private fun showTreatmentDetails(hasToBeShown: Boolean) {
        if (hasToBeShown) {
            binding.llPatientOnTreatment.visibility = View.VISIBLE
        } else {
            binding.llPatientOnTreatment.visibility = View.GONE
        }
        binding.rgPatientOnTreatment.clearCheck()
        showDiagnosisDetails(false)
    }

    private fun showDiagnosisDetails(hasToBeShown: Boolean) {
        if (hasToBeShown) {
            binding.llTimeOfDiagnosis.visibility = View.VISIBLE
            binding.llGestationalAge.visibility = View.VISIBLE
        } else {
            binding.llTimeOfDiagnosis.visibility = View.GONE
            binding.llGestationalAge.visibility = View.GONE
        }
    }

    private fun savePregnancyDetails() {
        if (validateInputs()) {
            binding.etGravida.text?.let {
                if (it.isNotEmpty()) {
                    resultHashMap[DefinedParams.gravida] = it.toString()
                }
            }
            binding.etParity.text?.let {
                if (it.isNotEmpty()) {
                    resultHashMap[DefinedParams.parity] = it.toString()
                }
            }
            binding.etTemperature.text?.let {
                if (it.isNotEmpty()) {
                    resultHashMap[DefinedParams.Temperature] = it.toString()
                }
            }
            binding.etNoOfFetuses.text?.let {
                if (it.isNotEmpty()) {
                    resultHashMap[DefinedParams.pregnancy_fetuses_number] = it.toString()
                }
            }
            binding.etGestationalAge.text?.let {
                if (it.isNotEmpty()) {
                    resultHashMap[DefinedParams.gestational_age] = it.toString()
                }
            }
            val lastMenstrualDate = binding.etLastMensturalDate.text.toString()
            if (lastMenstrualDate.isNotEmpty()) {
                resultHashMap[DefinedParams.last_menstrual_period_date] =
                    DateUtils.convertDateTimeToDate(
                        lastMenstrualDate,
                        DateUtils.DATE_FORMAT_ddMMyy, DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ
                    )
            }
            val estimatedDelivery = binding.etEstimatedDelivery.text.toString()
            if (estimatedDelivery.isNotEmpty()) {
                resultHashMap[DefinedParams.estimated_delivery_date] =
                    DateUtils.convertDateTimeToDate(
                        estimatedDelivery,
                        DateUtils.DATE_FORMAT_ddMMyy, DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ
                    )
            }
            val timeOfDiagnosis = binding.etTimeOfDiagnosis.text.toString()
            if (timeOfDiagnosis.isNotEmpty()) {
                resultHashMap[DefinedParams.diagnosis_time] = DateUtils.convertDateTimeToDate(
                    timeOfDiagnosis,
                    DateUtils.DATE_FORMAT_ddMMyy, DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ
                )
            }
            patientDetails?.let { patientDetails ->
                resultHashMap[DefinedParams.patient_track_id] = patientDetails._id
                SecuredPreference.getSelectedSiteEntity()?.let { siteEntity ->
                    resultHashMap[DefinedParams.TenantId] = siteEntity.tenantId
                }
            }
            viewModel.patientPregnancyDetailResponse.value?.data?.let {
                resultHashMap[DefinedParams.patient_pregnancy_id] = it._id.toString()
            }
            viewModel.allowDismiss = true
            viewModel.createPregnancy(resultHashMap)
        }
    }

    private fun validateInputs(): Boolean {
        var isValidInput = true
        binding.tvErrorDiagnosis.visibility = View.GONE
        binding.tvErrorPatientOnTreatment.visibility = View.GONE
        if (resultHashMap.isNullOrEmpty()) {
            binding.tvErrorDiagnosis.visibility = View.VISIBLE
            binding.tvErrorDiagnosis.text =
                requireContext().getString(R.string.default_user_input_error)
            isValidInput = false
        } else {
            val diagnosis = resultHashMap[DefinedParams.diagnosis] as String
            if (diagnosis != requireContext().getString(R.string.none)) {
                if (!resultHashMap.containsKey(DefinedParams.is_on_treatment)) {
                    binding.tvErrorPatientOnTreatment.text =
                        requireContext().getString(R.string.default_user_input_error)
                    binding.tvErrorPatientOnTreatment.visibility = View.VISIBLE
                    isValidInput = false
                }
            }
        }
        return isValidInput
    }

    private fun showLoading() {
        binding.loadingProgress.visibility = View.VISIBLE
    }

    private fun hideLoading() {
        binding.loadingProgress.visibility = View.GONE
    }

}