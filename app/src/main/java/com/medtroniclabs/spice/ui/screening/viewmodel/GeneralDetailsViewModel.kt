package com.medtroniclabs.spice.ui.screening.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medtroniclabs.spice.appextensions.postLoading
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.screening.SiteDetails
import com.medtroniclabs.spice.db.tables.SiteEntity
import com.medtroniclabs.spice.di.IoDispatcher
import com.medtroniclabs.spice.network.resource.Resource
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.screening.repo.ScreeningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GeneralDetailsViewModel @Inject constructor(
    private val screeningRepository: ScreeningRepository,
    @IoDispatcher private val dispatcherIO: CoroutineDispatcher
    ) :
    ViewModel() {

    var isFromAssessment = false
    val siteDetail = SiteDetails()
    val siteDetailSaved = MutableLiveData<Resource<Boolean>>()
    var accountSiteListLiveData = MutableLiveData<Resource<ArrayList<SiteEntity>>>()

    fun saveChosenSiteDetails() {
        viewModelScope.launch(dispatcherIO) {
            siteDetailSaved.postLoading()
            try {
                screeningRepository.saveChosenSiteDetail(siteDetail)
                siteDetailSaved.postValue(Resource(ResourceState.SUCCESS, true))
            } catch (e: Exception) {
                siteDetailSaved.postValue(Resource(ResourceState.SUCCESS, false))
            }
        }
    }

    fun fetchAccountSiteList() {
        viewModelScope.launch(dispatcherIO) {
            accountSiteListLiveData.postLoading()
            try {
                val accountSiteList = screeningRepository.getAccountSiteList(SecuredPreference.getUserId())
                val siteList = Resource(ResourceState.SUCCESS, ArrayList(accountSiteList))
                accountSiteListLiveData.postValue(siteList)
            } catch (e: Exception) {
                accountSiteListLiveData.postValue(Resource(ResourceState.ERROR))
            }
        }
    }

}