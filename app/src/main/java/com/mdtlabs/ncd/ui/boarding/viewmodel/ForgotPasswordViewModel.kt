package com.mdtlabs.ncd.ui.boarding.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.data.model.ForgotPasswordRequest
import com.mdtlabs.ncd.data.model.ForgotPasswordResponse
import com.mdtlabs.ncd.network.NetworkConstants
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.network.utils.ConnectivityManager
import com.mdtlabs.ncd.ui.boarding.repo.OnBoardingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ForgotPasswordViewModel @Inject constructor(private val onBoardingRepo: OnBoardingRepository) :
    ViewModel() {

    var forgotPasswordResponse = MutableLiveData<Resource<ForgotPasswordResponse>>()

    @Inject
    lateinit var connectivityManager: ConnectivityManager


    fun resetPasswordFor(username: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (connectivityManager.isNetworkAvailable()) {
                try {
                    forgotPasswordResponse.postLoading()
                    val response = onBoardingRepo.resetPassword(
                        ForgotPasswordRequest(username)
                    )
                    if (response.isSuccessful) {
                        forgotPasswordResponse.postSuccess(response.body())
                    } else {
                        forgotPasswordResponse.postError()
                    }
                } catch (e: Exception) {
                    forgotPasswordResponse.postError()
                }
            } else {
                forgotPasswordResponse.postError(NetworkConstants.NETWORK_ERROR)
            }
        }
    }
}