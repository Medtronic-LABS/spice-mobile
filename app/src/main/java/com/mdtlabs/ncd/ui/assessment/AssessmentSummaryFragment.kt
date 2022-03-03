package com.mdtlabs.ncd.ui.assessment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.content.res.ResourcesCompat
import androidx.fragment.app.activityViewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.data.assesssment.AssessmentPatientResponse
import com.mdtlabs.ncd.databinding.CardLayoutBinding
import com.mdtlabs.ncd.databinding.FragmentAssessmentSummaryBinding
import com.mdtlabs.ncd.databinding.SummaryLayoutBinding
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseFragment
import java.text.DecimalFormat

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
        binding.btnDoneSummary.setOnClickListener(this)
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
        addCardView(getString(R.string.bio_data), 1, data)
        addCardView(getString(R.string.result), 2, data)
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
        val df = DecimalFormat("###.#")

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
                                gender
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
                            addView(inflateChildView(getString(R.string.diagnosis), diagnosisString))
                        }
                    }
                    data.bp_log?.apply {
                        addView(
                            inflateChildView(
                                getString(R.string.cvd_risk_level),
                                "${df.format(cvd_risk_score)} - $cvd_risk_level",
                                applyBoldStyle = true,
                                textColor = requireContext().getColor(R.color.green_attention_color)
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
                                df.format(bmi)
                            )
                        )

                    }
                    data.glucose_log?.apply {
                        glucose_value?.apply {
                            addView(
                                inflateChildView(
                                    getString(
                                        R.string.bg_with_type,
                                        glucose_type?.uppercase() ?: "-"
                                    ), df.format(glucose_value)
                                )
                            )
                        }
                    }
                    data.phq4?.apply {
                        addView(
                            inflateChildView(
                                getString(R.string.phq4_score),
                                "${df.format(phq4_score)} - $phq4_risk_level"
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

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.btnDoneSummary -> {
                requireActivity().finish()
            }
        }
    }

}