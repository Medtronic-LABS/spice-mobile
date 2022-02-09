package com.mdtlabs.ncd.ui.home

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.db.tables.MenuEntity
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.ui.boarding.repo.OnBoardingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject


@HiltViewModel
class HomeViewModel @Inject constructor(private val onBoardingRepo: OnBoardingRepository) :
    ViewModel() {

    val menuList = MutableLiveData<Resource<List<MenuEntity>>>()

    fun getUserMenuListByRole(role: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                menuList.postLoading()
                val menuListData = onBoardingRepo.getMenuListByRole(role, SecuredPreference.getUserId())
                menuList.postSuccess(menuListData)
            } catch (e: Exception) {
                menuList.postError()
            }
        }
    }
}