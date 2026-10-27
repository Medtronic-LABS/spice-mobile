package org.medtroniclabs.uhis.ui.transfer.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.offlinesync.model.HouseholdMemberWithTb
import org.medtroniclabs.uhis.db.response.HouseHoldEntityWithLastActivity
import org.medtroniclabs.uhis.repo.HouseHoldRepository
import javax.inject.Inject

/**
 * Reads the household chosen on Select Destination.
 * The card and its members stay read only on the confirmation screen.
 */
@HiltViewModel
class DestinationHouseholdDetailsViewModel @Inject constructor(
    private val houseHoldRepository: HouseHoldRepository,
) : ViewModel() {
    var household by mutableStateOf<HouseHoldEntityWithLastActivity?>(null)
        private set

    var members by mutableStateOf<List<HouseholdMemberWithTb>>(emptyList())
        private set

    var loadFailed by mutableStateOf(false)
        private set

    private var startedFor: Long? = null
    private var loadJob: Job? = null

    /**
     * Loads the household card and its members for the selected id.
     */
    fun load(householdId: Long) {
        if (startedFor == householdId) return
        startedFor = householdId
        loadJob?.cancel()
        household = null
        members = emptyList()
        loadFailed = false
        loadJob =
            viewModelScope.launch {
                launch { collectHousehold(householdId) }
                launch { collectMembers(householdId) }
            }
    }

    /**
     * Logged-in user, shown as Assigned SK on the destination household.
     */
    fun loggedInSkName(): String {
        val user = SecuredPreference.getUserDetails()
        val name =
            listOfNotNull(user?.firstName, user?.lastName)
                .filter { part -> part.isNotBlank() }
                .joinToString(" ")
        return name.ifBlank { user?.username.orEmpty() }
    }

    private suspend fun collectHousehold(householdId: Long) {
        houseHoldRepository.getHouseholdCardDetailLiveData(householdId).asFlow().collect { rows ->
            val card = rows.firstOrNull()
            if (card == null) {
                loadFailed = true
            } else {
                household = card
            }
        }
    }

    private suspend fun collectMembers(householdId: Long) {
        houseHoldRepository.getAllHouseHoldMembersLiveData(householdId).asFlow().collect { rows ->
            members =
                rows
                    .filter { member -> member.isActive }
                    .sortedWith(
                        compareByDescending<HouseholdMemberWithTb> { member -> member.isHouseholdHead }
                            .thenBy { member -> member.name },
                    )
        }
    }
}
