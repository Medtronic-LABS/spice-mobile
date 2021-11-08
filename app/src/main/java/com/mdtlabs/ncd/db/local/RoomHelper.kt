package com.mdtlabs.ncd.db.local

import com.mdtlabs.ncd.db.tables.LanguageEntity
import com.mdtlabs.ncd.db.tables.RiskFactorEntity
import com.mdtlabs.ncd.db.tables.ScreeningEntity

interface RoomHelper {

    suspend fun insertLanguage(languageEntity: LanguageEntity)
    suspend fun deleteAllLanguage()
    suspend fun savePatientScreeningInformation(screeningEntity: ScreeningEntity)
    suspend fun insertRiskFactor(riskFactorEntity: RiskFactorEntity)
    suspend fun getRiskFactorEntity(): List<RiskFactorEntity>
}