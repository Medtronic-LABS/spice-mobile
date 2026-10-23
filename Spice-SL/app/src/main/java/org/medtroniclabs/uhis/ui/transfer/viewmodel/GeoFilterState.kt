package org.medtroniclabs.uhis.ui.transfer.viewmodel

import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

@Stable
class GeoFilterState {
    var division by mutableStateOf<String?>(null)
        private set
    var district by mutableStateOf<String?>(null)
        private set
    var upazila by mutableStateOf<String?>(null)
        private set
    var union by mutableStateOf<String?>(null)
        private set
    var village by mutableStateOf<String?>(null)
        private set
    var showErrors by mutableStateOf(false)

    val divisions: List<String> = GEO.keys.toList()

    val districts: List<String> by derivedStateOf {
        division?.let { GEO[it]?.keys?.toList() }.orEmpty()
    }

    val upazilas: List<String> by derivedStateOf {
        division?.let { div -> district?.let { GEO[div]?.get(it)?.keys?.toList() } }.orEmpty()
    }

    val unions: List<String> by derivedStateOf {
        division
            ?.let { div ->
                district?.let { dist ->
                    upazila?.let {
                        GEO[div]
                            ?.get(dist)
                            ?.get(it)
                            ?.keys
                            ?.toList()
                    }
                }
            }.orEmpty()
    }

    val villages: List<String> by derivedStateOf {
        division
            ?.let { div ->
                district?.let { dist ->
                    upazila?.let { upz -> union?.let { GEO[div]?.get(dist)?.get(upz)?.get(it) } }
                }
            }.orEmpty()
    }

    val isComplete: Boolean
        get() = village != null

    fun selectDivision(value: String) {
        division = value
        district = null
        upazila = null
        union = null
        village = null
        showErrors = false
    }

    fun selectDistrict(value: String) {
        district = value
        upazila = null
        union = null
        village = null
        showErrors = false
    }

    fun selectUpazila(value: String) {
        upazila = value
        union = null
        village = null
        showErrors = false
    }

    fun selectUnion(value: String) {
        union = value
        village = null
        showErrors = false
    }

    fun selectVillage(value: String) {
        village = value
        showErrors = false
    }

    fun clear() {
        division = null
        district = null
        upazila = null
        union = null
        village = null
        showErrors = false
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
