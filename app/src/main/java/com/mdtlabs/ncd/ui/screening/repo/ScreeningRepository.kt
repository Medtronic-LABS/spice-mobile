package com.mdtlabs.ncd.ui.screening.repo

import com.mdtlabs.ncd.db.local.RoomHelper
import com.mdtlabs.ncd.db.tables.ScreeningEntity
import com.mdtlabs.ncd.network.ApiHelper
import com.mdtlabs.ncd.ui.screening.model.SiteDetails
import javax.inject.Inject

class ScreeningRepository @Inject constructor(
    private var apiHelper: ApiHelper,
    private var roomHelper: RoomHelper
) {


    suspend fun getFormBasedOnType(formType: String) = roomHelper.getFormEntity(formType)

    suspend fun getConsentHtmlRawString(formType: String) = roomHelper.getConsentEntity(formType)

    suspend fun getDynamicFormsRemote(workFlow:String) = apiHelper.getDynamicFormsRemote(workFlow)

    suspend fun savePatientScreeningInformation(screeningEntity: ScreeningEntity) = roomHelper.savePatientScreeningInformation(screeningEntity)

    suspend fun riskFactorListing() = roomHelper.getRiskFactorEntity()

    suspend fun saveChosenSiteDetail(siteDetail: SiteDetails) =
        roomHelper.saveChosenSiteDetail(siteDetail)

    suspend fun getScreenedPatientCount(startDate: Long, endDate: Long) =
        roomHelper.getScreenedPatientCount(startDate, endDate)

    suspend fun getAccountSiteList() = roomHelper.getAccountSiteList()

}