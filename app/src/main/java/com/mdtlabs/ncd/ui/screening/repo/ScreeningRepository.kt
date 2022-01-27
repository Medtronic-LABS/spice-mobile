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


    suspend fun getFormBasedOnType(formType: String, userId: String) =
        roomHelper.getFormEntity(formType, userId)

    suspend fun getConsentHtmlRawString(formType: String, userId: String) =
        roomHelper.getConsentEntity(formType, userId)

    suspend fun getDynamicFormsRemote(workFlow: String) = apiHelper.getDynamicFormsRemote(workFlow)

    suspend fun savePatientScreeningInformation(screeningEntity: ScreeningEntity): Long =
        roomHelper.savePatientScreeningInformation(screeningEntity)

    suspend fun riskFactorListing() = roomHelper.getRiskFactorEntity()

    suspend fun saveChosenSiteDetail(siteDetail: SiteDetails) =
        roomHelper.saveChosenSiteDetail(siteDetail)

    suspend fun getScreenedPatientCount(startDate: Long, endDate: Long, userId: String) =
        roomHelper.getScreenedPatientCount(startDate, endDate, userId)

    suspend fun getScreenedPatientReferredCount(startDate: Long, endDate: Long, userId: String, isReferred: Boolean) =
        roomHelper.getScreenedPatientReferredCount(startDate, endDate, userId,isReferred)

    suspend fun getAccountSiteList(userId: String) = roomHelper.getAccountSiteList(userId)

    suspend fun getAllScreeningRecords(uploadStatus: Boolean): List<ScreeningEntity>? =
        roomHelper.getAllScreeningRecords(uploadStatus)

    suspend fun deleteUploadedScreeningRecords(todayDateTimeInMilliSeconds: Long) =
        roomHelper.deleteUploadedScreeningRecords(todayDateTimeInMilliSeconds)

    suspend fun updateScreeningRecordById(id: String, uploadStatus: Boolean) =
        roomHelper.updateScreeningRecordById(id, uploadStatus)

    suspend fun updateGeneralDetailsById(id: String, generalDetails: String) =
        roomHelper.updateGeneralDetailsById(id, generalDetails)

    suspend fun getScreeningRecordById(id: String): ScreeningEntity =
        roomHelper.getScreeningRecordById(id)

}