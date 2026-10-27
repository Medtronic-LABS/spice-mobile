package org.medtroniclabs.uhis.ui.transfer.viewmodel

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.ui.BaseViewModel
import org.medtroniclabs.uhis.ui.transfer.model.TransferMember
import javax.inject.Inject

/**
 * Member chosen for a member transfer.
 * Later screens read this while the screen stays on the back stack.
 */
@HiltViewModel
class MemberTransferMemberDetailsViewModel @Inject constructor(
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
) : BaseViewModel(dispatcherIO) {
    private val memberState = MutableStateFlow<TransferMember?>(null)
    val member: StateFlow<TransferMember?> = memberState.asStateFlow()

    /**
     * Stores the member opened from the results list.
     */
    fun show(member: TransferMember) {
        if (memberState.value == member) return
        memberState.value = member
    }
}
