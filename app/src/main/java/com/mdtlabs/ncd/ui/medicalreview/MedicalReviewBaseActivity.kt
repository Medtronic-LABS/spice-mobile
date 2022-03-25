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
import com.mdtlabs.ncd.databinding.ActivityMedicalReviewBaseBinding
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.landing.LandingActivity
import com.mdtlabs.ncd.ui.medicalreview.fragment.FirstContinuousMedicalReviewFragment
import com.mdtlabs.ncd.ui.medicalreview.fragment.InitialEncounterFragment
import com.mdtlabs.ncd.ui.medicalreview.fragment.LifeStyleFragment
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.MedicalReviewBaseViewModel
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.PatientDetailViewModel
import dagger.hilt.android.AndroidEntryPoint
import timber.log.Timber

@AndroidEntryPoint
class MedicalReviewBaseActivity : BaseActivity(), View.OnClickListener {

    lateinit var binding: ActivityMedicalReviewBaseBinding

    private val patientViewModel: PatientDetailViewModel by viewModels()

    private val viewModel: MedicalReviewBaseViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMedicalReviewBaseBinding.inflate(layoutInflater)
        setMainContentView(binding.root, true, getString(R.string.initial_counter))
        initView()
        setListeners()
        attachObserver()
    }

    private fun attachObserver() {
        viewModel.createFirstMedicalReviewResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    replaceFragmentInId<FirstContinuousMedicalReviewFragment>(binding.fragmentContainer.id)
                }
            }
        }

        viewModel.continuousMedicalReviewResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    startAsNewActivity(Intent(this, LandingActivity::class.java))
                }
            }
        }
    }

    private fun initView() {

        val patientId = intent.getStringExtra(IntentConstants.IntentPatientID)
        patientViewModel.patientId = patientId
        val visitId = intent.getStringExtra(IntentConstants.IntentVisitId)
        patientViewModel.patientVisitId = visitId
        val bundle = Bundle().apply {
            putString(PatientInfoFragment.PATIENT_ID, patientId)
        }
        val bundleLifeStyle = Bundle().apply {
            putString(LifeStyleFragment.PATIENT_TRACK_ID, patientId)
        }

        replaceFragmentInId<PatientInfoFragment>(binding.patientDetailFragment.id, bundle = bundle, tag = PatientInfoFragment.TAG)

        replaceFragmentInId<InitialEncounterFragment>(binding.fragmentContainer.id)
        replaceFragmentInId<LifeStyleFragment>(binding.fragmentContainer.id, bundle = bundleLifeStyle)
    }

    /**
     * attach listener to view
     */
    private fun setListeners() {
        binding.ivPrescription.setOnClickListener(this)
        binding.ivInvestigation.setOnClickListener(this)
        binding.ivTreatmentPlan.setOnClickListener(this)
        binding.btnNext.setOnClickListener(this)
    }

    /**
     * listener for view on click events
     * @param view respected view clicked
     */
    override fun onClick(view: View) {
        when (view.id) {
            binding.ivPrescription.id -> {
                startActivity(
                    Intent(
                        this,
                        PrescriptionActivity::class.java
                    )
                )
            }
            binding.ivInvestigation.id, binding.tvInvestigation.id -> {
                startActivity(
                    Intent(
                        this,
                        LabTestCreateActivity::class.java
                    )
                )
            }
            R.id.ivTreatmentPlan -> {
                /*startActivity(
                    Intent(
                        this,
                        TreatmentPlanActivity::class.java
                    )
                )*/
            }

            R.id.btnNext -> {
                if (binding.btnNext.text.equals(getString(R.string.next))) {
                    viewModel.validateValues.value = 1
                } else {
                    viewModel.validateValues.value = 2
                }
            }
        }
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

    fun changeButtonTextToFinishMedicalReview() {
        binding.btnNext.text = getString(R.string.finish_review)
    }

    override fun onResume() {
        super.onResume()
        Timber.i("MedicalReviewBaseActivity - onresume")
    }
}