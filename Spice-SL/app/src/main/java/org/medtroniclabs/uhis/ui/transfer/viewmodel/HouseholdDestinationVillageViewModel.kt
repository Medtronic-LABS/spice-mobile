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
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.db.entity.ShasthyaShebikaEntity
import org.medtroniclabs.uhis.db.response.HouseHoldEntityWithLastActivity
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.repo.HouseHoldRepository
import org.medtroniclabs.uhis.repo.MetaRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import org.medtroniclabs.uhis.ui.transfer.model.DestinationVillageOption
import org.medtroniclabs.uhis.ui.transfer.model.HouseholdTransferOutcome
import javax.inject.Inject

/**
 * Catchment villages for the household destination screen, and the household being moved.
 */
@HiltViewModel
class HouseholdDestinationVillageViewModel @Inject constructor(
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
    private val houseHoldRepository: HouseHoldRepository,
    private val metaRepository: MetaRepository,
) : BaseViewModel(dispatcherIO) {
    private val householdState = MutableStateFlow<HouseHoldEntityWithLastActivity?>(null)
    val household: StateFlow<HouseHoldEntityWithLastActivity?> = householdState.asStateFlow()

    private val destinationVillagesState = MutableStateFlow<ImmutableList<DestinationVillageOption>>(persistentListOf())
    val destinationVillages: StateFlow<ImmutableList<DestinationVillageOption>> = destinationVillagesState.asStateFlow()

    private val selectedDestinationState = MutableStateFlow<DestinationVillageOption?>(null)
    val selectedDestination: StateFlow<DestinationVillageOption?> = selectedDestinationState.asStateFlow()

    private val loadFailedState = MutableStateFlow(false)
    val loadFailed: StateFlow<Boolean> = loadFailedState.asStateFlow()

    private var startedFor: Long? = null
    private var loadJob: Job? = null

    /**
     * Loads the household being transferred and the catchment villages it can move to.
     */
    fun load(householdId: Long) {
        if (startedFor == householdId) return
        startedFor = householdId
        loadJob?.cancel()
        householdState.value = null
        destinationVillagesState.value = persistentListOf()
        selectedDestinationState.value = null
        loadFailedState.value = false
        loadJob =
            viewModelScope.launch(dispatcherIO) {
                launch(dispatcherIO) { collectHousehold(householdId) }
                launch(dispatcherIO) { loadDestinationVillages() }
            }
    }

    /**
     * Selects a destination village.
     */
    fun selectDestination(village: DestinationVillageOption) {
        selectedDestinationState.value = village
    }

    /**
     * Builds the success details for the selected household and village.
     */
    fun confirmTransfer(): HouseholdTransferOutcome? {
        val household = householdState.value ?: return null
        val village = selectedDestinationState.value ?: return null
        val memberCount = household.totalRegisteredMembers
        return HouseholdTransferOutcome(
            familyName = household.name,
            memberCount = memberCount,
            newNumber = "HH-" + (village.householdCount + 1).toString().padStart(NEW_NUMBER_WIDTH, '0'),
            villageName = village.name,
            sourceNumber = household.householdNo.orEmpty(),
        )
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
     * Builds the catchment list from the logged-in user's Shasthya Shebikas and their sub-villages.
     */
    private suspend fun loadDestinationVillages() {
        destinationVillagesState.value =
            withContext(dispatcherIO) {
                val shebikas = metaRepository.getShastyhaShebikas(SecuredPreference.getUserId())
                val villageNameById = mutableMapOf<Long, String>()
                shebikas
                    .flatMap { shebika ->
                        metaRepository.getSubVillagesByShasthyaShebikaId(shebika.id).map { village ->
                            val parentName =
                                villageNameById.getOrPut(village.villageId) {
                                    houseHoldRepository
                                        .getVillageByID(village.villageId)
                                        .data
                                        ?.name
                                        .orEmpty()
                                }
                            DestinationVillageOption(
                                id = village.id,
                                name = village.name,
                                villageName = parentName.ifBlank { village.name },
                                ssName = shebika.displayLabel(),
                                householdCount = houseHoldRepository.getHouseholdsCountBasedSubVillage(village.id),
                            )
                        }
                    }.distinctBy { village -> village.id }
                    .sortedBy { village -> village.name }
                    .toImmutableList()
            }
    }

    private companion object {
        const val NEW_NUMBER_WIDTH = 4
    }
}

/**
 * Formats the Shasthya Shebika as SS id and name for the village card.
 */
private fun ShasthyaShebikaEntity.displayLabel(): String? {
    val label = if (ssId.isNullOrBlank()) name else "$ssId - $name"
    return label.ifBlank { null }
}
