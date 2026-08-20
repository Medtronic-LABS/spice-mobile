package org.medtroniclabs.uhis.ui.patientEdit.viewModel

import android.content.Context
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.appextensions.postError
import org.medtroniclabs.uhis.appextensions.postLoading
import org.medtroniclabs.uhis.appextensions.postSuccess
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.formgeneration.model.FormLayout
import org.medtroniclabs.uhis.formgeneration.model.FormResponse
import org.medtroniclabs.uhis.network.SingleLiveEvent
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.ui.BaseViewModel
import javax.inject.Inject

@HiltViewModel
class NCDFormViewModel @Inject constructor(
    @IoDispatcher override var dispatcherIO: CoroutineDispatcher,
) : BaseViewModel(dispatcherIO) {
    val ncdFormResponse = SingleLiveEvent<Resource<List<FormLayout>>>()

    /**
     * Loads a form layout bundled as an asset (e.g. the community patient-edit form which is not
     * synced from the backend) and posts it through the same [ncdFormResponse] stream.
     */
    fun getFormFromAsset(
        context: Context,
        fileName: String,
    ) {
        viewModelScope.launch(dispatcherIO) {
            ncdFormResponse.postLoading()
            try {
                val json = CommonUtils.getStringFromAssets(fileName, context.assets)
                val formResponse = Gson().fromJson(json, FormResponse::class.java)
                ncdFormResponse.postSuccess(formResponse.formLayout)
            } catch (e: Exception) {
                ncdFormResponse.postError()
            }
        }
    }
}
