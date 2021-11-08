package com.mdtlabs.ncd.db.local

import com.mdtlabs.ncd.db.dao.LanguageDAO
import com.mdtlabs.ncd.db.dao.RiskFactorDAO
import com.mdtlabs.ncd.db.dao.ScreeningDAO
import com.mdtlabs.ncd.db.tables.LanguageEntity
import com.mdtlabs.ncd.db.tables.RiskFactorEntity
import com.mdtlabs.ncd.db.tables.ScreeningEntity
import javax.inject.Inject

class RoomHelperImpl @Inject constructor(
    private val languageDAO: LanguageDAO,
    private val screeningDAO: ScreeningDAO,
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
}