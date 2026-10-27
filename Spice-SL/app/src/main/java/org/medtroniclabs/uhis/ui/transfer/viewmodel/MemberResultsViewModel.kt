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
 * Members returned by the search filters screen, plus the in-list query and the chosen row.
 */
@HiltViewModel
class MemberResultsViewModel @Inject constructor(
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
) : BaseViewModel(dispatcherIO) {
    private val listQueryState = MutableStateFlow("")
    val listQuery: StateFlow<String> = listQueryState.asStateFlow()

    private val selectedMemberState = MutableStateFlow<TransferMember?>(null)
    val selectedMember: StateFlow<TransferMember?> = selectedMemberState.asStateFlow()

    /**
     * Members from the search that match the text typed on this screen.
     */
    fun visibleMembers(source: List<TransferMember>): List<TransferMember> {
        val text = listQueryState.value.trim()
        if (text.isEmpty()) return source
        return source.filter { member ->
            member.name.contains(text, ignoreCase = true) ||
                member.mobile.contains(text, ignoreCase = true) ||
                member.nid.contains(text, ignoreCase = true)
        }
    }

    /**
     * Updates the text used to narrow the results on this screen.
     */
    fun updateListQuery(value: String) {
        listQueryState.value = value
    }

    /**
     * Remembers the member chosen from the results list.
     */
    fun selectMember(member: TransferMember) {
        selectedMemberState.value = member
    }
}
