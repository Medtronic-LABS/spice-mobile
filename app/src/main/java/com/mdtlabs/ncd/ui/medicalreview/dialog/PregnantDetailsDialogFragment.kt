package com.mdtlabs.ncd.ui.medicalreview.dialog

import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.appcompat.widget.AppCompatTextView
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.appextensions.markMandatory
import com.mdtlabs.ncd.common.DateUtils
import com.mdtlabs.ncd.common.ViewUtil
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.PatientDetailsModel
import com.mdtlabs.ncd.databinding.FragmentPregnantDetailsDialogBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.PatientDetailViewModel

class PregnantDetailsDialogFragment : DialogFragment(), View.OnClickListener {

    private lateinit var binding: FragmentPregnantDetailsDialogBinding
    private val viewModel: PatientDetailViewModel by activityViewModels()
    private var resultHashMap = HashMap<String, Any>()
    private var patientDetails: PatientDetailsModel? = null

    companion object {
        const val TAG = "PregnantDetails"
        fun newInstance(): PregnantDetailsDialogFragment {
            return PregnantDetailsDialogFragment()
        }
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
                    yearMonthDate.third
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
                        dismiss()
                    }
                }
            }
        }

        viewModel.patientDetailsResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.SUCCESS -> {
                    resourceState.data?.let {
                        patientDetails = it
                    }
                }
            }
        }
    }

    private fun setListeners() {
        binding.etLastMensturalDate.setOnClickListener(this)
        binding.etEstimatedDelivery.setOnClickListener(this)
        binding.etTimeOfDiagnosis.setOnClickListener(this)
        binding.rgDiagnosis.setOnCheckedChangeListener { radionGroup, buttonID ->
            when(buttonID) {
                R.id.rbNone -> {
                    showTreatmentDetails(false)
                    resultHashMap[DefinedParams.diagnosis] = requireContext().getString(R.string.none)
                    resultHashMap.remove(DefinedParams.is_on_treatment)
                } else -> {
                    showTreatmentDetails(true)
                    when(buttonID) {
                        R.id.rbEclampsia -> {
                            resultHashMap[DefinedParams.diagnosis] = requireContext().getString(R.string.eclampsia)
                            resultHashMap.remove(DefinedParams.is_on_treatment)
                        }
                        R.id.rbPreEclampsia -> {
                            resultHashMap[DefinedParams.diagnosis] = requireContext().getString(R.string.pre_eclampsia)
                            resultHashMap.remove(DefinedParams.is_on_treatment)
                        }
                        R.id.rbGestationalDiabetes -> {
                            resultHashMap[DefinedParams.diagnosis] = requireContext().getString(R.string.gestational_diabetes)
                            resultHashMap.remove(DefinedParams.is_on_treatment)
                        }
                    }
                }
            }
        }
        binding.rgPatientOnTreatment.setOnCheckedChangeListener { radionGroup, buttonID ->
            when(buttonID) {
                R.id.rbNo -> {
                    resultHashMap[DefinedParams.is_on_treatment] = DefinedParams.No
                    showDiagnosisDetails(false)
                } R.id.rbYes -> {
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
                resultHashMap[DefinedParams.last_menstrual_period_date] = DateUtils.convertDateTimeToDate(lastMenstrualDate,
                    DateUtils.DATE_FORMAT_ddMMyy, DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ)
            }
            val estimatedDelivery = binding.etEstimatedDelivery.text.toString()
            if (estimatedDelivery.isNotEmpty()) {
                resultHashMap[DefinedParams.estimated_delivery_date] = DateUtils.convertDateTimeToDate(estimatedDelivery,
                    DateUtils.DATE_FORMAT_ddMMyy, DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ)
            }
            val timeOfDiagnosis = binding.etTimeOfDiagnosis.text.toString()
            if (timeOfDiagnosis.isNotEmpty()) {
                resultHashMap[DefinedParams.diagnosis_time] = DateUtils.convertDateTimeToDate(timeOfDiagnosis,
                    DateUtils.DATE_FORMAT_ddMMyy, DateUtils.DATE_FORMAT_MMyyyy)
            }
            patientDetails?.let { patientDetails ->
                resultHashMap[DefinedParams.patient_track_id] = patientDetails._id
                SecuredPreference.getSelectedSiteEntity()?.let { siteEntity ->
                    resultHashMap[DefinedParams.TenantId] = siteEntity.tenantId
                }
            }
             viewModel.createPregnancy(resultHashMap)
        }
    }

    private fun validateInputs(): Boolean {
        var isValidInput = true
        binding.tvErrorDiagnosis.visibility = View.GONE
        binding.tvErrorPatientOnTreatment.visibility = View.GONE
        if (resultHashMap.isNullOrEmpty()) {
            binding.tvErrorDiagnosis.visibility = View.VISIBLE
            binding.tvErrorDiagnosis.text = requireContext().getString(R.string.default_user_input_error)
            isValidInput = false
        } else {
            val diagnosis = resultHashMap[DefinedParams.diagnosis] as String
            if (diagnosis != requireContext().getString(R.string.none)) {
                if (!resultHashMap.containsKey(DefinedParams.is_on_treatment)) {
                    binding.tvErrorPatientOnTreatment.text = requireContext().getString(R.string.default_user_input_error)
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