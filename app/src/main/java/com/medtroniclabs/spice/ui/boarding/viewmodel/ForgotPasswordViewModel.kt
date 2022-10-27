package com.medtroniclabs.spice.ui.boarding.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medtroniclabs.spice.appextensions.postError
import com.medtroniclabs.spice.appextensions.postLoading
import com.medtroniclabs.spice.appextensions.postSuccess
import com.medtroniclabs.spice.data.model.ForgotPasswordRequest
import com.medtroniclabs.spice.data.model.ForgotPasswordResponse
import com.medtroniclabs.spice.di.IoDispatcher
import com.medtroniclabs.spice.network.NetworkConstants
import com.medtroniclabs.spice.network.resource.Resource
import com.medtroniclabs.spice.network.utils.ConnectivityManager
import com.medtroniclabs.spice.ui.boarding.repo.OnBoardingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ForgotPasswordViewModel @Inject constructor(
    private val onBoardingRepo: OnBoardingRepository,
    @IoDispatcher private val dispatcherIO: CoroutineDispatcher
    ) :
    ViewModel() {

    var forgotPasswordResponse = MutableLiveData<Resource<ForgotPasswordResponse>>()

    @Inject
    lateinit var connectivityManager: ConnectivityManager


    fun resetPasswordFor(username: String) {
        viewModelScope.launch(dispatcherIO) {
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