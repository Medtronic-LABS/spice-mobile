package org.medtroniclabs.uhis.ui.patientEdit.viewModel

import android.content.Context
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.appextensions.postError
import org.medtroniclabs.uhis.appextensions.postLoading
import org.medtroniclabs.uhis.appextensions.postSuccess
import org.medtroniclabs.uhis.db.local.RoomHelper
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.formgeneration.model.FormLayout
import org.medtroniclabs.uhis.formgeneration.source.FormSourceLoader
import org.medtroniclabs.uhis.formgeneration.source.FormSourcePolicy
import org.medtroniclabs.uhis.formgeneration.source.toFormResponse
import org.medtroniclabs.uhis.network.SingleLiveEvent
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.ui.BaseViewModel
import javax.inject.Inject

@HiltViewModel
class NCDFormViewModel @Inject constructor(
    @IoDispatcher override var dispatcherIO: CoroutineDispatcher,
    private val roomHelper: RoomHelper,
) : BaseViewModel(dispatcherIO) {
    val ncdFormResponse = SingleLiveEvent<Resource<List<FormLayout>>>()

    /**
     * Loads the community patient-edit form and posts it through the same [ncdFormResponse] stream.
     *
     * The form is read from the server copy when its form is switched to the server and the copy is safe,
     * otherwise from the bundled `registration.json` (UHIS-3406).
     *
     * @param context used to open the bundled asset
     */
    fun getRegistrationForm(context: Context) {
        viewModelScope.launch(dispatcherIO) {
            ncdFormResponse.postLoading()
            try {
                val formResponse = FormSourceLoader
                    .load(
                        formType = FormSourcePolicy.REGISTRATION,
                        assetName = REGISTRATION_ASSET,
                        assets = context.assets,
                        roomHelper = roomHelper,
                        analyticsRepository = analyticsRepository,
                    ).toFormResponse()
                ncdFormResponse.postSuccess(formResponse.formLayout)
            } catch (e: Exception) {
                ncdFormResponse.postError()
            }
        }
    }

    private companion object {
        const val REGISTRATION_ASSET = "registration"
    }
}
