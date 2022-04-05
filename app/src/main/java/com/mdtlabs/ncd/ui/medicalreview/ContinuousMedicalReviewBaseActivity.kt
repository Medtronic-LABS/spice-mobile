package com.mdtlabs.ncd.ui.medicalreview

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.fragment.app.replace
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.IntentConstants
import com.mdtlabs.ncd.databinding.ActivityContinuousMedicalReviewBaseBinding
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.medicalreview.dialog.TreatmentPlanDialog
import com.mdtlabs.ncd.ui.medicalreview.fragment.PatientMedicalReviewHistory
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.PatientDetailViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ContinuousMedicalReviewBaseActivity : BaseActivity(), View.OnClickListener {

    lateinit var binding: ActivityContinuousMedicalReviewBaseBinding

    private val viewModel: PatientDetailViewModel by viewModels()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityContinuousMedicalReviewBaseBinding.inflate(layoutInflater)
        setMainContentView(binding.root, true)
        initializeView()
    }

    private fun initializeView() {
        val patientId = intent.getStringExtra(IntentConstants.IntentPatientID)
        viewModel.patientVisitId = intent.getStringExtra(IntentConstants.IntentVisitId)
        viewModel.patientId = patientId
        val bundle = Bundle().apply {
            putString(PatientInfoFragment.PATIENT_ID, patientId)
            putBoolean(PatientInfoFragment.SHOW_TOP_CARD, false)
        }
        replaceFragmentInId<PatientInfoFragment>(
            binding.patientDetailFragment.id,
            bundle = bundle,
            tag = PatientInfoFragment.TAG
        )
        replaceFragmentInId<PatientMedicalReviewHistory>(binding.patientHistoryFragment.id)

        binding.refreshLayout.setOnRefreshListener {
            viewModel.getPatientDetails(false)
            binding.refreshLayout.isRefreshing = false
        }
        binding.btnMedicalReview.setOnClickListener(this)
        binding.ivInvestigation.setOnClickListener(this)
        binding.ivPrescription.setOnClickListener(this)
        binding.ivTreatmentPlan.setOnClickListener(this)
    }

    private inline fun <reified fragment : Fragment> replaceFragmentInId(
        id: Int? = null,
        bundle: Bundle? = null,
        tag: String? = null
    ) {
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace<fragment>(id ?: binding.patientDetailFragment.id, args = bundle, tag = tag)
        }
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.btnMedicalReview -> {
                viewModel.patientDetailsResponse.value?.data?.let {
                    val intent = Intent(this, MedicalReviewBaseActivity::class.java)
                    intent.putExtra(IntentConstants.IntentPatientID, it._id)
                    intent.putExtra(IntentConstants.IntentVisitId, viewModel.patientVisitId)
                    intent.putExtra(IntentConstants.ShowContinuousMedicalReview, true)
                    startActivity(intent)
                }
            }
            binding.ivInvestigation.id, binding.tvInvestigation.id -> {
                startActivity(
                    Intent(
                        this,
                        LabTestCreateActivity::class.java
                    ).apply {
                        putExtra(IntentConstants.IntentPatientID, viewModel.patientId)
                        putExtra(IntentConstants.IntentVisitId, viewModel.patientVisitId)
                    }
                )
            }

            binding.ivPrescription.id -> {
                val intent = Intent(this, PrescriptionCopyActivity::class.java)
                intent.putExtra(IntentConstants.IntentPatientID, viewModel.patientId)
                intent.putExtra(IntentConstants.IntentVisitId, viewModel.patientVisitId)
                startActivity(intent)
            }
            R.id.ivTreatmentPlan -> {
                TreatmentPlanDialog().show(supportFragmentManager, TreatmentPlanDialog.TAG)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.getPatientDetails(false)
    }
}