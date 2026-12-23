package org.medtroniclabs.uhis.ui.support

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.data.support.SupportDataBundle
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.repo.SupportDataRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import timber.log.Timber
import javax.inject.Inject

/**
 * Where a support request sent by [SupportDataViewModel] stands.
 */
sealed interface SupportDataState {
    data object Idle : SupportDataState

    data object Preparing : SupportDataState

    /**
     * [percent] is null when the request carries no app data, as there is no upload to measure.
     */
    data class Uploading(
        val percent: Int?,
    ) : SupportDataState

    data class Sent(
        val ticketRef: String?,
    ) : SupportDataState

    /**
     * Not a data class, so a retry that fails with the same message is still a new state: the
     * flow drops equal values, and the retry dialog would not come back.
     */
    class UploadFailed(
        val message: String?,
    ) : SupportDataState

    data object PrepareFailed : SupportDataState

    /**
     * The prepared app data is over the upload limit; the request can still go without it.
     */
    data object AppDataTooLarge : SupportDataState
}

/**
 * Drives a support request: export the app data if it is included, then upload straight away,
 * and retry with the same bundle and request id until it is sent or discarded. [discard] also
 * cancels a request that is still being prepared or uploaded.
 */
@HiltViewModel
class SupportDataViewModel @Inject constructor(
    private val repository: SupportDataRepository,
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
) : BaseViewModel(dispatcherIO) {
    val state: StateFlow<SupportDataState>
        field = MutableStateFlow<SupportDataState>(SupportDataState.Idle)

    private var bundle: SupportDataBundle? = null
    private var summary: String? = null

    private var requestJob: Job? = null

    /**
     * The latest [discard]. It is never cancelled, and [send] waits for it, so a cancelled request
     * has stopped and its files are gone before the next request writes its own.
     */
    private var discardJob: Job? = null

    /**
     * Prepares a new bundle for [summary], with a copy of the app data when [includeAppData] is
     * set, and uploads it, unless a send is already being prepared or uploaded.
     */
    fun send(
        summary: String,
        includeAppData: Boolean,
    ) {
        if (state.value is SupportDataState.Preparing || state.value is SupportDataState.Uploading) return
        state.value = if (includeAppData) SupportDataState.Preparing else SupportDataState.Uploading(percent = null)
        val pendingDiscard = discardJob
        requestJob = viewModelScope.launch(dispatcherIO) {
            pendingDiscard?.join()
            this@SupportDataViewModel.summary = summary
            bundle = null
            val prepared = try {
                repository.prepareBundle(includeAppData)
            } catch (e: Exception) {
                Timber.e(e, "Preparing app data for support failed")
                repository.discard()
                moveTo(SupportDataState.PrepareFailed)
                return@launch
            }
            ensureActive()
            if (repository.rejectTooLarge(prepared)) {
                moveTo(SupportDataState.AppDataTooLarge)
                return@launch
            }
            bundle = prepared
            upload(prepared, summary)
        }
    }

    /**
     * Sends the same summary again without app data, after the app data turned out too large.
     */
    fun sendWithoutAppData() {
        summary?.let { send(it, includeAppData = false) }
    }

    /**
     * Uploads the prepared bundle again after a failure, with the same request id.
     */
    fun retry() {
        val preparedBundle = bundle ?: return
        val preparedSummary = summary ?: return
        state.value = preparedBundle.uploadingState(0)
        requestJob = viewModelScope.launch(dispatcherIO) { upload(preparedBundle, preparedSummary) }
    }

    private suspend fun upload(
        preparedBundle: SupportDataBundle,
        preparedSummary: String,
    ) {
        moveTo(preparedBundle.uploadingState(0))
        val result = repository.upload(preparedBundle, preparedSummary) { percent ->
            moveTo(preparedBundle.uploadingState(percent))
        }
        if (result.state == ResourceState.SUCCESS) {
            clearBundle()
            moveTo(SupportDataState.Sent(result.data))
        } else {
            moveTo(SupportDataState.UploadFailed(result.message))
        }
    }

    /**
     * Moves a running request to [next]. Does nothing once the request was cancelled, so late
     * upload progress cannot bring the progress dialog back.
     */
    private fun moveTo(next: SupportDataState) = state.update { if (it is SupportDataState.Preparing || it is SupportDataState.Uploading) next else it }

    private fun SupportDataBundle.uploadingState(percent: Int) = SupportDataState.Uploading(percent.takeIf { file != null })

    /**
     * Stops the request if it is still running, then drops the bundle and its file, after the
     * health worker cancels. An upload the backend already received still creates a ticket.
     */
    fun discard() {
        state.value = SupportDataState.Idle
        val request = requestJob
        val pendingDiscard = discardJob
        request?.cancel()
        discardJob = viewModelScope.launch(dispatcherIO) {
            pendingDiscard?.join()
            request?.join()
            clearBundle()
        }
    }

    /**
     * Returns to idle once a final result has been shown.
     */
    fun onResultShown() {
        state.value = SupportDataState.Idle
    }

    private fun clearBundle() {
        bundle = null
        summary = null
        repository.discard()
    }

    override fun onCleared() {
        super.onCleared()
        repository.discard()
    }
}
