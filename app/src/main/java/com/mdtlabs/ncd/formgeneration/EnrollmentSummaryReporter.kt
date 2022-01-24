package com.mdtlabs.ncd.formgeneration

import android.content.Context
import android.content.ContextWrapper
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.CardLayoutBinding
import com.mdtlabs.ncd.databinding.SummaryLayoutBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams.id
import com.mdtlabs.ncd.ui.enrollment.model.EnrollmentSummaryResponse

class EnrollmentSummaryReporter(
    var context: Context,
    private val parentLayout: LinearLayout,
) : ContextWrapper(context) {

    private val rootSuffix = "rootView"
    private val resultRootSuffix = "resultRootView"
    private val bioDataRootSuffix = "bioRootView"

    fun populateViews(enrollmentSummaryResponse: EnrollmentSummaryResponse) {
        parentLayout.removeAllViews()
        parentLayout.addView(initialCardLayout(getString(R.string.bio_data), bioDataRootSuffix))
        parentLayout.addView(initialCardLayout(getString(R.string.result), resultRootSuffix))

        enrollmentSummaryResponse.details.forEach { summaryDetail ->
            if (summaryDetail.value is String || summaryDetail.value is Number) {
                when {
                    EnrollmentSummaryConstants.enrollmentSummaryBioDataIds.contains(summaryDetail.key) -> {
                        createSummaryView(
                            getFamilyView(getFormBioDataView()),
                            summaryDetail.toPair()
                        )
                    }
                    EnrollmentSummaryConstants.enrollmentSummaryResultIds.contains(summaryDetail.key) -> {
                        createSummaryView(
                            getFamilyView(getFormResultView()),
                            summaryDetail.toPair()
                        )
                    }
                }
            }
        }
    }

    private fun getFamilyView(family: String?): LinearLayout? {
        family ?: return null
        return parentLayout.findViewWithTag(family)
    }

    private fun initialCardLayout(title: String, tag: String): View {
        val binding = CardLayoutBinding.inflate(LayoutInflater.from(context))
        binding.llFamilyRoot.tag = tag
        binding.cardTitle.text = title
        return binding.root
    }

    private fun createSummaryView(layout: LinearLayout?, pair: Pair<String, Any>) {
        val binding = SummaryLayoutBinding.inflate(LayoutInflater.from(context))
        binding.root.tag = id + rootSuffix
        binding.tvValue.text = pair.second.toString()

        binding.tvKey.text = when (pair.first) {
            "date_of_enrollment" -> {
                getString(R.string.date_of_enrollment)
            }
            "name" -> {
                getString(R.string.name)
            }
            "gender" -> {
                getString(R.string.gender)
            }
            "age" -> {
                getString(R.string.age)
            }
            "program_id" -> {
                getString(R.string.program_id)
            }
            "national_id" -> {
                getString(R.string.national_id)
            }
            "phone_number" -> {
                getString(R.string.mobile_number)
            }
            "facility_name" -> {
                getString(R.string.facility_name)
            }
            "diagnosis" -> {
                getString(R.string.diagnosis)
            }
            "cvd_risk_level" -> {
                getString(R.string.cvd_risk_level)
            }
            "average_bp" -> {
                getString(R.string.average_bp_)
            }
            "blood_glucose_rbs" -> {
                getString(R.string.blood_glucose_rbs)
            }
            "bmi" -> {
                getString(R.string.bmi)
            }
            "phq4_score" -> {
                getString(R.string.phq4_score)
            }
            else -> {
                pair.first
            }
        }
        layout?.addView(binding.root)
    }

    private fun getFormResultView(): String {
        return resultRootSuffix
    }

    private fun getFormBioDataView(): String {
        return bioDataRootSuffix
    }

}