package org.medtroniclabs.uhis.common

import com.google.gson.JsonObject
import com.google.gson.JsonParser

/**
 * The risk thresholds for blood pressure and glucose, as the server sends them (UHIS-3413). Every accessor falls back to
 * the value the app had before the thresholds became data, so an older server, a missing domain or an invalid value
 * changes nothing. Values the server would not have accepted (a number out of range, or out of order) are ignored as a
 * whole domain, like the server does. The ranges mirror the server's `RiskBands.validate`.
 *
 * Where the server and the app used different numbers for one boundary, each has its own name (`server*`, `app*`);
 * only the `app*` ones and the shared ones are read here.
 */
object RiskBands {
    const val BLOOD_PRESSURE = "bloodPressure"
    const val GLUCOSE = "glucose"

    internal const val PREFERENCE_KEY = "risk_bands"

    private val BP_DEFAULTS =
        mapOf(
            "crisisSystolic" to 180.0,
            "crisisDiastolic" to 110.0,
            "hypotensionSystolic" to 90.0,
            "hypotensionDiastolic" to 60.0,
            "highSystolic" to 160.0,
            "highDiastolic" to 100.0,
            "raisedSystolic" to 140.0,
            "raisedDiastolic" to 90.0,
        )

    private val GLUCOSE_DEFAULTS =
        mapOf(
            "hypoglycemia" to 3.9,
            "moderateFrom" to 13.9,
            "higherModerateFrom" to 16.7,
            "highAbove" to 27.8,
            "serverLowFrom" to 4.4,
            "serverFbsLowTo" to 7.2,
            "serverFbsRaisedFrom" to 7.3,
            "serverRbsLowTo" to 9.9,
            "serverRbsRaisedFrom" to 10.0,
            "appLowBandTo" to 4.5,
            "appFbsRaisedFrom" to 7.0,
            "appRbsRaisedAbove" to 9.9,
        )

    private val DEFAULTS = mapOf(BLOOD_PRESSURE to BP_DEFAULTS, GLUCOSE to GLUCOSE_DEFAULTS)

    @Volatile
    private var stored: Map<String, Map<String, Double>>? = null

    /**
     * Replaces the thresholds with the server's [json] (the `riskBands` object of the form-data response) and keeps it
     * for the next start. A null or invalid [json] clears them, so the defaults apply.
     */
    fun refresh(json: String?) {
        stored = parse(json)
        runCatching { SecuredPreference.putString(PREFERENCE_KEY, json) }
    }

    fun clear() {
        stored = null
    }

    /** One threshold: the server's value when valid, else the default. */
    fun value(
        domain: String,
        key: String,
    ): Double = effective(domain)[key] ?: DEFAULTS.getValue(domain).getValue(key)

    fun bp(key: String): Int = value(BLOOD_PRESSURE, key).toInt()

    fun glucose(key: String): Double = value(GLUCOSE, key)

    private fun effective(domain: String): Map<String, Double> {
        val current = stored ?: load().also { stored = it }
        return current[domain] ?: DEFAULTS.getValue(domain)
    }

    private fun load(): Map<String, Map<String, Double>> = parse(runCatching { SecuredPreference.getString(PREFERENCE_KEY) }.getOrNull())

    /** Domains that parse and validate; a domain that does not is left out so its defaults apply. */
    fun parse(json: String?): Map<String, Map<String, Double>> {
        if (json.isNullOrBlank()) return emptyMap()
        val root =
            runCatching { JsonParser.parseString(json).asJsonObject }.getOrNull() ?: return emptyMap()
        val out = mutableMapOf<String, Map<String, Double>>()
        DEFAULTS.forEach { (domain, defaults) ->
            val sent = root.get(domain)?.takeIf { it.isJsonObject }?.asJsonObject ?: return@forEach
            val merged = defaults.toMutableMap()
            val ok = sent.entrySet().all { (key, element) ->
                val value = element.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asDouble
                (key in defaults && value != null).also { valid -> if (valid) merged[key] = value!! }
            }
            if (ok && isValid(domain, merged)) out[domain] = merged
        }
        return out
    }

    private fun isValid(
        domain: String,
        v: Map<String, Double>,
    ): Boolean {
        val min = if (domain == BLOOD_PRESSURE) 30.0 else 0.5
        val max = if (domain == BLOOD_PRESSURE) 300.0 else 60.0
        if (v.values.any { it < min || it > max }) return false

        fun ordered(vararg keys: String) = keys.toList().zipWithNext().all { (a, b) -> v.getValue(a) < v.getValue(b) }
        return if (domain == BLOOD_PRESSURE) {
            ordered("hypotensionSystolic", "raisedSystolic", "highSystolic", "crisisSystolic") &&
                ordered("hypotensionDiastolic", "raisedDiastolic", "highDiastolic", "crisisDiastolic")
        } else {
            ordered("hypoglycemia", "moderateFrom", "higherModerateFrom", "highAbove") &&
                ordered("hypoglycemia", "serverLowFrom", "serverFbsLowTo", "serverFbsRaisedFrom", "moderateFrom") &&
                ordered("serverLowFrom", "serverRbsLowTo", "serverRbsRaisedFrom", "moderateFrom") &&
                ordered("hypoglycemia", "appLowBandTo", "appFbsRaisedFrom", "moderateFrom") &&
                ordered("appLowBandTo", "appRbsRaisedAbove", "moderateFrom")
        }
    }
}
