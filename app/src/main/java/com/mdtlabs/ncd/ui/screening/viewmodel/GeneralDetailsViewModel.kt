package com.mdtlabs.ncd.ui.screening.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.screening.SiteDetails
import com.mdtlabs.ncd.db.tables.SiteEntity
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.screening.repo.ScreeningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GeneralDetailsViewModel @Inject constructor(private val screeningRepository: ScreeningRepository) :
    ViewModel() {

    val siteDetail = SiteDetails()
    val siteDetailSaved = MutableLiveData<Resource<Boolean>>()
    var accountSiteListLiveData = MutableLiveData<Resource<ArrayList<SiteEntity>>>()

    fun saveChosenSiteDetails() {
        viewModelScope.launch(Dispatchers.IO) {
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
        viewModelScope.launch(Dispatchers.IO) {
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