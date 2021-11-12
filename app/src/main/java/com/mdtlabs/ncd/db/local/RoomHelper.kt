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
    suspend fun getFormEntity(formType: String): FormEntity
    suspend fun getConsentEntity(formType: String): ConsentEntity
    suspend fun getSiteEntity(userSite: Boolean): List<SiteEntity>
    suspend fun saveSiteList(siteEntity: List<SiteEntity>)
    suspend fun saveSelectedSiteEntity(siteEntity: SiteEntity)
    suspend fun getSelectedSiteEntity(): SiteEntity?
    suspend fun saveChosenSiteDetail(siteDetail: SiteDetails)
    suspend fun getScreenedPatientCount(startDate: Long, endDate: Long): Long
    suspend fun getAccountSiteList(): List<SiteEntity>
}