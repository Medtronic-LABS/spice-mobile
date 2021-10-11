package com.mdtlabs.ncd.ui.boarding.repo

import com.mdtlabs.ncd.data.model.ForgotPasswordRequest
import com.mdtlabs.ncd.data.model.LoginRequest
import com.mdtlabs.ncd.db.local.RoomHelper
import com.mdtlabs.ncd.db.tables.ConsentEntity
import com.mdtlabs.ncd.db.tables.FormEntity
import com.mdtlabs.ncd.db.tables.LanguageEntity
import com.mdtlabs.ncd.db.tables.RiskFactorEntity
import com.mdtlabs.ncd.network.ApiHelper
import javax.inject.Inject

class OnBoardingRepository @Inject constructor(
    private var apiHelper: ApiHelper,
    private var roomHelper: RoomHelper
) {
    suspend fun getTranslations() = apiHelper.getTranslation()

    suspend fun insertLanguage(
        languageEntity: LanguageEntity,
        callback: (onComplete: Boolean) -> Unit
    ) {
        roomHelper.insertLanguage(languageEntity)
        callback.invoke(true)
    }

    suspend fun deleteLanguage() = roomHelper.deleteAllLanguage()

    suspend fun doLogin(loginRequest: LoginRequest) = apiHelper.doLogin(loginRequest)

    suspend fun resetPassword(forgotPasswordRequest: ForgotPasswordRequest) =
        apiHelper.resetPassword(forgotPasswordRequest)

    suspend fun getLabRiskFactor() = apiHelper.getLabFactor()

    suspend fun insertRiskFactor(riskFactorEntity: RiskFactorEntity) =
        roomHelper.insertRiskFactor(riskFactorEntity)

    suspend fun getMetaDataResponse() = apiHelper.getMetaData()

    suspend fun saveFormEntity(formEntity: FormEntity) = roomHelper.saveFormEntry(formEntity)

    suspend fun saveConsentEntity(consentEntity: ConsentEntity) =
        roomHelper.saveConsentEntry(consentEntity)


}