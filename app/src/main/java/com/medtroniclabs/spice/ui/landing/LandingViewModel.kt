package com.medtroniclabs.spice.ui.landing

import android.content.Context
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medtroniclabs.spice.appextensions.postError
import com.medtroniclabs.spice.appextensions.postLoading
import com.medtroniclabs.spice.appextensions.postSuccess
import com.medtroniclabs.spice.common.StringConverter
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.LogoutResponse
import com.medtroniclabs.spice.data.model.SwitchOrganizationRequest
import com.medtroniclabs.spice.db.tables.MenuEntity
import com.medtroniclabs.spice.db.tables.SiteEntity
import com.medtroniclabs.spice.di.IoDispatcher
import com.medtroniclabs.spice.network.resource.Resource
import com.medtroniclabs.spice.ui.boarding.repo.OnBoardingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import okhttp3.ResponseBody
import javax.inject.Inject

@HiltViewModel
class LandingViewModel @Inject constructor(
    private val onBoardingRepo: OnBoardingRepository,
    @IoDispatcher private val dispatcherIO: CoroutineDispatcher
    ) :
    ViewModel() {

    val siteListLiveData = MutableLiveData<Resource<List<SiteEntity>>>()
    val siteStoredLiveData = MutableLiveData<Boolean>()
    val menuList = MutableLiveData<Resource<List<MenuEntity>>>()
    val userLogout = MutableLiveData<Resource<LogoutResponse>>()
    val dataCount = MutableLiveData<Long>()
    val switchOrganizationResponse = MutableLiveData<Resource<Map<String, Any>>>()
    var selectedSiteEntity: SiteEntity? = null
    val sessionResponse = MutableLiveData<Resource<ResponseBody>>()
    val offlineScreenedData = MutableLiveData<Long>()

    fun getSiteList(userSite: Boolean) {
        viewModelScope.launch(dispatcherIO) {
            try {
                siteListLiveData.postLoading()
                val siteList = onBoardingRepo.getSiteList(userSite, SecuredPreference.getUserId())
                siteListLiveData.postSuccess(siteList)
            } catch (e: Exception) {
                siteListLiveData.postError()
            }
        }
    }

    fun storeSelectedEntity(siteEntity: SiteEntity) {
        viewModelScope.launch(dispatcherIO) {
            try {
                onBoardingRepo.storeSelectedSiteEntity(siteEntity)
                siteStoredLiveData.postValue(true)
            } catch (e: Exception) {
                siteStoredLiveData.postValue(false)
            }
        }
    }

    fun getUserMenuListByRole(role: String) {
        viewModelScope.launch(dispatcherIO) {
            try {
                menuList.postLoading()
                val menuListData =
                    onBoardingRepo.getMenuListByRole(role, SecuredPreference.getUserId().toLong())
                menuList.postSuccess(menuListData)
            } catch (e: Exception) {
                menuList.postError()
            }
        }
    }

    fun userLogout(context: Context) {
        viewModelScope.launch(dispatcherIO) {
            try {
                userLogout.postLoading()
                val response = onBoardingRepo.userLogout()
                if (response.isSuccessful) {
                    SecuredPreference.clear(context)
                    userLogout.postSuccess(response.body())
                } else {
                    userLogout.postError(StringConverter.getErrorMessage(response.errorBody()))
                }
            } catch (e: Exception) {
                userLogout.postError()
            }
        }
    }

    fun checkOfflineDataCount() {
        viewModelScope.launch(dispatcherIO) {
            dataCount.postValue(onBoardingRepo.getUnSyncedDataCount())
        }
    }

    fun switchOrganization(request: SwitchOrganizationRequest) {
        viewModelScope.launch(dispatcherIO) {
            try {
                switchOrganizationResponse.postLoading()
                val response = onBoardingRepo.switchOrganization(request)
                if (response.isSuccessful) {
                    SecuredPreference.changeTenantId(request.tenantId)
                    switchOrganizationResponse.postSuccess(response.body())
                } else {
                    switchOrganizationResponse.postError()
                }
            } catch (e: Exception) {
                switchOrganizationResponse.postError()
            }
        }
    }

    fun validateSession() {
        viewModelScope.launch(dispatcherIO) {
            try {
                sessionResponse.postLoading()
                val session = onBoardingRepo.validateSession()
                sessionResponse.postSuccess(session.body())
            } catch (e: Exception) {
                sessionResponse.postError()
            }
        }
    }

    fun fetchOfflineScreenedCount() {
        viewModelScope.launch(dispatcherIO) {
            offlineScreenedData.postValue(onBoardingRepo.getUnSyncedDataCount())
        }
    }
}