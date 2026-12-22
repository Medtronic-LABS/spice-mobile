package org.medtroniclabs.uhis.repo

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import org.medtroniclabs.uhis.common.CommonUtils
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
import org.medtroniclabs.uhis.ui.MenuConstants
import javax.inject.Inject

class OnBoardingRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private var apiHelper: ApiHelper,
    private var roomHelper: RoomHelper,
) {
    suspend fun getFormData(formType: String): Resource<FormResponse> =
        try {
            val response = when (formType) {
                MenuConstants.ENROLLMENT.lowercase() -> {
                    CommonUtils.getStringFromAssets(
                        MenuConstants.ENROLLMENT.lowercase() + ".json",
                        context.assets,
                    )
                }

                else -> {
                    roomHelper.getFormData(formType).formInput
                }
            }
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

    suspend fun getChiefdomById(chiefdomId: Long): ChiefDomEntity? = roomHelper.getChiefdomById(chiefdomId)

    suspend fun validateQRCodeValidation(qrCodeRequest: QRCodeRequest) = apiHelper.validateQRCodeValidation(qrCodeRequest)

    suspend fun updateSequenceCode(
        villageId: Long,
        newSequenceCode: Long,
    ) = roomHelper.updateSequenceCode(villageId, newSequenceCode)

    suspend fun createPatientVisit(request: PatientVisitRequest) = apiHelper.createPatientVisit(request)

    suspend fun getSymptomListByType(type: String): List<SymptomEntity> = roomHelper.getSymptomsListByType(type)

    suspend fun getProviderDashboardDetails(request: UserDashboardRequest) = apiHelper.getProviderDashboardDetails(request)
}
