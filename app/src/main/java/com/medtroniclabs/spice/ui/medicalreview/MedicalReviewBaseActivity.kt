package com.medtroniclabs.spice.ui.medicalreview

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ScrollView
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.core.widget.NestedScrollView
import androidx.fragment.app.Fragment
import androidx.fragment.app.add
import androidx.fragment.app.commit
import androidx.fragment.app.replace
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.analytics.FirebaseEventConstants
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.databinding.ActivityMedicalReviewBaseBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.UIConstants
import com.medtroniclabs.spice.ui.landing.LandingActivity
import com.medtroniclabs.spice.ui.medicalreview.dialog.TreatmentPlanDialog
import com.medtroniclabs.spice.ui.medicalreview.fragment.FirstContinuousMedicalReviewFragment
import com.medtroniclabs.spice.ui.medicalreview.fragment.InitialEncounterFragment
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.MedicalReviewBaseViewModel
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.PatientDetailViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MedicalReviewBaseActivity : BaseActivity(), View.OnClickListener {

    lateinit var binding: ActivityMedicalReviewBaseBinding

    private val patientViewModel: PatientDetailViewModel by viewModels()

    private val viewModel: MedicalReviewBaseViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
        binding = ActivityMedicalReviewBaseBinding.inflate(layoutInflater)
        setMainContentView(
            binding.root,
            true,
            getString(R.string.initial_counter),
            isHomeVisible = true,
            callback = {
                backNavigation(true)
            },
            callbackHome = {
                backNavigation(false)
            })
        initView()
        setListeners()
        attachObserver()
    }

    private fun backNavigation(isBack: Boolean) {

        val event = if (isBack) {
            if (viewModel.origin == DefinedParams.Patients)
                FirebaseEventConstants.mp_back_button
            else
                FirebaseEventConstants.mr_back_button
        } else
            FirebaseEventConstants.mr_home_button
        logFirebaseEvent(event)
        showOnBackPressedAlert(isBack)
    }

    private fun attachObserver() {
        viewModel.badgeCountResponse.observe(this) { resourceState ->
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
                        val prescriptionCount: Int = it.prescriptionDayscompletedcount ?: 0
                        binding.ivPBatchCount.text = prescriptionCount.toString()
                        binding.ivPBatchCount.visibility =
                            if (prescriptionCount > 0) View.VISIBLE else View.INVISIBLE

                        val investigationCount: Int = it.nonreviewedTestcount ?: 0
                        binding.ivIBatchCount.text = investigationCount.toString()
                        binding.ivIBatchCount.visibility =
                            if (investigationCount > 0) View.VISIBLE else View.INVISIBLE

                        val nutritionCount: Int = it.nutritionLifestyleReviewedCount ?: 0
                        binding.ivLSBadgeCount.text = nutritionCount.toString()
                        binding.ivLSBadgeCount.visibility =
                            if (nutritionCount > 0) View.VISIBLE else View.INVISIBLE
                    }
                }
            }
        }
    }

    private fun initView() {
        viewModel.ShowContinuousMedicalReview =
            intent.getBooleanExtra(IntentConstants.ShowContinuousMedicalReview, false)
        viewModel.origin = intent.getStringExtra(DefinedParams.Origin)
        val patientId = intent.getStringExtra(IntentConstants.IntentPatientID)
        patientViewModel.patientId = patientId
        val visitId = intent.getStringExtra(IntentConstants.IntentVisitId)
        patientViewModel.patientVisitId = visitId
        viewModel.validateFlg.value = 0
        supportFragmentManager.beginTransaction()
            .replace(R.id.firstContinuousContainer, FirstContinuousMedicalReviewFragment())
            .commit()
        patientId?.let {
            viewModel.patientTrackId = it
        }
        val bundle = Bundle().apply {
            putString(PatientInfoFragment.PATIENT_ID, patientId)
            if (viewModel.ShowContinuousMedicalReview)
                putBoolean(
                    PatientInfoFragment.SHOW_MENTAL_HEALTH_CARD,
                    SecuredPreference.isPHQ4Enabled()
                )

        }
        replaceFragmentInId<PatientInfoFragment>(
            binding.patientDetailFragment.id,
            bundle = bundle,
            tag = PatientInfoFragment.TAG,
            isAdd = true
        )
        if (viewModel.ShowContinuousMedicalReview) {
            viewModel.validateValues.value = 1
            binding.patientMedicalHistoryFragment.visibility = View.VISIBLE
            val bundle = Bundle().apply {
                putBoolean(IntentConstants.isFromCMR, true)
                putString(DefinedParams.Origin, viewModel.origin)
            }
            replaceFragmentInId<MedicalReviewHistoryFragment>(
                binding.patientMedicalHistoryFragment.id,
                bundle = bundle
            )
            showHideContainer()
        } else {
            binding.patientMedicalHistoryFragment.visibility = View.GONE
            replaceFragmentInId<InitialEncounterFragment>(
                binding.fragmentContainer.id,
                isAdd = true
            )
        }

        binding.refreshLayout.setOnRefreshListener {
            swipeRefresh(false)
        }
    }

    fun swipeRefresh(onlyPatientDetails: Boolean) {
        patientViewModel.getPatientDetails(false)
        if (!onlyPatientDetails)
            fetchBadgeCount()
        binding.refreshLayout.isRefreshing = false
    }

    private fun fetchBadgeCount() {
        viewModel.getBadgeCount()
    }

    /**
     * attach listener to view
     */
    private fun setListeners() {
        binding.ivLifestyle.safeClickListener(this)
        binding.ivPrescription.safeClickListener(this)
        binding.ivInvestigation.safeClickListener(this)
        binding.ivTreatmentPlan.safeClickListener(this)
        binding.tvInvestigation.safeClickListener(this)
        binding.btnNext.safeClickListener(this)
    }

    /**
     * listener for view on click events
     * @param view respected view clicked
     */
    override fun onClick(view: View) {
        when (view.id) {
            binding.ivPrescription.id -> {
                logFirebaseEvent(FirebaseEventConstants.mr_footer_prescription)
                val intent = Intent(this, PrescriptionCopyActivity::class.java)
                intent.putExtra(IntentConstants.IntentPatientID, patientViewModel.patientId)
                intent.putExtra(IntentConstants.IntentVisitId, patientViewModel.patientVisitId)
                startActivity(intent)
            }
            binding.ivInvestigation.id, binding.tvInvestigation.id -> {
                logFirebaseEvent(FirebaseEventConstants.mr_footer_investigation)
                startActivity(
                    Intent(
                        this,
                        LabTestCreateActivity::class.java
                    ).apply {
                        putExtra(IntentConstants.IntentPatientID, viewModel.patientTrackId)
                        putExtra(IntentConstants.IntentVisitId, patientViewModel.patientVisitId)
                    }
                )
            }
            R.id.ivTreatmentPlan -> {
                logFirebaseEvent(FirebaseEventConstants.mr_footer_treatment_plan)
                if (connectivityManager.isNetworkAvailable())
                    TreatmentPlanDialog().show(supportFragmentManager, TreatmentPlanDialog.TAG)
                else
                    showErrorDialogue(
                        getString(R.string.error),
                        UIConstants.noInternetMessage,
                        false,
                        {})
            }
            binding.ivLifestyle.id -> {
                logFirebaseEvent(FirebaseEventConstants.mr_footer_lifestyle)
                startActivity(
                    Intent(
                        this,
                        LifestyleBaseActivity::class.java
                    ).apply {
                        putExtra(IntentConstants.IntentPatientID, viewModel.patientTrackId)
                        putExtra(IntentConstants.IntentVisitId, patientViewModel.patientVisitId)
                    }
                )
            }

            R.id.btnNext -> {
                when (viewModel.validateFlg.value?.let {
                    viewModel.validateValues.value?.minus(
                        it
                    )
                }) {
                    0, null -> {
                        viewModel.validateValues.value = 1
                    }
                    1 -> {
                        viewModel.validateValues.value = 2
                    }
                    else -> {
                        viewModel.validateValues.value = 3
                    }
                }
            }
        }
    }

    fun showHideContainer()
    {
        when(viewModel.validateValues.value)
        {
            /**
             * If validation success, hiding initial and making firstContinuous container visible
             */
             1 -> {
                binding.fragmentContainer.visibility = View.GONE
                binding.firstContinuousContainer.visibility = View.VISIBLE
            }
            /**
             * If validation success, replacing first continuous with medical summary
             */
            2 -> {
                supportFragmentManager.beginTransaction()
                    .replace(R.id.firstContinuousContainer, MedicalSummaryFragment())
                    .commit()
                if (viewModel.ShowContinuousMedicalReview) {
                    binding.patientMedicalHistoryFragment.visibility = View.GONE
                }
                val fragment = supportFragmentManager.findFragmentByTag(PatientInfoFragment.TAG)
                fragment?.let {
                    (it as PatientInfoFragment).hideAssessmentCard()
                }
            }
        }
    }

    inline fun <reified fragment : Fragment> replaceFragmentInId(
        id: Int? = null,
        bundle: Bundle? = null,
        tag: String? = null,
        backStack: String? = null,
        isAdd: Boolean? = false
    ) {
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            if (isAdd == true)
                add<fragment>(id ?: binding.patientDetailFragment.id, args = bundle, tag = tag)
            else {
                if (backStack == null)
                    replace<fragment>(
                        id ?: binding.patientDetailFragment.id,
                        args = bundle,
                        tag = tag
                    )
                else
                    replace<fragment>(
                        id ?: binding.patientDetailFragment.id,
                        args = bundle,
                        tag = tag
                    ).addToBackStack(backStack)
            }
        }
        binding.nestedScrollViewID.fullScroll(ScrollView.FOCUS_UP)
    }

    fun changeButtonTextToFinishMedicalReview(buttonText: String, tag: String) {
        binding.btnNext.text = buttonText
        binding.btnNext.tag = tag
    }

    override fun onResume() {
        super.onResume()
        fetchBadgeCount()
    }

    fun showMedicalSummaryFragment() {
        if (viewModel.ShowContinuousMedicalReview) {
            binding.patientMedicalHistoryFragment.visibility = View.GONE
        }
        replaceFragmentInId<MedicalSummaryFragment>(
            binding.firstContinuousContainer.id,
            backStack = MedicalSummaryFragment.TAG
        )
        val fragment = supportFragmentManager.findFragmentByTag(PatientInfoFragment.TAG)
        fragment?.let {
            (it as PatientInfoFragment).hideAssessmentCard()
        }
    }

    private fun showOnBackPressedAlert(isBack: Boolean) {
        val firstReviewFragment =
            supportFragmentManager.findFragmentByTag(FirstContinuousMedicalReviewFragment.TAG)
        val patientInfoFragment = supportFragmentManager.findFragmentByTag(PatientInfoFragment.TAG)

        if ((viewModel.validateFlg.value ?: 0) > 0) {
            viewModel.validateValues.value = viewModel.validateFlg.value?.let {
                viewModel.validateValues.value?.minus(
                    it
                )
            }
            viewModel.validateFlg.value = 0
        }

        if (!viewModel.ShowContinuousMedicalReview && (firstReviewFragment != null)) {
            showErrorDialogue(
                getString(R.string.alert),
                getString(R.string.medical_review_exit_message),
                isNegativeButtonNeed = false
            ) {}
        } else if (viewModel.ShowContinuousMedicalReview && viewModel.validateValues.value==1) {
            showAlertOnBackPress(isBack)
        }
        else {
            if (isBack) {
                when (viewModel.validateValues.value)
                {
                    /**
                     * Call happens when we click back on medical summary,
                     * so that
                     *   1.replacing medical summary with first continuous fragment
                     *   2.making patientMedicalHistoryFragment visible
                     *   3.reducing validateValues 2 to 1, because of it is firstContinuous
                     */
                    2 -> {
                        patientInfoFragment?.let {
                            (it as PatientInfoFragment).showAssessmentCard()
                        }
                        if (viewModel.ShowContinuousMedicalReview) {
                            binding.patientMedicalHistoryFragment.visibility = View.VISIBLE
                        }
                        supportFragmentManager.beginTransaction()
                            .replace(R.id.firstContinuousContainer, FirstContinuousMedicalReviewFragment())
                            .commit()
                        viewModel.validateValues.value = viewModel.validateValues.value?.minus(1)
                    }
                    /**
                     * Call happens when we click back on first continuous,
                     * so that
                     *   1.hiding firstContinuousContainer and making initial fragmentContainer visible
                     *   2.reducing validateValues 1 to 0, because of it is initial
                     */
                    1 -> {
                        binding.firstContinuousContainer.visibility = View.GONE
                        binding.fragmentContainer.visibility = View.VISIBLE
                        viewModel.validateValues.value = viewModel.validateValues.value?.minus(1)
                    }
                    /**
                     * Call happens when we click back on initial,
                     * so that
                     *   1.if isBack is true, onBackPressed() happens else stays there
                     *   2.if isBack is false, navigate to Landing activity
                     */
                    0,null -> {
                        if(isBack)
                        {
                            showAlertOnBackPress(isBack)
                        }
                    }
                }
            }else {
                navigateToHome()
            }
        }
    }

    private fun showAlertOnBackPress(isBack: Boolean) {
        showErrorDialogue(
            getString(R.string.alert),
            getString(R.string.exit_reason),
            isNegativeButtonNeed = true
        ) { isPossitive ->
            if (isPossitive) {
                onBackPressPopStack(isBack)
            }
        }
    }

    private fun onBackPressPopStack(isBack: Boolean) {
        if (isBack) {
                this@MedicalReviewBaseActivity.finish()
        }else {
            startAsNewActivity(Intent(this, LandingActivity::class.java))
        }
    }

    private fun navigateToHome() {
        showErrorDialogue(
            getString(R.string.alert),
            getString(R.string.exit_reason),
            isNegativeButtonNeed = true
        ) { isPossitive ->
            if (isPossitive) {
                startAsNewActivity(Intent(this, LandingActivity::class.java))
            }
        }
    }


    fun getScrollview(): NestedScrollView {
        return binding.nestedScrollViewID
    }

    private val onBackPressedCallback: OnBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            showOnBackPressedAlert(true)
        }
    }
}