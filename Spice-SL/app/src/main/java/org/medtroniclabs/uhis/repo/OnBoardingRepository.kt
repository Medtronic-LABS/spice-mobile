package org.medtroniclabs.uhis.repo

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken
import org.medtroniclabs.uhis.data.ncd.PatientVisitRequest
import org.medtroniclabs.uhis.data.registration.QRCodeRequest
import org.medtroniclabs.uhis.data.registration.UserDashboardRequest
import org.medtroniclabs.uhis.db.entity.ChiefDomEntity
import org.medtroniclabs.uhis.db.entity.SubVillageEntity
import org.medtroniclabs.uhis.db.entity.SymptomEntity
import org.medtroniclabs.uhis.db.entity.VillageEntity
import org.medtroniclabs.uhis.db.local.RoomHelper
import org.medtroniclabs.uhis.formgeneration.model.FormResponse
import org.medtroniclabs.uhis.network.ApiHelper
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.resource.ResourceState
import javax.inject.Inject

class OnBoardingRepository @Inject constructor(
    private var apiHelper: ApiHelper,
    private var roomHelper: RoomHelper,
) {
    suspend fun getFormData(formType: String): Resource<FormResponse> =
        try {
            val response = roomHelper.getFormData(formType)
            val formFieldsType = object : TypeToken<FormResponse>() {}.type
            val formFields: FormResponse = Gson().fromJson(response, formFieldsType)
            Resource(state = ResourceState.SUCCESS, data = formFields)
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    suspend fun riskFactorListing() = roomHelper.getAllRiskFactorEntityList()

    suspend fun validatePatient(request: JsonObject) = apiHelper.validatePatient(request)

    suspend fun createPatient(request: JsonObject) = apiHelper.createPatient(request)

    suspend fun getVillageList(selectedParent: Long): List<VillageEntity> = roomHelper.getVillageList(selectedParent)

    suspend fun getSubVillageByVillageId(villageId: Long): List<SubVillageEntity> = roomHelper.getSubVillage(villageId)

    suspend fun getAllChiefDoms(): List<ChiefDomEntity> = roomHelper.getAllChiefDoms()

    suspend fun validateQRCodeValidation(qrCodeRequest: QRCodeRequest) = apiHelper.validateQRCodeValidation(qrCodeRequest)

    suspend fun updateSequenceCode(
        villageId: Long,
        newSequenceCode: Long,
    ) = roomHelper.updateSequenceCode(villageId, newSequenceCode)

    suspend fun createPatientVisit(request: PatientVisitRequest) = apiHelper.createPatientVisit(request)

    suspend fun getSymptomListByType(type: String): List<SymptomEntity> = roomHelper.getSymptomsListByType(type)

    suspend fun getProviderDashboardDetails(request: UserDashboardRequest) = apiHelper.getProviderDashboardDetails(request)
}
