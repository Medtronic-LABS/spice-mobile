package com.mdtlabs.ncd.ui.enrollment

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.fragment.app.*
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.IntentConstants
import com.mdtlabs.ncd.databinding.ActivityEnrollmentFormBuilderBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.enrollment.viewmodel.EnrollmentFormBuilderViewModel
import com.mdtlabs.ncd.ui.landing.LandingActivity
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.PatientDetailViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class EnrollmentFormBuilderActivity : BaseActivity() {

    lateinit var binding: ActivityEnrollmentFormBuilderBinding
    private val viewModel: EnrollmentFormBuilderViewModel by viewModels()
    private val patientDetailsViewModel: PatientDetailViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEnrollmentFormBuilderBinding.inflate(layoutInflater)
        intent?.getStringExtra(IntentConstants.IntentPatientInitial)?.let {
            viewModel.patientInitial = it
        }
        setMainContentView(
            binding.root,
            true,
            title = getString(R.string.enrollment),
            isBackVisible = true,
            isHomeVisible = true,
            callbackHome = {
                showOnBackPressedAlert()
            },
            callback = {
                onBackPressed()
            })
        if (savedInstanceState == null) {
            supportFragmentManager.commit {
                setReorderingAllowed(true)
                add<EnrollmentFormFragment>(binding.fragmentContainerView.id)
            }
        }
        getIntentValues()
    }

    private fun getIntentValues() {
        patientDetailsViewModel.patientId = intent.getStringExtra(DefinedParams.Patient_Id) ?: ""
        viewModel.isFromDirectEnrollment =
            intent.getBooleanExtra(IntentConstants.isFromDirectEnrollment, false)
    }

    inline fun <reified fragment : Fragment> replaceFragmentInId(id: Int? = null) {
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace<fragment>(id ?: binding.fragmentContainerView.id)
        }
    }

    fun showOnBackPressedAlert(fragment: Fragment? = null) {
        showErrorDialogue(getString(R.string.exit_reason), isNegativeButtonNeed = true) {
            if (it)
                startAsNewActivity(
                    Intent(
                        this@EnrollmentFormBuilderActivity,
                        LandingActivity::class.java
                    )
                )
        }
    }
}