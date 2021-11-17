package com.mdtlabs.ncd.db.local

import com.mdtlabs.ncd.db.tables.*
import com.mdtlabs.ncd.ui.screening.model.SiteDetails

interface RoomHelper {

    suspend fun insertLanguage(languageEntity: LanguageEntity)
    suspend fun deleteAllLanguage()
    suspend fun savePatientScreeningInformation(screeningEntity: ScreeningEntity)
    suspend fun insertRiskFactor(riskFactorEntity: RiskFactorEntity)
    suspend fun getRiskFactorEntity(): List<RiskFactorEntity>
    suspend fun saveFormEntry(formEntity: FormEntity)
    suspend fun saveConsentEntry(consentEntity: ConsentEntity)
    suspend fun getFormEntity(formType: String, userId: String): FormEntity
    suspend fun getConsentEntity(formType: String, userId: String): ConsentEntity
    suspend fun getSiteEntity(userSite: Boolean, userId: String): List<SiteEntity>
    suspend fun saveSiteList(siteEntity: List<SiteEntity>)
    suspend fun saveSelectedSiteEntity(siteEntity: SiteEntity)
    suspend fun getSelectedSiteEntity(): SiteEntity?
    suspend fun saveChosenSiteDetail(siteDetail: SiteDetails)
    suspend fun getScreenedPatientCount(startDate: Long, endDate: Long, userId: String): Long
    suspend fun getAccountSiteList(userId: String): List<SiteEntity>
}