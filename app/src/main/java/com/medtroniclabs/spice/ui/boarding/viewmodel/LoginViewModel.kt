package com.medtroniclabs.spice.ui.boarding.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medtroniclabs.spice.appextensions.postError
import com.medtroniclabs.spice.appextensions.postLoading
import com.medtroniclabs.spice.appextensions.postSuccess
import com.medtroniclabs.spice.data.model.DeviceInfo
import com.medtroniclabs.spice.common.EncryptionUtil.getSecurePassword
import com.medtroniclabs.spice.common.StringConverter.getErrorMessage
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.LoginRequest
import com.medtroniclabs.spice.data.model.LoginResponse
import com.medtroniclabs.spice.data.model.OptionsModel
import com.medtroniclabs.spice.network.resource.Resource
import com.medtroniclabs.spice.network.utils.ConnectivityManager
import com.medtroniclabs.spice.ui.boarding.repo.OnBoardingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(private val onBoardingRepo: OnBoardingRepository) :
    ViewModel() {


    @Inject
    lateinit var connectivityManager: ConnectivityManager

    var noInternetResponse = MutableLiveData<Boolean>()

    var loginResponse = MutableLiveData<Resource<LoginResponse>>()

    fun doLogin(username: String, password: String, deviceInfo: DeviceInfo) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (connectivityManager.isNetworkAvailable()) {
                    loginResponse.postLoading()
                    noInternetResponse.postValue(false)
                    val response = onBoardingRepo.doLogin(
                        LoginRequest(
                            username, getSecurePassword(password),
                            OptionsModel(),
                            deviceInfo
                        )
                    )
                    if (response.isSuccessful) {
                        val loginResponseModel = response.body()
                        loginResponseModel?.let { userResponse ->
                            SecuredPreference.putUserResponse(userResponse)
                        }
                        SecuredPreference.putString(
                            SecuredPreference.EnvironmentKey.USERNAME.name,
                            username
                        )
                        SecuredPreference.putString(
                            SecuredPreference.EnvironmentKey.PASSWORD.name,
                            getSecurePassword(password)
                        )
                        SecuredPreference.putString(
                            SecuredPreference.EnvironmentKey.TOKEN.name,
                            loginResponseModel?.token
                        )
                        SecuredPreference.putString(
                            SecuredPreference.EnvironmentKey.COUNTRY_CODE.name,
                            loginResponseModel?.country_code
                        )
                        SecuredPreference.putString(
                            SecuredPreference.EnvironmentKey.DEVICE_ID.name,
                            loginResponseModel?.device_info_id
                        )

                        SecuredPreference.putString(
                            SecuredPreference.EnvironmentKey.COUNTRY_ID.name,
                            loginResponseModel?.country
                        )

                        loginResponse.postSuccess(loginResponseModel)
                    } else {
                        loginResponse.postError(getErrorMessage(response.errorBody()))
                    }
                } else {
                    val isToShowAlert =
                        (username == SecuredPreference.getString(SecuredPreference.EnvironmentKey.USERNAME.name)
                                && getSecurePassword(password) == SecuredPreference.getString(
                            SecuredPreference.EnvironmentKey.PASSWORD.name
                        ))

                    if (isToShowAlert)
                        noInternetResponse.postValue(isToShowAlert)
                    else
                        loginResponse.postError("No Internet connection available")
                }
            } catch (e: Exception) {
                loginResponse.postError()
            }
        }
    }

}