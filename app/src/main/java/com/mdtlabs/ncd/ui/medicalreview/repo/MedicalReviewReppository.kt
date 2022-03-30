package com.mdtlabs.ncd.ui.medicalreview.repo

import com.mdtlabs.ncd.data.model.CreateContinuousMedicalRequest
import com.mdtlabs.ncd.data.model.MedicalReviewBaseRequest
import com.mdtlabs.ncd.data.model.initialEncounterRequest
import com.mdtlabs.ncd.db.local.RoomHelper
import com.mdtlabs.ncd.network.ApiHelper
import okhttp3.RequestBody
import javax.inject.Inject

class MedicalReviewReppository @Inject constructor(
    private var apiHelper: ApiHelper,
    private var roomHelper: RoomHelper
) {

    suspend fun getComorbidity() = roomHelper.getComorbidity()
    suspend fun getComplication() = roomHelper.getComplication()
    suspend fun getLifeStyle() = roomHelper.getLifeStyle()
    suspend fun getCurrentMedicationList() = roomHelper.getCurrentMedicationList()
    suspend fun getPhysicalExaminationList() = roomHelper.getPhysicalExaminationList()
    suspend fun getChiefComplaints() = roomHelper.getChiefComplaints()
    suspend fun createFirstMedicalReview(request: initialEncounterRequest) =
        apiHelper.createFirstMedicalReview(request)

    suspend fun createContinuousMedicalReview(request: CreateContinuousMedicalRequest) =
        apiHelper.createContinuousMedicalReview(request)

    suspend fun getCurrentMedicationList(type: String) = roomHelper.getCurrentMedicationList(type)
    suspend fun getDiagnosis() = roomHelper.getDiagnosis()
    suspend fun createPatientVisit(request: MedicalReviewBaseRequest) =
        apiHelper.createPatientVisit(request)
    suspend fun postMedicalReviewSignature(token:String,body: RequestBody) =
        apiHelper.postMedicalReviewSignature(token,body)
}
