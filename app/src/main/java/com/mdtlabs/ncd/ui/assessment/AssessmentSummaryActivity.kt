package com.mdtlabs.ncd.ui.assessment

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import androidx.core.content.res.ResourcesCompat
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.ActivityAssessmentSummaryBinding
import com.mdtlabs.ncd.databinding.CardLayoutBinding
import com.mdtlabs.ncd.databinding.SummaryLayoutBinding
import com.mdtlabs.ncd.ui.BaseActivity

class AssessmentSummaryActivity : BaseActivity(), View.OnClickListener {

    lateinit var binding: ActivityAssessmentSummaryBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAssessmentSummaryBinding.inflate(layoutInflater)
        setMainContentView(binding.root, true, getString(R.string.assessment_summary))
        setListeners()
        addChildViews()
    }

    private fun setListeners() {
        binding.actionButton.setOnClickListener(this)
    }

    private fun addChildViews() {
        binding.llRoot.removeAllViews()
        addCardView(getString(R.string.bio_data), 1)
        addCardView(getString(R.string.result), 2)
    }

    private fun addCardView(cardTitle: String, cardCode: Int) {
        val cardBinding = CardLayoutBinding.inflate(layoutInflater)
        cardBinding.cardTitle.text = cardTitle
        inflateCardChild(cardCode, cardBinding.llFamilyRoot)
        binding.llRoot.addView(cardBinding.root)
    }

    private fun inflateCardChild(cardCode: Int, llFamilyRoot: LinearLayout) {

        //TODO: Replace values with models once API completed.
        when (cardCode) {
            1 -> {
                llFamilyRoot.apply {
                    addView(inflateChildView(getString(R.string.name), ""))
                    addView(inflateChildView(getString(R.string.gender), ""))
                    addView(inflateChildView(getString(R.string.dob_age), ""))
                    addView(inflateChildView(getString(R.string.program_id), ""))
                    addView(inflateChildView(getString(R.string.national_id), ""))
                }
            }

            2 -> {
                llFamilyRoot.apply {
                    addView(inflateChildView(getString(R.string.diagnosis), ""))
                    addView(
                        inflateChildView(
                            getString(R.string.cvd_risk_level),
                            "",
                            applyBoldStyle = true,
                            textColor = getColor(R.color.high_risk_color)
                        )
                    )
                    addView(inflateChildView(getString(R.string.average_bp_text), ""))
                    addView(inflateChildView(getString(R.string.bg_with_type, "RBS"), ""))
                    addView(inflateChildView(getString(R.string.bmi), ""))
                    addView(inflateChildView(getString(R.string.phq4_score), ""))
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
            summaryBinding.tvValue.typeface = ResourcesCompat.getFont(this, R.font.inter_bold)
        }
        textColor?.let {
            summaryBinding.tvValue.setTextColor(it)
        }
        return summaryBinding.root
    }

    override fun onClick(mView: View?) {
        when (mView) {
            binding.actionButton -> {

            }
        }
    }

}