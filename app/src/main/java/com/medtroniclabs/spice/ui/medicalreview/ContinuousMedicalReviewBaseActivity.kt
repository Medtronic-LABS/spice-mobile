package com.medtroniclabs.spice.ui.medicalreview

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.widget.PopupMenu
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.fragment.app.replace
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.analytics.FirebaseEventConstants
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.appextensions.safePopupMenuClickListener
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.data.model.BadgeResponseModel
import com.medtroniclabs.spice.databinding.ActivityContinuousMedicalReviewBaseBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.UIConstants
import com.medtroniclabs.spice.ui.landing.LandingActivity
import com.medtroniclabs.spice.ui.medicalreview.dialog.TreatmentPlanDialog
import com.medtroniclabs.spice.ui.medicalreview.fragment.PatientMedicalReviewHistory
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.MedicalReviewBaseViewModel
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.PatientDetailViewModel
import com.medtroniclabs.spice.ui.patientedit.PatientEditActivity
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ContinuousMedicalReviewBaseActivity : BaseActivity(), View.OnClickListener {

    lateinit var binding: ActivityContinuousMedicalReviewBaseBinding

    private val viewModel: PatientDetailViewModel by viewModels()
    private val medicalReviewBaseViewModel: MedicalReviewBaseViewModel by viewModels()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityContinuousMedicalReviewBaseBinding.inflate(layoutInflater)
        setMainContentView(binding.root, true, homeAndBackVisibility = Pair(true, null), callback = {
            logFirebaseEvent(
                if (viewModel.origin == DefinedParams.Patients)
                    FirebaseEventConstants.mp_back_button else FirebaseEventConstants.mr_back_button
            )
            this@ContinuousMedicalReviewBaseActivity.finish()
        }, callbackHome = {
            onHomeClicked()
        })
        initializeView()
        attachObserver()
    }


    private fun onMoreIconClicked(view: View) {
        val popupMenu = PopupMenu(this@ContinuousMedicalReviewBaseActivity, view)
        popupMenu.menuInflater.inflate(R.menu.menu_patient_edit, popupMenu.menu)
        popupMenu.safePopupMenuClickListener(object :android.widget.PopupMenu.OnMenuItemClickListener,
            PopupMenu.OnMenuItemClickListener {
            override fun onMenuItemClick(menuItem: MenuItem): Boolean {
                onPatientEditMenuItemClick(menuItem.itemId)
                return true
            }
        })
        popupMenu.setForceShowIcon(true)
        popupMenu.show()
    }

    private fun onPatientEditMenuItemClick(itemId: Int) {
        when(itemId) {
            R.id.patient_edit -> {
                viewModel.patientDetails?.let { model ->
                    val intent = Intent(this@ContinuousMedicalReviewBaseActivity, PatientEditActivity::class.java)
                    intent.putExtra(DefinedParams.Patient_Id, model.patientId)
                    intent.putExtra(DefinedParams.PatientTrackId, model._id)
                    intent.putExtra(DefinedParams.fromMedicalReview,true)
                    startActivity(intent)
                }
            }
        }
    }


    private fun onHomeClicked() {
        logFirebaseEvent(FirebaseEventConstants.mr_home_button)
        startAsNewActivity(Intent(this, LandingActivity::class.java))
    }

    private fun attachObserver() {
        viewModel.patientDetailsResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> showLoading()
                ResourceState.ERROR -> hideLoading()
                ResourceState.SUCCESS -> {
                    setRedRiskPatient(resourceState.data?.isRedRiskPatient)
                    viewModel.patientDetails = resourceState.data
                    val isPatientEnrolled = (resourceState.data?.patientId ?: 0) > 0
                    showVerticalMoreIcon(
                        isPatientEnrolled,
                        callback = { view ->
                            onMoreIconClicked(view)
                        })
                }
            }
        }
        medicalReviewBaseViewModel.badgeCountResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let {
                        loadBadgeCount(it)
                    }
                }
            }
        }
    }

    private fun loadBadgeCount(badgeResponseModel: BadgeResponseModel) {
        badgeResponseModel.let {
            val prescriptionCount: Int = it.prescriptionDaysCompletedCount ?: 0
            binding.ivPBatchCount.text = prescriptionCount.toString()
            binding.ivPBatchCount.visibility =
                if (prescriptionCount > 0) View.VISIBLE else View.INVISIBLE

            val investigationCount: Int = it.nonReviewedTestCount ?: 0
            binding.ivIBatchCount.text = investigationCount.toString()
            binding.ivIBatchCount.visibility =
                if (investigationCount > 0) View.VISIBLE else View.INVISIBLE

            val nutritionCount: Int = it.nutritionLifestyleReviewedCount ?: 0
            binding.ivLSBadgeCount.text = nutritionCount.toString()
            binding.ivLSBadgeCount.visibility =
                if (nutritionCount > 0) View.VISIBLE else View.INVISIBLE
        }
    }

    private fun initializeView() {
        val patientId = intent.getLongExtra(IntentConstants.IntentPatientID, -1)
        viewModel.origin = intent.getStringExtra(DefinedParams.Origin)
        viewModel.patientVisitId = intent.getLongExtra(IntentConstants.IntentVisitId, -1L)
        viewModel.patientId = patientId
        medicalReviewBaseViewModel.patientTrackId = patientId
        val bundle = Bundle().apply {
            putLong(PatientInfoFragment.PATIENT_ID, patientId)
            putBoolean(PatientInfoFragment.SHOW_TOP_CARD, false)
            putBoolean(PatientInfoFragment.IS_FROM_CMR, true)
        }
        replaceFragmentInId<PatientInfoFragment>(
            binding.patientDetailFragment.id,
            bundle = bundle,
            tag = PatientInfoFragment.TAG
        )
        replaceFragmentInId<PatientMedicalReviewHistory>(binding.patientHistoryFragment.id, bundle = Bundle().apply {
            putString(DefinedParams.Origin, viewModel.origin)
        })

        binding.refreshLayout.setOnRefreshListener {
            swipeRefresh()
        }
        binding.ivLifestyle.safeClickListener(this)
        binding.btnMedicalReview.safeClickListener(this)
        binding.ivInvestigation.safeClickListener(this)
        binding.ivPrescription.safeClickListener(this)
        binding.ivTreatmentPlan.safeClickListener(this)

        if (CommonUtils.isNurse()) {
            binding.bottomNavigationView.visibility = View.GONE
            binding.btnMedicalReview.visibility = View.GONE
        } else {
            binding.bottomNavigationView.visibility = View.VISIBLE
            binding.btnMedicalReview.visibility = View.VISIBLE
        }
    }

    private fun swipeRefresh() {
        viewModel.getPatientDetails(false)
        if (!CommonUtils.isNurse())
            medicalReviewBaseViewModel.getBadgeCount()
        binding.refreshLayout.isRefreshing = false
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
                logFirebaseEvent(FirebaseEventConstants.mp_start_medical_review)
                viewModel.patientDetailsResponse.value?.data?.let {
                    val intent = Intent(this, MedicalReviewBaseActivity::class.java)
                    intent.putExtra(IntentConstants.IntentPatientID, it._id)
                    intent.putExtra(IntentConstants.IntentVisitId, viewModel.patientVisitId)
                    intent.putExtra(IntentConstants.ShowContinuousMedicalReview, true)
                    startActivity(intent)
                }
            }
            binding.ivInvestigation.id, binding.tvInvestigation.id -> {
                logFirebaseEvent(FirebaseEventConstants.mr_footer_investigation)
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
                logFirebaseEvent(FirebaseEventConstants.mr_footer_prescription)
                val intent = Intent(this, PrescriptionCopyActivity::class.java)
                intent.putExtra(IntentConstants.IntentPatientID, viewModel.patientId)
                intent.putExtra(IntentConstants.IntentVisitId, viewModel.patientVisitId)
                startActivity(intent)
            }
            R.id.ivTreatmentPlan -> {
                logFirebaseEvent(FirebaseEventConstants.mr_footer_treatment_plan)
                if(connectivityManager.isNetworkAvailable())
                    TreatmentPlanDialog().show(supportFragmentManager, TreatmentPlanDialog.TAG)
                else
                    showErrorDialogue(getString(R.string.error),UIConstants.noInternetMessage, false){}
            }

            binding.ivLifestyle.id -> {
                logFirebaseEvent(FirebaseEventConstants.mr_footer_lifestyle)
                startActivity(
                    Intent(
                        this,
                        LifestyleBaseActivity::class.java
                    ).apply {
                        putExtra(IntentConstants.IntentPatientID, viewModel.patientId)
                        putExtra(IntentConstants.IntentVisitId, viewModel.patientVisitId)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        swipeRefresh()
    }
}