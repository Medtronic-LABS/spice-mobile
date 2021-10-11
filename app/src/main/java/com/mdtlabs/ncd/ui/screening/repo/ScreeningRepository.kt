package com.mdtlabs.ncd.ui.screening.repo

import com.mdtlabs.ncd.db.local.RoomHelper
import com.mdtlabs.ncd.db.tables.ConsentEntity
import com.mdtlabs.ncd.db.tables.ScreeningEntity
import com.mdtlabs.ncd.network.ApiHelper
import javax.inject.Inject

class ScreeningRepository @Inject constructor(
    private var apiHelper: ApiHelper,
    private var roomHelper: RoomHelper
) {

    suspend fun getDynamicFormsRemote(workFlow: String) = apiHelper.getDynamicFormsRemote(workFlow)

    suspend fun savePatientScreeningInformation(screeningEntity: ScreeningEntity) =
        roomHelper.savePatientScreeningInformation(screeningEntity)

    suspend fun riskFactorListing() = roomHelper.getRiskFactorEntity()

    suspend fun getFormBasedOnType(formType: String) = roomHelper.getFormEntity(formType)

    suspend fun getConsentHtmlRawString() = roomHelper.getConsentEntity()

}