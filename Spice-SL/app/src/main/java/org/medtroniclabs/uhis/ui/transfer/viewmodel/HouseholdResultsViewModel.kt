package org.medtroniclabs.uhis.ui.transfer.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.map
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.db.response.HouseHoldEntityWithLastActivity
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.model.household.HouseHoldSearchFilter
import org.medtroniclabs.uhis.repo.HouseHoldRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import org.medtroniclabs.uhis.ui.transfer.model.SearchLocation
import org.medtroniclabs.uhis.ui.transfer.navigation.HouseholdResults
import org.medtroniclabs.uhis.ui.transfer.navigation.searchLocationType
import javax.inject.Inject

/**
 * Households already stored on the device, narrowed by the search text on the results screen.
 */
@HiltViewModel
class HouseholdResultsViewModel @Inject constructor(
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
    savedStateHandle: SavedStateHandle,
    houseHoldRepository: HouseHoldRepository,
) : BaseViewModel(dispatcherIO) {
    /**
     * Region chosen on household search. Same type member results receives.
     */
    val location: SearchLocation = savedStateHandle.toRoute<HouseholdResults>(searchLocationType).location
    private val filterLiveData = MutableLiveData(HouseHoldSearchFilter())

    val households: LiveData<ImmutableList<HouseHoldEntityWithLastActivity>> =
        filterLiveData
            .switchMap { filter ->
                houseHoldRepository.getFilteredHouseholdsLiveData(
                    searchTerm = filter.searchInput,
                    ssIds = filter.filterBySs.mapNotNull { it.id },
                    subVillageIds = filter.filterBySubVillages.mapNotNull { it.id },
                    sortOrder = filter.sortOrder,
                )
            }.map { rows -> rows.toImmutableList() }

    private val searchTextState = MutableStateFlow("")
    val searchText: StateFlow<String> = searchTextState.asStateFlow()

    private val selectedHouseholdIdState = MutableStateFlow<Long?>(null)
    val selectedHouseholdId: StateFlow<Long?> = selectedHouseholdIdState.asStateFlow()

    private val searchQuery = MutableStateFlow<String?>(null)

    init {
        observeSearch()
    }

    /**
     * Updates the results search text. Blank text clears the query immediately. One or two
     * characters are ignored, and longer text is applied after a short pause.
     */
    fun onSearchTextChange(value: String) {
        searchTextState.value = value
        searchQuery.value = value
    }

    /**
     * Remembers which household row was opened, so it stays highlighted when the user comes back.
     */
    fun rememberSelectedHousehold(householdId: Long) {
        selectedHouseholdIdState.value = householdId
    }

    /**
     * Applies [search] to the household query. Other filter fields stay as they are.
     */
    private fun updateFilter(search: String) {
        val current = filterLiveData.value ?: HouseHoldSearchFilter()
        filterLiveData.postValue(current.copy(searchInput = search))
    }

    /**
     * Applies blank text immediately, ignores one or two characters, and applies longer text after a short pause.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeSearch() {
        viewModelScope.launch(dispatcherIO) {
            searchQuery
                .map { it?.trim() }
                .filterNotNull()
                .distinctUntilChanged()
                .flatMapLatest { query ->
                    when {
                        query.isEmpty() -> {
                            flowOf("")
                        }

                        query.length < MIN_SEARCH_LENGTH -> {
                            emptyFlow()
                        }

                        else -> {
                            flow {
                                delay(SEARCH_DEBOUNCE_MILLIS)
                                emit(query)
                            }
                        }
                    }
                }.collect { updateFilter(it) }
        }
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MILLIS = 500L
        const val MIN_SEARCH_LENGTH = 2
    }
}
