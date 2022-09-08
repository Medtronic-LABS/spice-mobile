package com.medtroniclabs.spice.ui.patientedit

import android.app.Activity
import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.fragment.app.replace
import androidx.lifecycle.Observer
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.custom.GeneralInfoDialog
import com.medtroniclabs.spice.databinding.ActivityPatientEditBinding
import com.medtroniclabs.spice.databinding.ActivityScreeningFormBuilderBinding
import com.medtroniclabs.spice.formgeneration.FormGenerator
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.definedproperties.ViewType
import com.medtroniclabs.spice.formgeneration.listener.FormEventListener
import com.medtroniclabs.spice.formgeneration.model.FormLayout
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.assessment.AssessmentFragment
import com.medtroniclabs.spice.ui.patientedit.fragment.PatientEditFragment
import com.medtroniclabs.spice.ui.patientedit.viewmodel.PatientEditViewModel
import com.medtroniclabs.spice.ui.screening.viewmodel.ScreeningFormBuilderViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class PatientEditActivity : BaseActivity() {

    private lateinit var binding: ActivityPatientEditBinding

    private val viewModel: PatientEditViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPatientEditBinding.inflate(layoutInflater)
        setMainContentView(
            binding.root,
            true,
            getString(R.string.patient_edit),
            isHomeVisible = true,
            callbackHome = {
                onHomeIconClicked()
            }
        )
        loadFragment(1)
    }

    private fun loadFragment(fragment: Int) {
        when (fragment) {
            1 -> {
                replaceFragmentInId<PatientEditFragment>(
                    binding.fragmentContainerAssessment.id,
                    tag = AssessmentFragment.TAG
                )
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
            replace<fragment>(
                id ?: binding.fragmentContainerAssessment.id,
                args = bundle,
                tag = tag
            )
        }
    }
}