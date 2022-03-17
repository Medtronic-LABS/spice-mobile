package com.mdtlabs.ncd.ui.medicalreview.repo

import com.google.gson.JsonObject
import com.mdtlabs.ncd.data.model.BPLogListRequest
import com.mdtlabs.ncd.data.model.PatientDetailsModel
import com.mdtlabs.ncd.db.local.RoomHelper
import com.mdtlabs.ncd.db.tables.MentalHealthEntity
import com.mdtlabs.ncd.network.ApiHelper
import javax.inject.Inject

class MedicalReviewRepository @Inject constructor(
    private var apiHelper: ApiHelper,
    private var roomHelper: RoomHelper
) {

    suspend fun getPatientDetails(request: PatientDetailsModel) = apiHelper.getPatientDetails(request)
    suspend fun getPatientBPLogList(request: BPLogListRequest) = apiHelper.getPatientBPLogList(request)
    suspend fun createPatientBPLog(createRequest: JsonObject) = apiHelper.createPatientBPLog(createRequest)
    suspend fun getMHQuestionsByType(type: String) : MentalHealthEntity = roomHelper.getMHQuestionsByType(type)
    suspend fun createMentalHealth(request: HashMap<String, Any>) = apiHelper.createMentalHealth(request)
}