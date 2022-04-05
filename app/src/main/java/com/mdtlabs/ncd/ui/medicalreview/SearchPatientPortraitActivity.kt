package com.mdtlabs.ncd.ui.medicalreview

import android.content.Intent
import com.mdtlabs.ncd.common.IntentConstants
import com.mdtlabs.ncd.data.model.PatientDetails
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.ui.AdvancedSearchActivity
import com.mdtlabs.ncd.ui.UIConstants
import com.mdtlabs.ncd.ui.medicalreview.labTechnician.LabTestListActivity
import com.mdtlabs.ncd.ui.medicalreview.pharamcist.PrescriptionRefillActivity

class SearchPatientPortraitActivity : AdvancedSearchActivity() {

    override fun initView() {
        assessmentViewModel.isMyPatientMedicalReview = true
        patientListViewModel.spanCount = DefinedParams.span_count_2
    }

    override fun startNewReviewActivity(details: PatientDetails) {
        when (patientListViewModel.menuInfo) {
            UIConstants.investigation -> {
                val intent = Intent(this, LabTestListActivity::class.java)
                intent.putExtra(IntentConstants.IntentPatientID, details.patientID)
                intent.putExtra(IntentConstants.IntentVisitId, details.visitID)
                startActivity(intent)
            }
            else -> {
                val intent = Intent(this, PrescriptionRefillActivity::class.java)
                intent.putExtra(IntentConstants.IntentPatientID, details.patientID)
                intent.putExtra(IntentConstants.IntentVisitId, details.visitID)
                startActivity(intent)
            }
        }
    }
}