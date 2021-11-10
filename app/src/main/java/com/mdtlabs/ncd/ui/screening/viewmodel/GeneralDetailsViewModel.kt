package com.mdtlabs.ncd.ui.screening.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.screening.model.SiteDetails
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

}