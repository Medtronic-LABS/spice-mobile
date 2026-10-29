package org.medtroniclabs.uhis.ui.transfer.navigation

import android.net.Uri
import android.os.Bundle
import androidx.navigation.NavType
import kotlinx.serialization.json.Json
import org.medtroniclabs.uhis.ui.transfer.model.SearchLocation
import kotlin.reflect.KType
import kotlin.reflect.typeOf

/**
 * Route type for [SearchLocation]. Navigation has no built-in NavType for this class.
 */
val SearchLocationNavType =
    object : NavType<SearchLocation>(isNullableAllowed = false) {
        override fun get(
            bundle: Bundle,
            key: String,
        ): SearchLocation? = bundle.getString(key)?.let(::parseValue)

        override fun put(
            bundle: Bundle,
            key: String,
            value: SearchLocation,
        ) {
            bundle.putString(key, serializeAsValue(value))
        }

        override fun parseValue(value: String): SearchLocation = Json.decodeFromString(Uri.decode(value))

        override fun serializeAsValue(value: SearchLocation): String = Uri.encode(Json.encodeToString(value))
    }

/**
 * Type map required wherever a route carries [SearchLocation].
 */
val searchLocationType: Map<KType, NavType<*>> = mapOf(typeOf<SearchLocation>() to SearchLocationNavType)
