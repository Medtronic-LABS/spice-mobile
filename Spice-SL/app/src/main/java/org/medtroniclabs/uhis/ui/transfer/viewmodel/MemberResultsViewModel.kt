package org.medtroniclabs.uhis.ui.transfer.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.repo.TransferRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import org.medtroniclabs.uhis.ui.transfer.datasource.TRANSFER_MEMBER_PAGE_LIMIT
import org.medtroniclabs.uhis.ui.transfer.datasource.TransferMemberDataSource
import org.medtroniclabs.uhis.ui.transfer.model.TransferMember
import org.medtroniclabs.uhis.ui.transfer.model.toApiValue
import org.medtroniclabs.uhis.ui.transfer.navigation.MemberResults
import org.medtroniclabs.uhis.ui.transfer.navigation.searchLocationType
import javax.inject.Inject

/**
 * Members returned for the region passed from search, plus the in-list query and the chosen row.
 */
@HiltViewModel
class MemberResultsViewModel @Inject constructor(
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
    savedStateHandle: SavedStateHandle,
    private val transferRepository: TransferRepository,
) : BaseViewModel(dispatcherIO) {
    private val listQueryState = MutableStateFlow("")
    val listQuery: StateFlow<String> = listQueryState.asStateFlow()

    private val selectedMemberState = MutableStateFlow<TransferMember?>(null)
    val selectedMember: StateFlow<TransferMember?> = selectedMemberState.asStateFlow()

    private val route = savedStateHandle.toRoute<MemberResults>(searchLocationType)

    private val memberPages =
        Pager(
            config =
                PagingConfig(
                    pageSize = TRANSFER_MEMBER_PAGE_LIMIT,
                    initialLoadSize = TRANSFER_MEMBER_PAGE_LIMIT,
                    enablePlaceholders = false,
                ),
            pagingSourceFactory = {
                TransferMemberDataSource(
                    location = route.location,
                    gender = route.gender.toApiValue(),
                    ageRange = route.ageRange.toApiValue(),
                    transferRepository = transferRepository,
                )
            },
        ).flow.cachedIn(viewModelScope)

    val members: Flow<PagingData<TransferMember>> =
        combine(memberPages, listQueryState) { pagingData, query ->
            val text = query.trim()
            if (text.isEmpty()) {
                pagingData
            } else {
                pagingData.filter { member -> member.matches(text) }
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

private fun TransferMember.matches(query: String): Boolean =
    name.contains(query, ignoreCase = true) ||
        mobile.contains(query, ignoreCase = true) ||
        nid.contains(query, ignoreCase = true)
