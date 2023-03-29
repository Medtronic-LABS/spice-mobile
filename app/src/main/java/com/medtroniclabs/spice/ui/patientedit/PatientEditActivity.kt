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
import com.medtroniclabs.spice.custom.DeleteConfirmationDialog
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.PatientRemoveRequest
import com.medtroniclabs.spice.databinding.ActivityPatientEditBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.RoleConstant
import com.medtroniclabs.spice.ui.medicalreview.dialog.ClearRedRiskDialog
import com.medtroniclabs.spice.ui.medicalreview.dialog.GeneralSuccessDialog
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.PatientDetailViewModel
import com.medtroniclabs.spice.ui.patientedit.fragment.PatientEditFragment
import com.medtroniclabs.spice.ui.patientedit.fragment.PatientViewFragment
import com.medtroniclabs.spice.ui.patientedit.viewmodel.PatientEditViewModel
import dagger.hilt.android.AndroidEntryPoint


@AndroidEntryPoint
class PatientEditActivity : BaseActivity() {

    private lateinit var binding: ActivityPatientEditBinding

    private val viewModel: PatientEditViewModel by viewModels()
    private val patientViewModel: PatientDetailViewModel by viewModels()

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
        attachObserver()
    }

    private fun attachObserver() {
        patientViewModel.patientRemoveResponse.observe(this) { resourceState ->
            when(resourceState.state){
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let { map ->
                        if (map.containsKey(DefinedParams.message)) {
                            val message = map[DefinedParams.message]
                            if (message is String) {
                                showSuccessDialog(message)
                            }
                        }
                    }
                }
                ResourceState.ERROR -> {
                    hideLoading()
                    resourceState.message?.let {
                        showErrorDialogue(getString(R.string.error), it, false) {}
                    }
                }
            }
        }
    }

    private fun showSuccessDialog(message: String) {
        GeneralSuccessDialog.newInstance(
            this,
            getString(R.string.delete),
            message,
            needHomeNav = false,
            callback = {
                if(it)
                    this.finish()
            }
        )
            .show(supportFragmentManager, GeneralSuccessDialog.TAG)
    }

    private fun onMoreIconClicked(view: View) {
        val popupMenu = PopupMenu(this@PatientEditActivity, view)
        popupMenu.menuInflater.inflate(R.menu.menu_patient_edit, popupMenu.menu)
        popupMenu.menu.findItem(R.id.transfer_patient).isVisible =
            CommonUtils.canShowPatientTransfer()
        popupMenu.menu.findItem(R.id.patient_delete).isVisible = CommonUtils.canShowPatientDelete()
        popupMenu.menu.findItem(R.id.clear_red_risk).isVisible =
            CommonUtils.canShowClearRedRisk(viewModel.isRedRiskPatient)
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

         R.id.patient_delete -> {
             viewModel.patientDetailMap.value?.data?.let { map ->
                 val deleteConfirmationDialog = DeleteConfirmationDialog.newInstance(
                     getString(R.string.alert),
                     getString(
                         R.string.patient_delete_confirmation,
                         map[DefinedParams.First_Name] as String,
                         map[DefinedParams.Last_Name] as String
                     ),
                     { status, reason, otherReason ->
                         if (status) {
                             SecuredPreference.getSelectedSiteEntity()?.apply {
                                 viewModel.patient_tracker_id?.let { id ->
                                     patientViewModel.patientRemove(
                                         this@PatientEditActivity,
                                         PatientRemoveRequest(
                                             id,
                                             tenantId,
                                             viewModel.patientID,
                                             reason,
                                             otherReason
                                         )
                                     )
                                 }
                             }
                         }
                     },
                     this,
                     true,
                     okayButton = getString(R.string.yes),
                     cancelButton = getString(R.string.no)
                 )
                 deleteConfirmationDialog.show(
                     supportFragmentManager,
                     DeleteConfirmationDialog.TAG
                 )
             }
         }

         R.id.clear_red_risk -> {
             ClearRedRiskDialog.newInstance {}
                 .show(supportFragmentManager, ClearRedRiskDialog.TAG)
         }
     }
    }

    private fun initializeView() {
        viewModel.patientID = intent.getLongExtra(DefinedParams.Patient_Id, -1L)
        viewModel.patient_tracker_id = intent.getLongExtra(DefinedParams.PatientTrackId, -1L)
        viewModel.fromMedicalReview = intent.getBooleanExtra(DefinedParams.fromMedicalReview,false)
        viewModel.isRedRiskPatient = intent.getBooleanExtra(DefinedParams.IsRedRiskPatient,false)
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