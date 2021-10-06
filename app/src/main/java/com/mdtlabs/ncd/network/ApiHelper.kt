package com.mdtlabs.ncd.network

import com.mdtlabs.ncd.data.model.CultureModel
import com.mdtlabs.ncd.data.model.LoginRequest
import com.mdtlabs.ncd.data.model.LoginResponse
import com.mdtlabs.ncd.formgeneration.model.FormResponseRootModel
import retrofit2.Response

interface ApiHelper {
    suspend fun getCulture(): Response<CultureModel>
    suspend fun getTranslation(): Response<HashMap<*, *>>
    suspend fun doLogin(loginRequest: LoginRequest): Response<LoginResponse>
    suspend fun getDynamicFormsRemote(workFlow: String): Response<FormResponseRootModel>
}