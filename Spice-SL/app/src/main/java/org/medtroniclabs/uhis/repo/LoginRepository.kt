package org.medtroniclabs.uhis.repo

import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.gson.Gson
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import org.medtroniclabs.uhis.app.analytics.db.AnalyticsRepository
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.common.EncryptionUtil
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.ErrorResponse
import org.medtroniclabs.uhis.data.LoginResponse
import org.medtroniclabs.uhis.data.ResyncDetails
import org.medtroniclabs.uhis.data.ncd.DeviceDetails
import org.medtroniclabs.uhis.network.ApiHelper
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.resource.ResourceState
import javax.inject.Inject

class LoginRepository @Inject constructor(
    private var apiHelper: ApiHelper,
    private val analyticsRepository: AnalyticsRepository,
) {
    suspend fun doLogin(
        username: String,
        password: String,
        deviceDetails: DeviceDetails,
    ): Resource<LoginResponse> =
        try {
            val securePassword = EncryptionUtil.getSecurePassword(password)
            val builder = MultipartBody.Builder()
            builder.setType(MultipartBody.FORM)
            builder.addFormDataPart(DefinedParams.USERNAME, username)
            builder.addFormDataPart(DefinedParams.PASSWORD, securePassword)
            val response = apiHelper.doLogin(builder.build())
            if (response.isSuccessful) {
                val headers = response.headers().toMultimap()
                saveTokenInformation(headers)
                val versionCheckResponse = apiHelper.checkAppVersion()
                if (versionCheckResponse.isSuccessful) {
                    val appVersionResponse = versionCheckResponse.body()
                    if (appVersionResponse?.entity == true) {
                        val deviceDetailsAPI = apiHelper.updateDeviceDetails(deviceDetails)
                        if (deviceDetailsAPI.isSuccessful) {
                            val deviceDetailsResponse = deviceDetailsAPI.body()
                            if (deviceDetailsResponse?.status == true) {
                                val loginResponseModel = response.body()
                                loginResponseModel?.let {
                                    SecuredPreference.putUserDetails(it)
                                    saveResyncDetails(it.resyncDetails)
                                    SecuredPreference.putBoolean(
                                        SecuredPreference.EnvironmentKey.IS_TERMS_AND_CONDITIONS_APPROVED.name,
                                        it.isTermsAndConditionsAccepted == true,
                                    )
                                    it.culture?.let { culture ->
                                        val isEnabled =
                                            CommonUtils.checkIfTranslationEnabled(culture.name)
                                        SecuredPreference.setUserPreference(
                                            culture.id,
                                            culture.name,
                                            isEnabled,
                                        )
                                    }
                                    saveUserNameAndPassword(username, securePassword)
                                }
                                Resource(state = ResourceState.SUCCESS, data = response.body())
                            } else {
                                Resource(state = ResourceState.ERROR)
                            }
                        } else {
                            Resource(
                                state = ResourceState.ERROR,
                                message = getErrorMessage(response.errorBody()),
                            )
                        }
                    } else {
                        Resource(
                            state = ResourceState.ERROR,
                            message = appVersionResponse?.message,
                            optionalData = true, // Show update app alert dialog
                        )
                    }
                } else {
                    Resource(
                        state = ResourceState.ERROR,
                        message = getErrorMessage(response.errorBody()),
                    )
                }
            } else {
                Resource(
                    state = ResourceState.ERROR,
                    message = getErrorMessage(response.errorBody()),
                )
            }
        } catch (e: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    /**
     * Records the login's resync request. A token different from the last one this device applied
     * becomes pending, keeping the wider of its scope and any scope already pending; the backend
     * returns the same token on every login, so the usual relogin changes nothing. A token with a
     * missing or unknown scope is ignored. The frozen flag is written on every login.
     */
    private suspend fun saveResyncDetails(resyncDetails: ResyncDetails?) {
        if (resyncDetails?.frozen == true) {
            SecuredPreference.putBoolean(SecuredPreference.EnvironmentKey.RESYNC_FROZEN, true)
        } else {
            SecuredPreference.remove(SecuredPreference.EnvironmentKey.RESYNC_FROZEN)
        }

        val lastAppliedToken = SecuredPreference.getString(SecuredPreference.EnvironmentKey.LAST_APPLIED_RESYNC_TOKEN.name)
        val pendingToken = SecuredPreference.getString(SecuredPreference.EnvironmentKey.RESYNC_PENDING_TOKEN.name)
        // A relogin before the pending reset has run returns the same token again: nothing new.
        val token = resyncDetails
            ?.token
            ?.takeIf { it.isNotBlank() && it != lastAppliedToken && it != pendingToken }
            ?: return
        val scope = ResyncScope.fromName(resyncDetails.scope) ?: return
        val pendingScope = ResyncScope.fromName(SecuredPreference.getString(SecuredPreference.EnvironmentKey.RESYNC_PENDING_SCOPE.name))
        val mergedScope = pendingScope?.let { minOf(it, scope) } ?: scope
        SecuredPreference.putString(SecuredPreference.EnvironmentKey.RESYNC_PENDING_TOKEN.name, token)
        SecuredPreference.putString(SecuredPreference.EnvironmentKey.RESYNC_PENDING_SCOPE.name, mergedScope.name)
        analyticsRepository.logEvent(
            eventName = AnalyticsDefinedParams.REMOTE_RESYNC_REQUESTED,
            additionalParams = mapOf(
                AnalyticsDefinedParams.RESYNC_TOKEN to token,
                AnalyticsDefinedParams.RESYNC_SCOPE to mergedScope.name,
            ),
        )
    }

    private fun getErrorMessage(errorBody: ResponseBody?): String? {
        if (errorBody == null) {
            return null
        }
        return try {
            val errorResponse = Gson().fromJson(errorBody.string(), ErrorResponse::class.java)
            return errorResponse.message
        } catch (e: Exception) {
            null
        }
    }

    private fun saveUserNameAndPassword(
        userName: String,
        password: String,
    ) {
        SecuredPreference.putString(
            SecuredPreference.EnvironmentKey.PASSWORD.name,
            password,
        )
        SecuredPreference.putBoolean(
            SecuredPreference.EnvironmentKey.ISLOGGEDIN.name,
            true,
        )
        FirebaseCrashlytics.getInstance().setUserId(userName)
    }

    private fun saveTokenInformation(headers: Map<String, List<String>>) {
        if (headers.containsKey(DefinedParams.AUTHORIZATION) &&
            (
                headers[DefinedParams.AUTHORIZATION]?.size
                    ?: 0
            ) > 0
        ) {
            headers[DefinedParams.AUTHORIZATION]?.get(0)?.let { token ->
                SecuredPreference.putString(
                    SecuredPreference.EnvironmentKey.TOKEN.name,
                    token,
                )
            }
        }

        if (headers.containsKey(DefinedParams.TENANT_ID) &&
            (
                headers[DefinedParams.TENANT_ID]?.size
                    ?: 0
            ) > 0
        ) {
            headers[DefinedParams.TENANT_ID]?.get(0)?.let { token ->
                SecuredPreference.putString(
                    SecuredPreference.EnvironmentKey.TENANT_ID.name,
                    token,
                )
            }
        }
    }
}
