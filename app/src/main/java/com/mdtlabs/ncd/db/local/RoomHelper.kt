package com.mdtlabs.ncd.db.local

import com.mdtlabs.ncd.db.tables.*

interface RoomHelper {

    suspend fun insertLanguage(languageEntity: LanguageEntity)
    suspend fun deleteAllLanguage()
    suspend fun savePatientScreeningInformation(screeningEntity: ScreeningEntity)
    suspend fun insertRiskFactor(riskFactorEntity: RiskFactorEntity)
    suspend fun getRiskFactorEntity(): List<RiskFactorEntity>
    suspend fun saveFormEntry(formEntity: FormEntity)
    suspend fun saveConsentEntry(consentEntity: ConsentEntity)
    suspend fun getFormEntity(formType: String): FormEntity
    suspend fun getConsentEntity(): ConsentEntity
}