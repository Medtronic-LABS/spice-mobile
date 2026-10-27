package org.medtroniclabs.uhis.ui.transfer.viewmodel

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Division through village selection for transfer search.
 * Option lists update from the level chosen above them.
 */
class GeoFilterState(
    scope: CoroutineScope,
) {
    private val divisionState = MutableStateFlow<String?>(null)
    private val districtState = MutableStateFlow<String?>(null)
    private val upazilaState = MutableStateFlow<String?>(null)
    private val unionState = MutableStateFlow<String?>(null)
    private val villageState = MutableStateFlow<String?>(null)
    private val showErrorsState = MutableStateFlow(false)

    val division: StateFlow<String?> = divisionState
    val district: StateFlow<String?> = districtState
    val upazila: StateFlow<String?> = upazilaState
    val union: StateFlow<String?> = unionState
    val village: StateFlow<String?> = villageState
    val showErrors: StateFlow<Boolean> = showErrorsState

    val divisions: List<String> = GEO.keys.toList()

    val districts: StateFlow<List<String>> =
        divisionState
            .map { selected -> selected?.let { GEO[it]?.keys?.toList() }.orEmpty() }
            .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val upazilas: StateFlow<List<String>> =
        combine(divisionState, districtState) { selectedDivision, selectedDistrict ->
            if (selectedDivision == null || selectedDistrict == null) {
                emptyList()
            } else {
                GEO[selectedDivision]
                    ?.get(selectedDistrict)
                    ?.keys
                    ?.toList()
                    .orEmpty()
            }
        }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    val unions: StateFlow<List<String>> =
        combine(divisionState, districtState, upazilaState) { selectedDivision, selectedDistrict, selectedUpazila ->
            if (selectedDivision == null || selectedDistrict == null || selectedUpazila == null) {
                emptyList()
            } else {
                GEO[selectedDivision]
                    ?.get(selectedDistrict)
                    ?.get(selectedUpazila)
                    ?.keys
                    ?.toList()
                    .orEmpty()
            }
        }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    val villages: StateFlow<List<String>> =
        combine(
            divisionState,
            districtState,
            upazilaState,
            unionState,
        ) { selectedDivision, selectedDistrict, selectedUpazila, selectedUnion ->
            if (selectedDivision == null || selectedDistrict == null || selectedUpazila == null || selectedUnion == null) {
                emptyList()
            } else {
                GEO[selectedDivision]
                    ?.get(selectedDistrict)
                    ?.get(selectedUpazila)
                    ?.get(selectedUnion)
                    .orEmpty()
            }
        }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    val isComplete: Boolean
        get() = villageState.value != null

    /**
     * Stores the division and clears every level below it.
     */
    fun selectDivision(value: String) {
        divisionState.value = value
        districtState.value = null
        upazilaState.value = null
        unionState.value = null
        villageState.value = null
        showErrorsState.value = false
    }

    /**
     * Stores the district and clears every level below it.
     */
    fun selectDistrict(value: String) {
        districtState.value = value
        upazilaState.value = null
        unionState.value = null
        villageState.value = null
        showErrorsState.value = false
    }

    /**
     * Stores the upazila and clears every level below it.
     */
    fun selectUpazila(value: String) {
        upazilaState.value = value
        unionState.value = null
        villageState.value = null
        showErrorsState.value = false
    }

    /**
     * Stores the union and clears the village.
     */
    fun selectUnion(value: String) {
        unionState.value = value
        villageState.value = null
        showErrorsState.value = false
    }

    /**
     * Stores the village and clears the incomplete-search error.
     */
    fun selectVillage(value: String) {
        villageState.value = value
        showErrorsState.value = false
    }

    /**
     * Shows or hides the incomplete-search error on the location dropdowns.
     */
    fun updateShowErrors(show: Boolean) {
        showErrorsState.value = show
    }

    private companion object {
        val GEO: Map<String, Map<String, Map<String, Map<String, List<String>>>>> =
            mapOf(
                "Rangpur" to
                    mapOf(
                        "Lalmonirhat" to
                            mapOf(
                                "Hatibandha" to mapOf("Ward 5" to listOf("Char Goaljan", "Gaddimari")),
                                "Patgram" to mapOf("Patgram Sadar" to listOf("Jagatberh")),
                            ),
                        "Kurigram" to mapOf("Ulipur" to mapOf("Ulipur Sadar" to listOf("Tabakpur"))),
                    ),
                "Dhaka" to
                    mapOf(
                        "Gazipur" to mapOf("Kaliakair" to mapOf("Ward 3" to listOf("Bashbari", "Sutipara"))),
                        "Narayanganj" to mapOf("Sonargaon" to mapOf("Ward 1" to listOf("Mograpara"))),
                    ),
            )
    }
}
