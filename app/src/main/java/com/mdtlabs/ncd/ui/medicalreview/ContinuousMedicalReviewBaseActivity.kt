package com.mdtlabs.ncd.ui.medicalreview

import android.os.Bundle
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.fragment.app.replace
import com.mdtlabs.ncd.common.IntentConstants
import com.mdtlabs.ncd.databinding.ActivityContinuousMedicalReviewBaseBinding
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.medicalreview.fragment.PatientMedicalReviewHistory
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ContinuousMedicalReviewBaseActivity : BaseActivity() {

    lateinit var binding: ActivityContinuousMedicalReviewBaseBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityContinuousMedicalReviewBaseBinding.inflate(layoutInflater)
        setMainContentView(binding.root)
        initializeView()
    }

    private fun initializeView() {
        val patientId = intent.getStringExtra(IntentConstants.IntentPatientID)

        val bundle = Bundle().apply {
            putString(PatientInfoFragment.PATIENT_ID, patientId)
        }

        replaceFragmentInId<PatientInfoFragment>(binding.patientDetailFragment.id, bundle = bundle)

        replaceFragmentInId<PatientMedicalReviewHistory>(binding.patientHistoryFragment.id)

    }

    private inline fun <reified fragment : Fragment> replaceFragmentInId(
        id: Int? = null,
        bundle: Bundle? = null
    ) {
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace<fragment>(id ?: binding.patientDetailFragment.id, args = bundle)
        }
    }

}