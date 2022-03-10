package com.mdtlabs.ncd.ui.medicalreview

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.fragment.app.replace
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.IntentConstants
import com.mdtlabs.ncd.databinding.ActivityMedicalReviewBaseBinding
import com.mdtlabs.ncd.ui.BaseActivity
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

        val patientId = intent.getStringExtra(IntentConstants.IntentPatientID)

        val bundle = Bundle().apply {
            putString(PatientInfoFragment.PATIENT_ID, patientId)
        }

        replaceFragmentInId<PatientInfoFragment>(binding.patientDetailFragment.id, bundle = bundle)

        replaceFragmentInId<InitialEncounterFragment>(binding.fragmentContainer.id)
    }

    /**
     * attach listener to view
     */
    private fun setListeners() {
        binding.ivInvestigation.setOnClickListener(this)
        binding.ivTreatmentPlan.setOnClickListener(this)
    }

    /**
     * listener for view on click events
     * @param view respected view clicked
     */
    override fun onClick(view: View) {
        when (view.id) {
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

    inline fun <reified fragment : Fragment> replaceFragmentInId(id: Int?=null, bundle: Bundle?=null) {
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace<fragment>(id ?: binding.patientDetailFragment.id, args = bundle)
        }
    }
}