package com.mdtlabs.ncd.ui.boarding.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.common.EncryptionUtil
import com.mdtlabs.ncd.common.StringConverter.getErrorMessage
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.LoginRequest
import com.mdtlabs.ncd.data.model.LoginResponse
import com.mdtlabs.ncd.data.model.OptionsModel
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.ui.boarding.repo.OnBoardingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(private val onBoardingRepo: OnBoardingRepository) :
    ViewModel() {

    var loginResponse = MutableLiveData<Resource<LoginResponse>>()

    fun doLogin(username: String, password: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loginResponse.postLoading()
                val response = onBoardingRepo.doLogin(
                    LoginRequest(
                        username, EncryptionUtil.getSecurePassword(password),
                        OptionsModel()
                    )
                )
                if (response.isSuccessful) {
                    val loginResponseModel = response.body()
                    SecuredPreference.putString(SecuredPreference.EnvironmentKey.TOKEN.toString(),loginResponseModel?.token)
                    loginResponse.postSuccess(loginResponseModel)
                } else {
                    loginResponse.postError(getErrorMessage(response.errorBody()))
                }
            } catch (e: Exception) {
                loginResponse.postError()
            }
        }
    }

}