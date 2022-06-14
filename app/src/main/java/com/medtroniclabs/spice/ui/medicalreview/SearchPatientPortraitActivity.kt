package com.medtroniclabs.spice.ui.medicalreview

import android.content.Intent
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.data.model.PatientDetails
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.ui.AdvancedSearchActivity
import com.medtroniclabs.spice.ui.UIConstants
import com.medtroniclabs.spice.ui.medicalreview.labTechnician.LabTestListActivity
import com.medtroniclabs.spice.ui.medicalreview.pharamcist.PrescriptionRefillActivity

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
                finish()
            }
            else -> {
                val intent = Intent(this, PrescriptionRefillActivity::class.java)
                intent.putExtra(IntentConstants.IntentPatientID, details.patientID)
                intent.putExtra(IntentConstants.IntentVisitId, details.visitID)
                startActivity(intent)
                finish()
            }
        }
    }
}