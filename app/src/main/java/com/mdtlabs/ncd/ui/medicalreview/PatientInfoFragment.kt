package com.mdtlabs.ncd.ui.medicalreview

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.DateUtils
import com.mdtlabs.ncd.common.StringConverter
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.PatientDetailsModel
import com.mdtlabs.ncd.databinding.FragmentPatientInfoBinding
import com.mdtlabs.ncd.formgeneration.formsupport.CommonUtils
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseFragment
import com.mdtlabs.ncd.ui.medicalreview.dialog.BPDialog
import com.mdtlabs.ncd.ui.medicalreview.dialog.BloodGlucoseDialog
import com.mdtlabs.ncd.ui.medicalreview.dialog.ConfirmDiagnosisDialog
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.PatientDetailViewModel
import timber.log.Timber
import java.text.DecimalFormat

class PatientInfoFragment : BaseFragment(), View.OnClickListener {

    private lateinit var binding: FragmentPatientInfoBinding
    private val viewModel: PatientDetailViewModel by activityViewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            viewModel.patientId = it.getString(PATIENT_ID)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentPatientInfoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeViews()
        attachListeners()
        viewModel.getPatientDetails()
    }

    private fun initializeViews() {
        binding.assessmentCard.tvBGViewDetail.setOnClickListener(this)
        binding.assessmentCard.tvBPViewDetail.setOnClickListener(this)
        binding.assessmentCard.tvDiagnosisConfirm.setOnClickListener(this)
    }

    private fun attachListeners() {

        viewModel.patientDetailsResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    loadDetails(resourceState.data)
                }
            }
        }
    }

    private fun loadDetails(response: PatientDetailsModel?) {
        if (response == null) {
            return
        }
        viewModel.patientTrackId = response._id
        response.first_name?.let {
            val text = StringConverter.appendTexts(firstText = it, response.last_name)
            setTitle(
                StringConverter.appendTexts(
                    firstText = text,
                    response.age?.toInt().toString(),
                    response.gender,
                    separator = "-"
                )
            )
        }

        binding.tvEnrollDate.text = response.enrollment_at?.let {
            DateUtils.convertDateTimeToDate(
                it,
                DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                DateUtils.DATE_FORMAT_ddMMMyyyy
            )
        } ?: "-"

        binding.tvProgramId.text = response.program_id ?: "-"
        binding.tvNationalId.text = response.national_id ?: "-"
        response.phone_number?.let {
            val countryCode = SecuredPreference.getString(
                SecuredPreference.EnvironmentKey.COUNTRY_CODE.name,
                null
            )
            var number = ""
            countryCode?.let { code ->
                number = "+${code} "
            }
            number += it
            binding.tvContact.text = number
        } ?: kotlin.run {
            binding.tvContact.text = "-"
        }
        binding.tvCVD.text = "-"
        response.cvd_risk_score?.let {
            binding.tvCVD.text = StringConverter.appendTexts(
                "${it}%",
                response.cvd_risk_level, separator = "-"
            )

            val textColor = CommonUtils.cvdRiskColorCode(it.toDouble(), requireContext())
            binding.tvCVD.setTextColor(textColor)
        }
        binding.tvBMI.text = response.bmi ?: "-"

        var text: String? = null
        if (response.provisional_diagnosis?.size ?: 0 > 0)
            text = response.provisional_diagnosis?.joinToString(separator = ", ")

        binding.assessmentCard.tvDiagnosis.text =
            text?.let { "$it ${getString(R.string.provisional_text)}" } ?: "-"

        binding.assessmentCard.tvBPValue.text = "-"
        response.avg_systolic?.toInt()?.let { systolic ->
            response.avg_diastolic?.toInt()?.let { diastolic ->
                binding.assessmentCard.tvBPValue.text =
                    getString(R.string.average_mmhg, systolic, diastolic)
            }
        }

        binding.assessmentCard.tvBGValue.text = "-"
        response.glucose_value?.let {
            val df = DecimalFormat("###.#")
            binding.assessmentCard.tvBGValue.text = getString(R.string.unit_mmol_l, df.format(it))
        }

    }

    companion object {

        const val PATIENT_ID = "Patient_ID"
        const val TAG = "PatientInfoFragment"
        @JvmStatic
        fun newInstance(patientId: String? = null) =
            PatientInfoFragment().apply {
                arguments = Bundle().apply {
                    putString(PATIENT_ID, patientId)
                }
            }
    }

    override fun onClick(mView: View?) {
        when (mView?.id) {
            binding.assessmentCard.tvBPViewDetail.id -> {
                BPDialog.newInstance().show(childFragmentManager, BPDialog.TAG)
            }
            binding.assessmentCard.tvBGViewDetail.id -> {
                BloodGlucoseDialog.newInstance().show(childFragmentManager, BloodGlucoseDialog.TAG)
            }
            binding.assessmentCard.tvDiagnosisConfirm.id -> {
                ConfirmDiagnosisDialog.newInstance()
                    .show(childFragmentManager, ConfirmDiagnosisDialog.TAG)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        Timber.i("PatientInfoFragment - onresume")
    }

    fun hideAssessmentCard() {
        binding.assessmentCard.root.visibility = View.GONE
    }
}