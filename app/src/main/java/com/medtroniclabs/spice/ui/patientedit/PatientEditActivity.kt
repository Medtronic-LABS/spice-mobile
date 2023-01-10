package com.medtroniclabs.spice.ui.patientedit

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.fragment.app.replace
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.safePopupMenuClickListener
import com.medtroniclabs.spice.databinding.ActivityPatientEditBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.patientedit.fragment.PatientEditFragment
import com.medtroniclabs.spice.ui.patientedit.fragment.PatientViewFragment
import com.medtroniclabs.spice.ui.patientedit.viewmodel.PatientEditViewModel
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
            getString(R.string.patient_details),
            homeAndBackVisibility = Pair(true, null),
            homeIcon = ContextCompat.getDrawable(this,R.drawable.ic_more_vertical),
            callbackMore = {
                onMoreIconClicked(it)
            }
        )
        initializeView()
    }

    private fun onMoreIconClicked(view: View) {
        val popupMenu = PopupMenu(this@PatientEditActivity, view)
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
             viewModel.currentFragment = 2
             loadFragment()
         }
     }
    }

    private fun initializeView() {
        viewModel.patientID = intent.getLongExtra(DefinedParams.Patient_Id, -1L)
        viewModel.patient_tracker_id = intent.getLongExtra(DefinedParams.PatientTrackId, -1L)
        viewModel.fromMedicalReview = intent.getBooleanExtra(DefinedParams.fromMedicalReview,false)
        if (viewModel.fromMedicalReview){
            viewModel.currentFragment = 2
        }
        loadFragment()
    }

    private fun loadFragment() {
        when (viewModel.currentFragment) {
            1 -> {
                replaceFragmentInId<PatientViewFragment>(
                    binding.fragmentContainerAssessment.id,
                    tag = PatientViewFragment.TAG
                )
            }

            2 -> {
                replaceFragmentInId<PatientEditFragment>(
                    binding.fragmentContainerAssessment.id,
                    tag = PatientEditFragment.TAG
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
        hideHomeButton(viewModel.currentFragment == 2)
    }

    override fun onBackPressed() {
        if (viewModel.currentFragment == 2&& !viewModel.fromMedicalReview ){
            viewModel.currentFragment = 1
            loadFragment()
        }else{
            this@PatientEditActivity.finish()
        }
    }

}