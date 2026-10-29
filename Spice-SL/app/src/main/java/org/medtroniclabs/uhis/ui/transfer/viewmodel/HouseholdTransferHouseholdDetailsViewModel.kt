package org.medtroniclabs.uhis.ui.transfer.viewmodel

import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.medtroniclabs.uhis.data.offlinesync.model.HouseholdMemberWithTb
import org.medtroniclabs.uhis.db.response.HouseHoldEntityWithLastActivity
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.repo.HouseHoldRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import javax.inject.Inject

/**
 * Household card and members for a household transfer.
 */
@HiltViewModel
class HouseholdTransferHouseholdDetailsViewModel @Inject constructor(
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
    private val houseHoldRepository: HouseHoldRepository,
) : BaseViewModel(dispatcherIO) {
    private val householdState = MutableStateFlow<HouseHoldEntityWithLastActivity?>(null)
    val household: StateFlow<HouseHoldEntityWithLastActivity?> = householdState.asStateFlow()

    private val membersState = MutableStateFlow<ImmutableList<HouseholdMemberWithTb>>(persistentListOf())
    val members: StateFlow<ImmutableList<HouseholdMemberWithTb>> = membersState.asStateFlow()

    private val loadFailedState = MutableStateFlow(false)
    val loadFailed: StateFlow<Boolean> = loadFailedState.asStateFlow()

    private var startedFor: Long? = null
    private var loadJob: Job? = null

    /**
     * Loads the household card and its active members.
     */
    fun load(householdId: Long) {
        if (startedFor == householdId) return
        startedFor = householdId
        loadJob?.cancel()
        householdState.value = null
        membersState.value = persistentListOf()
        loadFailedState.value = false
        loadJob =
            viewModelScope.launch(dispatcherIO) {
                launch(dispatcherIO) { collectHousehold(householdId) }
                launch(dispatcherIO) { loadMembers(householdId) }
            }
    }

    /**
     * Watches the household card for [householdId]. Marks the load failed when no card exists.
     */
    private suspend fun collectHousehold(householdId: Long) {
        houseHoldRepository
            .getHouseholdCardDetailLiveData(householdId)
            .asFlow()
            .flowOn(Dispatchers.Main.immediate)
            .collect { rows ->
                val card = rows.firstOrNull()
                if (card == null) {
                    loadFailedState.value = true
                } else {
                    householdState.value = card
                }
            }
    }

    /**
     * Loads active members for [householdId], with the household head first.
     */
    private suspend fun loadMembers(householdId: Long) {
        membersState.value =
            withContext(dispatcherIO) {
                houseHoldRepository
                    .getAllHouseHoldMemberList(householdId)
                    .filter { member -> member.isActive }
                    .sortedByDescending { member -> member.isHouseholdHead }
                    .map { member ->
                        HouseholdMemberWithTb(
                            name = member.name,
                            isHouseholdHead = member.isHouseholdHead,
                        )
                    }.toImmutableList()
            }
    }
}
