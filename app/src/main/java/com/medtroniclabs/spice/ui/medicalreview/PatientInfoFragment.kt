package com.medtroniclabs.spice.ui.medicalreview

import android.graphics.Paint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.common.DateUtils
import com.medtroniclabs.spice.common.StringConverter
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.PatientDetailsModel
import com.medtroniclabs.spice.data.model.PregnancyDetails
import com.medtroniclabs.spice.databinding.FragmentPatientInfoBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseFragment
import com.medtroniclabs.spice.ui.medicalreview.dialog.*
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.PatientDetailViewModel
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.*

class PatientInfoFragment : BaseFragment(), View.OnClickListener {

    private lateinit var binding: FragmentPatientInfoBinding
    private val viewModel: PatientDetailViewModel by activityViewModels()
    private var patientDetails: PatientDetailsModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            viewModel.patientId = it.getString(PATIENT_ID)
            viewModel.topCardShow = it.getBoolean(SHOW_TOP_CARD, true)
            viewModel.showMentalHealthCard = it.getBoolean(SHOW_MENTAL_HEALTH_CARD, false)
            viewModel.isFromCMR = it.getBoolean(IS_FROM_CMR, false)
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
        viewModel.getPatientDetails(false)
        if (viewModel.topCardShow) {
            showAssessmentCard()
        } else {
            hideAssessmentCard()
        }
        showPHQScore()
        showDiagnosis()
        changeMHCardVisibility(viewModel.showMentalHealthCard)
    }

    private fun showDiagnosis() {
        binding.diagnosisGroup.visibility = if (viewModel.topCardShow) View.GONE else View.VISIBLE
    }

    private fun showPHQScore() {
        binding.phqGroup.visibility = View.GONE
        binding.gad7Group.visibility = View.GONE
        if (SecuredPreference.isPHQ4Enabled()) {
            patientDetails?.let { details ->
                if (details.is_gad7) {
                    binding.gad7Group.visibility = View.VISIBLE
                }
                if (details.is_phq9) {
                    binding.phqGroup.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun initializeViews() {
        binding.assessmentCard.tvBGViewDetail.setOnClickListener(this)
        binding.assessmentCard.tvBPViewDetail.setOnClickListener(this)
        binding.assessmentCard.tvDiagnosisConfirm.setOnClickListener(this)
        binding.assessmentCard.tvMHAssessment.setOnClickListener(this)
        binding.assessmentCard.tvgad7Assessment.setOnClickListener(this)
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

        viewModel.isMentalHealthUpdated.observe(viewLifecycleOwner) {
            viewModel.getPatientDetails(false)
        }

        viewModel.pregnancyDetails.observe(viewLifecycleOwner) {
            renderPregnancyDetails(it)
        }
    }

    private fun loadDetails(response: PatientDetailsModel?) {
        if (response == null) {
            return
        }
        patientDetails = response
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
        } ?: getString(R.string.pending_enrollment)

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
        response.bmi?.let {
            binding.tvBMI.text = DecimalFormat("###.##").format(it)
        } ?: kotlin.run {
            binding.tvBMI.text = "-"
        }

        var text: String? = null

        if (response.confirm_diagnosis?.size ?: 0 > 0) {
            text = response.confirm_diagnosis?.joinToString(separator = ", ")
        } else if (response.provisional_diagnosis?.size ?: 0 > 0) {
            text = response.provisional_diagnosis?.joinToString(separator = ", ")
        }
        if (response.is_confirm_diagnosis) {
            binding.assessmentCard.tvDiagnosisConfirm.text = getString(R.string.edit_diagnosis)
            binding.assessmentCard.tvDiagnosis.text = text ?: "-"
        } else {
            binding.assessmentCard.tvDiagnosisConfirm.text = getString(R.string.confirm_diagnoses)
            binding.assessmentCard.tvDiagnosis.text =
                text?.let { "$it ${getString(R.string.provisional_text)}" } ?: "-"
        }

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

        if (response.is_pregnant) {
            renderPregnancyDetails(response.pregnancy_details)
        }

        if (viewModel.showMentalHealthCard) {
            var assessmentDetails = getString(R.string.separator_hyphen)
            binding.assessmentCard.tvMHAssessment.visibility = View.GONE
            binding.assessmentCard.tvgad7Assessment.visibility = View.GONE
            binding.assessmentCard.tvMHAssessment.text = getString(R.string.start_assessment)
            binding.assessmentCard.tvgad7Assessment.text = getString(R.string.start_assessment)
            if (response.phq4_score == null) {
                binding.assessmentCard.tvMHAssessment.visibility = View.VISIBLE
                binding.assessmentCard.tvMHAssessment.tag = DefinedParams.PHQ4
            } else {
                binding.assessmentCard.tvMHAssessment.visibility = View.VISIBLE
                binding.assessmentCard.tvMHAssessment.tag = DefinedParams.PHQ9
                response.phq9_score?.let { phq9Text ->
                    assessmentDetails = getString(R.string.phq9_score, "- $phq9Text")
                    response.phq9_risk_level?.let { risk ->
                        if (risk.isNotEmpty()) {
                            assessmentDetails = "$assessmentDetails, $risk"
                        }
                    }
                }
                response.gad7_score?.let { gad7Text ->
                    var gad7 = getString(R.string.gad7_score, "- $gad7Text")
                    response.gad7_risk_level?.let { risk ->
                        if (risk.isNotEmpty()) {
                            gad7 = "$gad7, $risk"
                        }
                    }
                    if (assessmentDetails == getString(R.string.separator_hyphen)) {
                        binding.assessmentCard.tvMHAssessment.tag = DefinedParams.GAD7
                        binding.assessmentCard.tvMHAssessment.visibility = View.GONE
                        binding.assessmentCard.tvgad7Assessment.visibility = View.VISIBLE
                        assessmentDetails = gad7
                    } else {
                        binding.assessmentCard.tvgad7Assessment.visibility = View.VISIBLE
                        binding.assessmentCard.tvMHAssessment.visibility = View.VISIBLE
                        binding.assessmentCard.tvgad7Assessment.text = getString(R.string.start_gad7)
                        binding.assessmentCard.tvMHAssessment.text = getString(R.string.start_phq9)
                        assessmentDetails = "$assessmentDetails / $gad7"
                    }
                }
            }
            binding.assessmentCard.tvMHValue.text = assessmentDetails
        }

        if (!viewModel.topCardShow) {
            binding.tvPHQ.text = "-"
            response.phq9_score?.toString()?.let {
                if (it.isNotEmpty())
                    binding.tvPHQ.text = it
            }
            binding.tvDiagnosis.text = binding.assessmentCard.tvDiagnosis.text
        }
    }

    private fun renderPregnancyDetails(pregnancyDetails: PregnancyDetails?) {
        patientDetails?.let { patientDetails ->
            if (SecuredPreference.isPregnancyWorkFlowEnabled()
                && patientDetails.gender == DefinedParams.Female) {
                binding.pregnancyGroup.visibility = View.VISIBLE
                binding.tvPregnancyId.text = getString(R.string.hypen_symbol)
                if (viewModel.isFromCMR) {
                    binding.btnEditPregnancy.setOnClickListener(this)
                    binding.btnEditPregnancy.visibility = View.VISIBLE
                    binding.btnEditPregnancy.paintFlags = Paint.UNDERLINE_TEXT_FLAG
                } else {
                    binding.btnEditPregnancy.visibility = View.INVISIBLE
                }
                pregnancyDetails?.let { pregnancy ->
                    var menstrualDate: Date? = null
                    pregnancy.last_menstrual_period_date?.let {
                        menstrualDate = SimpleDateFormat(DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ, Locale.ENGLISH)
                            .parse(it)
                    }
                    var deliveryDate: Date? = null
                    pregnancy.estimated_delivery_date?.let {
                        deliveryDate = SimpleDateFormat(DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ, Locale.ENGLISH)
                            .parse(it)
                    }
                    CommonUtils.calculateGestationalAge(menstrualDate, deliveryDate)?.let {
                        binding.tvPregnancyId.text = "$it Weeks"
                    }
                }
            }
        }
    }

    companion object {

        const val PATIENT_ID = "Patient_ID"
        const val TAG = "PatientInfoFragment"
        const val SHOW_TOP_CARD = "show_top_card"
        const val SHOW_MENTAL_HEALTH_CARD = "show_mental_health"
        const val IS_FROM_CMR = "is_from_cmr"

        @JvmStatic
        fun newInstance(patientId: String? = null, showTopCard: Boolean = true) =
            PatientInfoFragment().apply {
                arguments = Bundle().apply {
                    putString(PATIENT_ID, patientId)
                    putBoolean(SHOW_TOP_CARD, showTopCard)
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
                ConfirmDiagnosisDialog.newInstance(false)
                    .show(childFragmentManager, ConfirmDiagnosisDialog.TAG)
            }
            binding.assessmentCard.tvMHAssessment.id -> {
                var type = binding.assessmentCard.tvMHAssessment.tag.toString()
                if (type.isEmpty()) {
                    type = DefinedParams.PHQ9
                }
                MentalHealthAssessmentDialog(assessmentType = type).show(
                    childFragmentManager,
                    MentalHealthAssessmentDialog.TAG
                )
            }
            binding.assessmentCard.tvgad7Assessment.id -> {
                MentalHealthAssessmentDialog(assessmentType = DefinedParams.GAD7).show(
                    childFragmentManager,
                    MentalHealthAssessmentDialog.TAG
                )
            }
            binding.btnEditPregnancy.id -> {
                viewModel.allowDismiss = false
                PregnantDetailsDialogFragment(pregnancyListener).show(
                    childFragmentManager,
                    PregnantDetailsDialogFragment.TAG
                )
            }
        }
    }

    private val pregnancyListener = object : PregnancySubmitListener {
        override fun onSubmit(isSubmitComplete: Boolean) {
            if (isSubmitComplete) {
                viewModel.pregnancyCreateResponse.value?.let { value ->
                    value.data?.let { patientData ->
                        val periodDate = patientData.get(DefinedParams.last_menstrual_period_date)
                        val deliveryDate = patientData.get(DefinedParams.estimated_delivery_date)
                        if (periodDate != null && periodDate is String) {
                            if (deliveryDate != null && deliveryDate is String) {
                                renderPregnancyDetails(PregnancyDetails(periodDate, deliveryDate))
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
    }

    fun hideAssessmentCard() {
        binding.assessmentCard.root.visibility = View.GONE
    }

    fun showAssessmentCard() {
        binding.assessmentCard.root.visibility = View.VISIBLE
    }

    fun changeMHCardVisibility(value: Boolean) {
        binding.assessmentCard.cardMH.visibility = if (value) View.VISIBLE else View.GONE
    }
}