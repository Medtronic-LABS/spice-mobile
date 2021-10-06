package com.mdtlabs.ncd.ui

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.common.AppConstants.TEMP_ERROR_MESSAGE
import com.mdtlabs.ncd.formgeneration.model.FormResponseRootModel
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.ui.boarding.repo.OnBoardingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(private val onBoardingRepo: OnBoardingRepository) :
    ViewModel() {

    var formResponseLiveData = MutableLiveData<Resource<FormResponseRootModel>>()

    fun fetchWorkFlow(workFlow:String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                formResponseLiveData.postLoading()
                val response = onBoardingRepo.getDynamicFormsRemote(workFlow)
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        formResponseLiveData.postSuccess(body)
                    } else {
                        formResponseLiveData.postError(TEMP_ERROR_MESSAGE)
                    }
                } else {
                    formResponseLiveData.postError(TEMP_ERROR_MESSAGE)
                }
            } catch (e: Exception) {
                formResponseLiveData.postError(e.message)
            }
        }
    }

}