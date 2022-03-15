package com.mdtlabs.ncd.ui.medicalreview

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.IntentConstants
import com.mdtlabs.ncd.data.model.SearchResponse
import com.mdtlabs.ncd.databinding.ActivityMedicalReviewBaseBinding
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.medicalreview.dialog.BPDialog
import com.mdtlabs.ncd.ui.medicalreview.dialog.BloodGlucoseDialog
import com.mdtlabs.ncd.ui.medicalreview.fragment.InitialEncounterFragment

class MedicalReviewBaseActivity : BaseActivity(), View.OnClickListener {

    lateinit var binding: ActivityMedicalReviewBaseBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMedicalReviewBaseBinding.inflate(layoutInflater)
        setMainContentView(binding.root, true, getString(R.string.initial_counter))
        initView()
        setListeners()
    }

    private fun initView() {
        binding.layoutEnrollment.tvKey.text = getString(R.string.date_of_enrollment)
        binding.layoutProgramId.tvKey.text = getString(R.string.program_id)
        binding.layoutNationalId.tvKey.text = getString(R.string.national_id)
        binding.layoutContactNumber.tvKey.text = getString(R.string.contact_number)

        binding.layoutEnrollment.tvValue.text = "12 Feb, 2021"
        binding.layoutProgramId.tvValue.text = "382031"
        binding.layoutNationalId.tvValue.text = "234881234"
        binding.layoutContactNumber.tvValue.text = "+254 721010203"

        binding.lastAssessment.tvKey.text = getString(R.string.last_assessment)
        binding.layoutCVDRisk.tvKey.text = getString(R.string.cvd_risk)
        binding.layoutBMI.tvKey.text = getString(R.string.bmi)
        binding.layoutPHQ4.tvKey.text = getString(R.string.phq4_score)

        binding.lastAssessment.tvValue.text = "3 Jan, 2022"
        binding.layoutCVDRisk.tvValue.text = "27%- High"
        binding.layoutBMI.tvValue.text = "26"
        binding.layoutPHQ4.tvValue.text = "6"

        val id = intent.getSerializableExtra(IntentConstants.IntentPatientID)
        Log.d("MedicalReviewBaseActivityTag", id.toString())

        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, InitialEncounterFragment()).commit()
    }

    /**
     * attach listener to view
     */
    private fun setListeners() {
        binding.BPViewDetails.setOnClickListener(this)
        binding.glucoseViewDetail.setOnClickListener(this)
        binding.ivInvestigation.setOnClickListener(this)
        binding.ivTreatmentPlan.setOnClickListener(this)
    }

    /**
     * listener for view on click events
     * @param view respected view clicked
     */
    override fun onClick(view: View) {
        when (view.id) {
            R.id.BPViewDetails -> {
                BPDialog.newInstance().show(supportFragmentManager, BPDialog.TAG)
            }
            R.id.glucoseViewDetail -> {
                BloodGlucoseDialog.newInstance().show(supportFragmentManager, BloodGlucoseDialog.TAG)
            }
            R.id.ivInvestigation -> {
                startActivity(
                    Intent(
                        this,
                        LabTestCreateActivity::class.java
                    )
                )
            }
            R.id.ivTreatmentPlan -> {
                startActivity(
                    Intent(
                        this,
                        TreatmentPlanActivity::class.java
                    )
                )
            }
        }
    }
}