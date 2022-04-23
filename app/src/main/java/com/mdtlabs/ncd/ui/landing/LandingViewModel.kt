package com.mdtlabs.ncd.ui.landing

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.common.StringConverter
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.LogoutResponse
import com.mdtlabs.ncd.data.model.SwitchOrganizationRequest
import com.mdtlabs.ncd.db.tables.MenuEntity
import com.mdtlabs.ncd.db.tables.SiteEntity
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.ui.boarding.repo.OnBoardingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.ResponseBody
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class LandingViewModel @Inject constructor(private val onBoardingRepo: OnBoardingRepository) :
    ViewModel() {

    val siteListLiveData = MutableLiveData<Resource<List<SiteEntity>>>()
    val siteStoredLiveData = MutableLiveData<Boolean>()
    val menuList = MutableLiveData<Resource<List<MenuEntity>>>()
    val userLogout = MutableLiveData<Resource<LogoutResponse>>()
    val dataCount = MutableLiveData<Long>()
    val switchOrganizationResponse = MutableLiveData<Resource<Map<String, Any>>>()
    var selectedSiteEntity: SiteEntity? = null
    val sessionResponse = MutableLiveData<Resource<ResponseBody>>()

    fun getSiteList(userSite: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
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
        viewModelScope.launch(Dispatchers.IO) {
            try {
                onBoardingRepo.storeSelectedSiteEntity(siteEntity)
                val selectedSite = onBoardingRepo.getSelectedSiteEntity()
                Timber.d(selectedSite?.name ?: "")
                siteStoredLiveData.postValue(true)
            } catch (e: Exception) {
                siteStoredLiveData.postValue(false)
            }
        }
    }

    fun getUserMenuListByRole(role: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                menuList.postLoading()
                val menuListData =
                    onBoardingRepo.getMenuListByRole(role, SecuredPreference.getUserId())
                menuList.postSuccess(menuListData)
            } catch (e: Exception) {
                menuList.postError()
            }
        }
    }

    fun userLogout() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                userLogout.postLoading()
                val response = onBoardingRepo.userLogout()
                if (response.isSuccessful) {
                    SecuredPreference.clear()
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
        viewModelScope.launch(Dispatchers.IO) {
            dataCount.postValue(onBoardingRepo.getUnSyncedDataCount())
        }
    }

    fun switchOrganization(request: SwitchOrganizationRequest) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                switchOrganizationResponse.postLoading()
                val response = onBoardingRepo.switchOrganization(request)
                if (response.isSuccessful) {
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
        viewModelScope.launch(Dispatchers.IO) {
            try {
                sessionResponse.postLoading()
                val session = onBoardingRepo.validateSession()
                sessionResponse.postSuccess(session.body())
            } catch (e: Exception) {
                sessionResponse.postError()
            }
        }
    }

}