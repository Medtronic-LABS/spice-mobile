package com.mdtlabs.ncd.db.local

import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.db.dao.LanguageDAO
import com.mdtlabs.ncd.db.dao.MetaDataDAO
import com.mdtlabs.ncd.db.dao.RiskFactorDAO
import com.mdtlabs.ncd.db.dao.ScreeningDAO
import com.mdtlabs.ncd.db.tables.*
import javax.inject.Inject

class RoomHelperImpl @Inject constructor(
    private val languageDAO: LanguageDAO,
    private val screeningDAO: ScreeningDAO,
    private val metaDataDAO: MetaDataDAO,
    private val riskFactorDAO: RiskFactorDAO
) : RoomHelper {

    override suspend fun insertLanguage(languageEntity: LanguageEntity) =
        languageDAO.insertLanguage(languageEntity)

    override suspend fun deleteAllLanguage() = languageDAO.deleteAllLanguage()

    override suspend fun savePatientScreeningInformation(screeningEntity: ScreeningEntity) =
        screeningDAO.insertScreening(screeningEntity)

    override suspend fun insertRiskFactor(riskFactorEntity: RiskFactorEntity) {
        riskFactorDAO.insertRiskFactor(riskFactorEntity)
    }

    override suspend fun getRiskFactorEntity(): List<RiskFactorEntity> {
        return riskFactorDAO.getAllRiskFactorEntity()
    }

    override suspend fun saveFormEntry(formEntity: FormEntity) {
        metaDataDAO.insertFormEntries(formEntity)
    }

    override suspend fun saveConsentEntry(consentEntity: ConsentEntity) {
        metaDataDAO.insertConsentFormHTMLRaw(consentEntity)
    }

    override suspend fun getFormEntity(formType: String): FormEntity {
        return metaDataDAO.getFormBasedOnType(formType)
    }

    override suspend fun getConsentEntity(): ConsentEntity {
        return metaDataDAO.getConsentHTMLRawString()
    }

    override suspend fun getSiteEntity(): List<SiteEntity> {
        return metaDataDAO.getSiteEntityList()
    }

    override suspend fun saveSiteList(siteEntity: List<SiteEntity>) {
        return metaDataDAO.insertSiteDetails(siteEntity)
    }

    override suspend fun saveSelectedSiteEntity(siteEntity: SiteEntity) =
        SecuredPreference.putSelectedSiteEntity(siteEntity)

    override suspend fun getSelectedSiteEntity(): SiteEntity? {
        return SecuredPreference.getSelectedSiteEntity()
    }
}