package com.medtroniclabs.spice.ui.assessment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.fragment.app.activityViewModels
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.assesssment.AssessmentPatientResponse
import com.medtroniclabs.spice.data.assesssment.MedicalComplianceResponse
import com.medtroniclabs.spice.data.assesssment.SymptomResponse
import com.medtroniclabs.spice.databinding.CardLayoutBinding
import com.medtroniclabs.spice.databinding.FragmentAssessmentSummaryBinding
import com.medtroniclabs.spice.databinding.SummaryLayoutBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.BaseFragment
import com.medtroniclabs.spice.ui.landing.LandingActivity

class AssessmentSummaryFragment : BaseFragment(), View.OnClickListener {

    lateinit var binding: FragmentAssessmentSummaryBinding

    private val viewModel: AssessmentViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentAssessmentSummaryBinding.inflate(layoutInflater)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        attachObserver()
        attachListeners()
    }

    private fun attachListeners() {
        binding.btnDoneSummary.safeClickListener(this)
    }

    private fun attachObserver() {
        viewModel.assessmentResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let { data ->
                        addChildViews(data)
                    }
                }
            }
        }
    }


    private fun addChildViews(data: AssessmentPatientResponse) {
        binding.llRoot.removeAllViews()
        updateRedRiskDetails(data.risk_level, data.risk_message)
        addCardView(getString(R.string.bio_data), 1, data)
        addCardView(getString(R.string.result), 2, data)
    }

    private fun updateRedRiskDetails(riskLevel: String?, riskMessage: String?) {
        binding.clRedRisk.visibility =
            if (riskMessage.isNullOrBlank() || riskLevel.isNullOrBlank()) View.GONE else View.VISIBLE
        binding.tvRedRiskStatus.text = riskMessage ?: ""
        riskLevel?.let {
            when (it) {
                DefinedParams.Red_Risk_Low -> {
                    binding.ivRedRisk.setImageResource(R.drawable.ic_red_risk_green)
                    binding.clRedRisk.background =
                        ContextCompat.getDrawable(requireContext(), R.drawable.bg_red_risk_green)
                }
                DefinedParams.Red_Risk_Moderate -> {
                    binding.ivRedRisk.setImageResource(R.drawable.ic_red_risk_orange)
                    binding.clRedRisk.background =
                        ContextCompat.getDrawable(requireContext(), R.drawable.bg_red_risk_orange)
                }
                DefinedParams.Red_Risk_High -> {
                    binding.ivRedRisk.setImageResource(R.drawable.ic_red_risk_red)
                    binding.clRedRisk.background =
                        ContextCompat.getDrawable(requireContext(), R.drawable.bg_red_risk)
                }
            }
        }
    }

    private fun addCardView(cardTitle: String, cardCode: Int, data: AssessmentPatientResponse) {
        val cardBinding = CardLayoutBinding.inflate(layoutInflater)
        cardBinding.cardTitle.text = cardTitle
        inflateCardChild(cardCode, cardBinding.llFamilyRoot, data)
        binding.llRoot.addView(cardBinding.root)
    }

    private fun inflateCardChild(
        cardCode: Int,
        llFamilyRoot: LinearLayout,
        data: AssessmentPatientResponse
    ) {
        val df = CommonUtils.getDecimalFormat("###.#")

        when (cardCode) {
            1 -> {
                llFamilyRoot.apply {
                    data.patient_details?.apply {
                        addView(
                            inflateChildView(
                                getString(R.string.name),
                                "$first_name $last_name"
                            )
                        )
                        addView(
                            inflateChildView(
                                getString(R.string.gender),
                                gender.replaceFirstChar(Char::titlecase)
                            )
                        )
                        addView(
                            inflateChildView(
                                getString(R.string.age),
                                df.format(age)
                            )
                        )
                        program_id?.let { program_id ->
                            addView(
                                inflateChildView(
                                    getString(R.string.program_id),
                                    df.format(program_id)
                                )
                            )
                        }
                        addView(
                            inflateChildView(
                                getString(R.string.national_id),
                                national_id
                            )
                        )
                    }
                }
            }

            2 -> {
                llFamilyRoot.apply {
                    data.confirm_diagnosis?.let {
                        if (it.size > 0) {
                            val diagnosisString = it.joinToString(separator = ", ")
                            addView(
                                inflateChildView(
                                    getString(R.string.diagnosis),
                                    diagnosisString
                                )
                            )
                        }
                    }
                    data.bp_log?.apply {
                        addView(
                            inflateChildView(
                                getString(R.string.cvd_risk_level),
                                "${df.format(cvd_risk_score)}% - $cvd_risk_level",
                                applyBoldStyle = true,
                                textColor = CommonUtils.cvdRiskColorCode(
                                    cvd_risk_score,
                                    requireContext()
                                )
                            )
                        )
                        addView(
                            inflateChildView(
                                getString(R.string.average_bp_text),
                                getString(
                                    R.string.average_mmhg_string,
                                    df.format(avg_systolic),
                                    df.format(avg_diastolic)
                                )
                            )
                        )
                        addView(
                            inflateChildView(
                                getString(R.string.bmi),
                                CommonUtils.getDecimalFormat("###.##").format(bmi)
                            )
                        )

                    }
                    data.glucose_log?.apply {
                        glucose_value?.let { gluoseValue ->
                            addView(
                                inflateChildView(
                                    getString(
                                        R.string.bg_with_type,
                                        glucose_type?.uppercase() ?: "-"
                                    ),
                                    "${CommonUtils.getDecimalFormat("###.##").format(gluoseValue)} ${
                                        CommonUtils.getGlucoseUnit(
                                            data.glucose_log.glucose_unit,
                                            true
                                        )
                                    }"
                                )
                            )
                        }
                    }
                    if (SecuredPreference.isPHQ4Enabled()) {
                        data.phq4?.apply {
                            addView(
                                inflateChildView(
                                    getString(R.string.phq4_score),
                                    "${df.format(phq4_score)} - $phq4_risk_level"
                                )
                            )
                        }
                    }

                    data.symptoms?.apply {
                        addView(
                            inflateChildView(
                                getString(R.string.symptoms),
                                getSelectedSymptomsText(this)
                            )
                        )
                    }

                    data.medical_compliances?.apply {
                        addView(
                            inflateChildView(
                                getString(R.string.medical_adherence),
                                getSelectedMedicalComplianceText(this)
                            )
                        )
                    }
                }
            }
        }

    }

    private fun getSelectedMedicalComplianceText(list: ArrayList<MedicalComplianceResponse>): String {
        val resultString = StringBuilder()
        list.forEachIndexed { index, medicalComplianceResponse ->
            resultString.append(medicalComplianceResponse.name)
            if (list.size > 1 && index == 0) {
                resultString.append(getString(R.string.empty_space))
                resultString.append(getString(R.string.separator_hyphen))
                resultString.append(getString(R.string.empty_space))
            }
            if (!medicalComplianceResponse.other_compliance.isNullOrBlank()) {
                resultString.append(getString(R.string.empty_space))
                resultString.append(getString(R.string.separator_hyphen))
                resultString.append(getString(R.string.empty_space))
                resultString.append(medicalComplianceResponse.other_compliance.trim())
            }
            if (index > 0 && index < list.size - 1) {
                resultString.append(getString(R.string.comma_symbol))
            }
            resultString.append(getString(R.string.empty_space))
        }
        return resultString.toString()
    }

    private fun getSelectedSymptomsText(list: ArrayList<SymptomResponse>): String {
        val resultString = StringBuilder()
        list.forEachIndexed { index, symptomResponse ->
            resultString.append(symptomResponse.name)
            if (!symptomResponse.other_symptom.isNullOrBlank()) {
                resultString.append(getString(R.string.empty_space))
                resultString.append(getString(R.string.separator_hyphen))
                resultString.append(getString(R.string.empty_space))
                resultString.append(symptomResponse.other_symptom.trim())
            } else if (symptomResponse.name.startsWith(
                    "No Symptom",
                    true
                ) && !symptomResponse.type.isNullOrBlank()
            ) {
                resultString.append(getString(R.string.empty_space))
                resultString.append(getString(R.string.separator_hyphen))
                resultString.append(getString(R.string.empty_space))
                resultString.append(symptomResponse.type.trim())
            }
            if (index != list.size - 1) {
                resultString.append(getString(R.string.comma_symbol))
            }
            resultString.append(getString(R.string.empty_space))
        }
        return resultString.toString()
    }

    private fun inflateChildView(
        labelKey: String,
        value: String,
        applyBoldStyle: Boolean? = null,
        textColor: Int? = null
    ): View {
        val summaryBinding = SummaryLayoutBinding.inflate(layoutInflater)
        summaryBinding.tvKey.text = labelKey
        summaryBinding.tvValue.text = value
        summaryBinding.tvRowSeparator.text = ":"
        applyBoldStyle?.let {
            summaryBinding.tvValue.typeface =
                ResourcesCompat.getFont(requireContext(), R.font.inter_bold)
        }
        textColor?.let {
            summaryBinding.tvValue.setTextColor(it)
        }
        return summaryBinding.root
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.btnDoneSummary -> {
                (requireActivity() as BaseActivity).startAsNewActivity(
                    Intent(
                        requireActivity(),
                        LandingActivity::class.java
                    )
                )
            }
        }
    }


    companion object {
        const val TAG = "AssessmentSummaryFragment"
    }

}