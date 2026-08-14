package org.medtroniclabs.uhis.ncd.screening.repo

import androidx.lifecycle.LiveData
import org.medtroniclabs.uhis.db.entity.HealthFacilityEntity
import org.medtroniclabs.uhis.db.entity.ScreeningEntity
import org.medtroniclabs.uhis.db.local.RoomHelper
import org.medtroniclabs.uhis.ncd.data.TermsAndConditionsModel
import org.medtroniclabs.uhis.network.ApiHelper
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.resource.ResourceState
import javax.inject.Inject

class ScreeningRepository @Inject constructor(
    private val apiHelper: ApiHelper,
    private val roomHelper: RoomHelper,
) {
    fun getUserHealthFacilityEntity(): LiveData<List<HealthFacilityEntity>> = roomHelper.getSites()

    fun fetchConsentForm(formType: String): LiveData<String> = roomHelper.getConsent(formType)

    suspend fun savePatientScreeningInformation(screeningEntity: ScreeningEntity) = roomHelper.savePatientScreeningInformation(screeningEntity)

    suspend fun updateTermsAndConditionsStatus(request: TermsAndConditionsModel): Resource<TermsAndConditionsModel> =
        try {
            val response = apiHelper.updateTermsAndConditionsStatus(request)
            if (response.isSuccessful && response.body()?.status == true) {
                Resource(state = ResourceState.SUCCESS, data = response.body()?.entity)
            } else {
                Resource(state = ResourceState.ERROR)
            }
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    suspend fun getScreeningRecordById(id: Long): ScreeningEntity = roomHelper.getScreeningRecordById(id)

    suspend fun getAccountSiteList(userId: Long) = roomHelper.getAccountSiteList(userId)

    suspend fun getAccountSiteListByLevel(
        userId: Long,
        level: String,
    ) = roomHelper.getAccountSiteListByLevel(userId, level)
}
