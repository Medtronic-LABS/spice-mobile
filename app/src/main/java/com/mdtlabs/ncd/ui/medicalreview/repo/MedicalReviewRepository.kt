package com.mdtlabs.ncd.ui.medicalreview.repo

import com.google.gson.JsonObject
import com.mdtlabs.ncd.data.model.BPLogListRequest
import com.mdtlabs.ncd.data.model.PatientDetailsModel
import com.mdtlabs.ncd.network.ApiHelper
import javax.inject.Inject

class MedicalReviewRepository @Inject constructor(
    private var apiHelper: ApiHelper
) {

    suspend fun getPatientDetails(request: PatientDetailsModel) = apiHelper.getPatientDetails(request)
    suspend fun getPatientBPLogList(request: BPLogListRequest) = apiHelper.getPatientBPLogList(request)
    suspend fun createPatientBPLog(createRequest: JsonObject) = apiHelper.createPatientBPLog(createRequest)
}