package com.medtroniclabs.spice.ui.enrollment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.activity.addCallback
import androidx.core.content.res.ResourcesCompat
import androidx.fragment.app.activityViewModels
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.DateUtils
import com.medtroniclabs.spice.common.StringConverter.decimalFormat
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.PatientCreateResponse
import com.medtroniclabs.spice.databinding.CardLayoutBinding
import com.medtroniclabs.spice.databinding.FragmentEnrollmentSummaryBinding
import com.medtroniclabs.spice.databinding.SummaryLayoutBinding
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.BaseFragment
import com.medtroniclabs.spice.ui.enrollment.viewmodel.EnrollmentFormBuilderViewModel
import com.medtroniclabs.spice.ui.landing.LandingActivity

class EnrollmentSummaryFragment : BaseFragment(), View.OnClickListener {

    lateinit var binding: FragmentEnrollmentSummaryBinding
    private val viewModel: EnrollmentFormBuilderViewModel by activityViewModels()
    private val BIO_DATA_CARD_INDEX = 1
    private val RESULT_CARD_INDEX = 2
    private val TREATMENT_CARD_INDEX = 3

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val callback = requireActivity().onBackPressedDispatcher.addCallback(this) {
            (activity as BaseActivity).startAsNewActivity(
                Intent(
                    activity,
                    LandingActivity::class.java
                )
            )
        }
        callback.isEnabled = true
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentEnrollmentSummaryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        hideHomeIcon(true)
        setListeners()
        addChildViews()
    }

    private fun setListeners() {
        binding.actionButton.safeClickListener(this)
    }

    private fun addChildViews() {
        binding.llRoot.removeAllViews()
        addCardView(getString(R.string.bio_data), BIO_DATA_CARD_INDEX)
        addCardView(getString(R.string.result), RESULT_CARD_INDEX)
        addCardView(
            getString(R.string.treatment_plan), TREATMENT_CARD_INDEX,
            requireContext().getColor(R.color.cobalt_blue), requireContext().getColor(R.color.white)
        )
    }

    private fun addCardView(
        cardTitle: String,
        cardCode: Int,
        cardColor: Int? = null,
        textColor: Int? = null
    ) {
        val cardBinding = CardLayoutBinding.inflate(layoutInflater)
        cardBinding.cardTitle.text = cardTitle
        cardColor?.let {
            cardBinding.viewCardBG.setBackgroundColor(it)
        }
        textColor?.let {
            cardBinding.cardTitle.setTextColor(it)
        }
        viewModel.enrollPatientLiveData.value?.data?.let {
            inflateCardChild(
                cardCode, cardBinding.llFamilyRoot,
                it
            )
        }
        binding.llRoot.addView(cardBinding.root)
    }

    private fun inflateCardChild(
        cardCode: Int,
        llFamilyRoot: LinearLayout,
        responseModel: PatientCreateResponse
    ) {

        when (cardCode) {
            BIO_DATA_CARD_INDEX -> {
                addBioDataCardDetails(llFamilyRoot, responseModel)
            }

            RESULT_CARD_INDEX -> {
                addResultCardDetails(llFamilyRoot, responseModel)
            }

            TREATMENT_CARD_INDEX -> {
                addTreatmentPlanCardDetails(llFamilyRoot, responseModel)
            }
        }

    }

    private fun addResultCardDetails(
        llFamilyRoot: LinearLayout,
        responseModel: PatientCreateResponse
    ) {
        llFamilyRoot.let { layout ->

            val diagnosisList =
                if (responseModel.is_confirm_diagnosis == true) responseModel.confirm_diagnosis else responseModel.provisional_diagnosis

            diagnosisList?.let {
                if (it.size > 0) {
                    var diagnosisText = it.joinToString(separator = ", ")
                    if (responseModel.is_confirm_diagnosis == false)
                        diagnosisText =
                            "$diagnosisText ${requireContext().getString(R.string.provisional_text)}"
                    layout.addView(inflateChildView(getString(R.string.diagnosis), diagnosisText))
                } else
                    layout.addView(
                        inflateChildView(
                            getString(R.string.diagnosis),
                            getString(R.string.none)
                        )
                    )
            }

            responseModel.bp_log?.apply {
                cvd_risk_score?.let { score ->
                    var cvdRisk = score.toString()
                    cvd_risk_level.let { level ->
                        cvdRisk = "$cvdRisk% - $level"
                    }
                    layout.addView(
                        inflateChildView(
                            getString(R.string.cvd_risk_level),
                            cvdRisk,
                            applyBoldStyle = true,
                            textColor = CommonUtils.cvdRiskColorCode(
                                score.toDouble(),
                                requireContext()
                            )
                        )
                    )
                }

                layout.addView(
                    inflateChildView(
                        getString(R.string.average_bp_text),
                        getString(
                            R.string.average_mmhg_string,
                            decimalFormat.format(avg_systolic),
                            decimalFormat.format(avg_diastolic)
                        )
                    )
                )
            }

            responseModel.glucose_log?.apply {
                var glucoseType = ""
                glucose_type?.let { type ->
                    glucoseType = type
                }
                glucose_value?.let {
                    layout.addView(
                        inflateChildView(
                            getString(R.string.bg_with_type, glucoseType.uppercase()),
                            "${CommonUtils.getDecimalFormat("###.##").format(glucose_value)} ${
                                CommonUtils.getGlucoseUnit(
                                    glucose_unit,
                                    true
                                )
                            }"
                        )
                    )
                }
            }

            responseModel.bp_log?.apply {
                bmi?.let {
                    layout.addView(inflateChildView(getString(R.string.bmi), it.toString()))
                }
            }

            if (SecuredPreference.isPHQ4Enabled()) {
                responseModel.phq4?.apply {
                    var phq4Text = ""
                    phq4_score?.let {
                        phq4Text = "$it"
                    }

                    phq4_risk_level?.let {
                        phq4Text = "$phq4Text - $it"
                    }

                    layout.addView(inflateChildView(getString(R.string.phq4_score), phq4Text))
                }
            }
        }
    }

    private fun addBioDataCardDetails(
        llFamilyRoot: LinearLayout,
        responseModel: PatientCreateResponse
    ) {
        llFamilyRoot.let { layout ->
            responseModel.enrollment?.apply {
                enrollment_date?.let {
                    layout.addView(
                        inflateChildView(
                            getString(R.string.date_of_enrollment),
                            DateUtils.convertDateTimeToDate(
                                it,
                                DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                                DateUtils.DATE_FORMAT_ddMMyy
                            )
                        )
                    )
                }

                var name = ""
                first_name?.let { name = it }
                middle_name?.let { name = "$name $it" }
                last_name?.let { name = "$name $it" }
                layout.addView(inflateChildView(getString(R.string.name), name))

                gender?.let {
                    layout.addView(
                        inflateChildView(
                            getString(R.string.gender),
                            it
                        )
                    )
                }

                age?.let {
                    layout.addView(inflateChildView(getString(R.string.age), it.toString()))
                }

                program_id?.let {
                    layout.addView(inflateChildView(getString(R.string.program_id), it.toString()))
                }

                national_id?.let {
                    layout.addView(inflateChildView(getString(R.string.national_id), it))
                }

                phone_number?.let { phnNo ->
                    val countryCode = SecuredPreference.getCountryCode() ?: ""
                    layout.addView(
                        inflateChildView(
                            getString(R.string.mobile_number),
                            "+$countryCode $phnNo"
                        )
                    )
                }

                site_name?.let {
                    layout.addView(inflateChildView(getString(R.string.facility_name), it))
                }
            }
        }
    }

    private fun addTreatmentPlanCardDetails(
        llFamilyRoot: LinearLayout,
        responseModel: PatientCreateResponse
    ) {
        llFamilyRoot.let { layout ->
            responseModel.treatment_plan?.let { treatmentPlans ->
                treatmentPlans.forEach { treatmentPlanResponse ->
                    treatmentPlanResponse.label_name?.let { frequencyType ->
                        val frequencyValue = treatmentPlanResponse.value ?: "-"
                        layout.addView(
                            inflateChildView(
                                "$frequencyType",
                                frequencyValue
                            )
                        )
                    }
                }
            }
        }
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

    companion object {
        @JvmStatic
        fun newInstance() =
            EnrollmentSummaryFragment().apply {
            }
    }

    override fun onClick(mView: View?) {

        when (mView) {
            binding.actionButton -> {
                (activity as EnrollmentFormBuilderActivity).startAsNewActivity(
                    Intent(
                        requireContext(),
                        LandingActivity::class.java
                    )
                )
            }
        }

    }
}