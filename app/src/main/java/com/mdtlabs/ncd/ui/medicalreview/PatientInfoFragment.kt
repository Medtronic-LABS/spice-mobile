package com.mdtlabs.ncd.ui.medicalreview

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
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
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.PatientDetailViewModel
import java.text.DecimalFormat

class PatientInfoFragment : BaseFragment(), View.OnClickListener {
    private var patientId: String? = null
    private lateinit var binding: FragmentPatientInfoBinding
    private val viewModel: PatientDetailViewModel by activityViewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            patientId = it.getString(PATIENT_ID)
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
        patientId?.let {
            viewModel.getPatientDetails(request = PatientDetailsModel(_id = it))
        }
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
                    Toast.makeText(requireContext(), "Some error occurred", Toast.LENGTH_SHORT)
                        .show()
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
        binding.assessmentCard.tvDiagnosisConfirm.visibility = View.GONE
        binding.assessmentCard.tvBGViewDetail.visibility = View.GONE
        binding.assessmentCard.tvBPViewDetail.visibility = View.GONE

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
        binding.tvContact.text = response.phone_number ?: "-"
        binding.tvCVD.text = "-"
        response.cvd_risk_score?.let {
            binding.tvCVD.text = StringConverter.appendTexts(
                it,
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

        if (text != null)
            binding.assessmentCard.tvDiagnosisConfirm.visibility = View.VISIBLE

        binding.assessmentCard.tvBPValue.text = "-"
        response.avg_systolic?.toInt()?.let { systolic ->
            response.avg_diastolic?.toInt()?.let { diastolic ->
                binding.assessmentCard.tvBPValue.text =
                    getString(R.string.average_mmhg, systolic, diastolic)
                binding.assessmentCard.tvBPViewDetail.visibility = View.VISIBLE
            }
        }

        binding.assessmentCard.tvBGValue.text = "-"
        response.glucose_value?.let {
            val df = DecimalFormat("###.#")
            binding.assessmentCard.tvBGValue.text = getString(R.string.unit_mmol_l, df.format(it))
            binding.assessmentCard.tvBGViewDetail.visibility = View.VISIBLE
        }

    }

    companion object {

        const val PATIENT_ID = "Patient_ID"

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

            }
        }
    }
}