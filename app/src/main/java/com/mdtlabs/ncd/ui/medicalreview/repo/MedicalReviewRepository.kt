package com.mdtlabs.ncd.ui.medicalreview.repo

import com.mdtlabs.ncd.data.model.PatientDetailsModel
import com.mdtlabs.ncd.network.ApiHelper
import javax.inject.Inject

class MedicalReviewRepository @Inject constructor(
    private var apiHelper: ApiHelper
) {

    suspend fun getPatientDetails(request: PatientDetailsModel) = apiHelper.getPatientDetails(request)
}