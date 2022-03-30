package com.mdtlabs.ncd.ui.medicalreview

import com.mdtlabs.ncd.data.model.PatientDetails
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams

class SearchPatientPortraitActivity: SearchPatientActivity() {

    override fun initViews() {
        assessmentViewModel.isMyPatientMedicalReview = true
        patientListViewModel.spanCount = DefinedParams.span_count_2
    }

    override fun startNewReviewActivity(details: PatientDetails) {

    }
}