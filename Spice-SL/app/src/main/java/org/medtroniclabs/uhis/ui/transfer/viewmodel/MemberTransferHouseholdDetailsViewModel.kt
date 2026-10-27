package org.medtroniclabs.uhis.ui.transfer.viewmodel

import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.offlinesync.model.HouseholdMemberWithTb
import org.medtroniclabs.uhis.db.response.HouseHoldEntityWithLastActivity
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.repo.HouseHoldRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import javax.inject.Inject

/**
 * Destination household for a member transfer.
 * The card and its members stay read only on the confirmation screen.
 */
@HiltViewModel
class MemberTransferHouseholdDetailsViewModel @Inject constructor(
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
    private val houseHoldRepository: HouseHoldRepository,
) : BaseViewModel(dispatcherIO) {
    private val householdState = MutableStateFlow<HouseHoldEntityWithLastActivity?>(null)
    val household: StateFlow<HouseHoldEntityWithLastActivity?> = householdState.asStateFlow()

    private val membersState = MutableStateFlow<List<HouseholdMemberWithTb>>(emptyList())
    val members: StateFlow<List<HouseholdMemberWithTb>> = membersState.asStateFlow()

    private val loadFailedState = MutableStateFlow(false)
    val loadFailed: StateFlow<Boolean> = loadFailedState.asStateFlow()

    private var startedFor: Long? = null
    private var loadJob: Job? = null

    /**
     * Loads the household card and its members for the selected id.
     */
    fun load(householdId: Long) {
        if (startedFor == householdId) return
        startedFor = householdId
        loadJob?.cancel()
        householdState.value = null
        membersState.value = emptyList()
        loadFailedState.value = false
        loadJob =
            viewModelScope.launch(dispatcherIO) {
                launch(dispatcherIO) { collectHousehold(householdId) }
                launch(dispatcherIO) { collectMembers(householdId) }
            }
    }

    /**
     * Logged-in user, shown as Assigned SK on the destination household.
     */
    private fun readLoggedInSkName(): String {
        val user = SecuredPreference.getUserDetails()
        val name =
            listOfNotNull(user?.firstName, user?.lastName)
                .filter { part -> part.isNotBlank() }
                .joinToString(" ")
        return name.ifBlank { user?.username.orEmpty() }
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
     * Watches active members for [householdId], with the household head first and the rest by name.
     */
    private suspend fun collectMembers(householdId: Long) {
        houseHoldRepository
            .getAllHouseHoldMembersLiveData(householdId)
            .asFlow()
            .flowOn(Dispatchers.Main.immediate)
            .collect { rows ->
                membersState.value =
                    rows
                        .filter { member -> member.isActive }
                        .sortedWith(
                            compareByDescending<HouseholdMemberWithTb> { member -> member.isHouseholdHead }
                                .thenBy { member -> member.name },
                        )
            }
    }
}
