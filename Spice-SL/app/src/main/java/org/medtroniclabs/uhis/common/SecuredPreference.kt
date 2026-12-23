package org.medtroniclabs.uhis.common

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.medtroniclabs.uhis.data.FeatureFlag
import org.medtroniclabs.uhis.data.IdentityType
import org.medtroniclabs.uhis.data.LoginResponse
import org.medtroniclabs.uhis.data.RemainingAttemptsCountByType
import org.medtroniclabs.uhis.data.offlinesync.model.FollowUpCriteria
import org.medtroniclabs.uhis.model.CulturePreference
import org.medtroniclabs.uhis.ui.followup.FollowUpDefinedParams
import java.lang.reflect.Type

object SecuredPreference {
    enum class EnvironmentKey {
        TOKEN,
        USERNAME,
        PHONE_NUMBER,
        PASSWORD,
        ISLOGGEDIN,
        ISOFFLINELOGIN,
        ISMETALOADED,
        USER_RESPONSE,
        USER_ID,
        DEVICE_ID,
        USER_FHIR_ID,
        ORGANIZATION_ID,
        ORGANIZATION_FHIR_ID,
        OFFLINE_SYNC_REQUEST_ID,
        FOLLOW_UP_CRITERIA,
        DEFAULT_SITE_ID,
        VILLAGE_IDS,

        /**
         * Deprecated combined watermark. Still written as the min of the four entity lastSyncTimes
         * so existing callers keep an incremental timestamp. Prefer the per-API keys below.
         */
        SERVER_LAST_SYNCED,

        /** Per-API last sync watermark for POST /offline-sync/households. */
        HOUSEHOLDS_LAST_SYNCED,

        /** Per-API last sync watermark for POST /offline-sync/members. */
        MEMBERS_LAST_SYNCED,

        /**
         * Per-API last sync watermark for POST /offline-sync/follow-ups. Replaces the earlier
         * FOLLOW_UPS_LAST_SYNCED key, so an upgraded installation starts without it and fetches
         * every follow-up, completed ones included, once.
         */
        FOLLOW_UPS_LAST_SYNCED_V2,

        /** Resync token received at login but not yet applied on this device. */
        RESYNC_PENDING_TOKEN,

        /** Widest scope among the pending resync tokens, as a ResyncScope name. */
        RESYNC_PENDING_SCOPE,

        /** Last resync token this device applied; compared against the token in each login response. */
        LAST_APPLIED_RESYNC_TOKEN,

        /** True while the backend is correcting this user's data; written on every online login. */
        RESYNC_FROZEN,
        TENANT_ID,
        DISTRICT_ID,
        CHIEFDOM_ID,
        IDENTITY_TYPES,
        CURRENT_LATITUDE,
        CURRENT_LONGITUDE,
        IS_NON_COMMUNITY,
        IS_COMMUNITY,

        /**
         * Whether the user's current health facility is NCD-360 (facility-linked referral care
         * available), as opposed to Non-NCD 360 (community-level NCD service only, no facility
         * linkage). Set from the synced clinical workflow list on each forms sync - see
         * `saveClinicalWorkflowsInDb` in `MetaRepository`.
         */
        IS_NCD_360_ENABLED,

        /**
         * True when the last forms pull carried a workflow manifest list (even an empty one). Lets a cold start
         * rebuild the registry from Room and still tell "no workflow enabled" from "older server".
         */
        WORKFLOW_MANIFESTS_PROVIDED,

        /** Last server config version fully applied (forms/workflows/menus/manifests). Absent until the server sends one. */
        APPLIED_CONFIG_VERSION,
        IS_TERMS_AND_CONDITIONS_APPROVED,
        LINKED_VILLAGE_IDS,
        USER_CULTURE,
        OLD_USER_ID,
        PEER_SUPERVISOR_ID,
        BACKGROUNDTIMESTAMP,

        DEFAULT_CHIEFDOM_ID_FOR_NURSE,

        /** Names of the [FeatureFlag]s enabled by the last user-data response. */
        FEATURES,

        /** Maximum call attempts per follow-up tab type, as JSON, from user-data `remainingAttemptsCountByType`. */
        TELE_SUPPORT_MAX_ATTEMPTS_BY_TYPE,

        /** Maximum call attempts for any follow-up tab that [TELE_SUPPORT_MAX_ATTEMPTS_BY_TYPE] misses, from user-data `remainingAttemptsCount`. */
        TELE_SUPPORT_MAX_ATTEMPTS,
    }

    private const val DEFAULT_SUFFIX = "_preferences"

    private var mPrefs: SharedPreferences? = null

    // getUserId() is called from every BaseEntity subclass's constructor (its createdBy property
    // initializer), which made it a hot path during bulk entity construction: EncryptedSharedPreferences
    // decrypts via the Android Keystore on every single get call, not just once, so 4642
    // HouseholdMemberEntity constructions during one first-time sync measured ~1.7s just from this -
    // the same "expensive thing redone per-row instead of once" pattern already found and fixed for
    // Gson in OfflineStatusTypeConverter (UHIS-2678 investigation). Cached here and kept in sync by
    // putLong, since USER_ID only ever changes via that call.
    @Volatile
    private var cachedUserId: Long? = null

    var notificationIds: List<Int>? = null

    // The app-wide Gson from Hilt, set by build().
    private lateinit var gson: Gson

    fun build(
        mKey: String,
        context: Context,
        gson: Gson,
    ) {
        this.gson = gson
        initPrefs(context, mKey + DEFAULT_SUFFIX)
    }

    private fun initPrefs(
        context: Context,
        prefsName: String,
    ) {
        val mainKeyAlias = MasterKey
            .Builder(context, MasterKey.DEFAULT_MASTER_KEY_ALIAS)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        mPrefs = EncryptedSharedPreferences.create(
            context,
            prefsName,
            mainKeyAlias,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    /**
     * Returns the underlying SharedPreference instance
     *
     * @return an instance of the SharedPreference
     * @throws RuntimeException if SharedPreference instance has not been instantiated yet.
     */
    private val preferences: SharedPreferences
        get() {
            if (mPrefs != null) {
                return mPrefs!!
            }
            throw RuntimeException(
                "Prefs class not correctly instantiated. Please call Builder.setContext().build() in the Application class onCreate.",
            )
        }

    /**
     * @return Returns a map containing a list of pairs key/value representing
     * the preferences.
     * @see android.content.SharedPreferences.getAll
     */
    val all: Map<String, *>
        get() = preferences.all

    /**
     * Retrieves a stored int value.
     *
     * @param key      The name of the preference to retrieve.
     * @param defValue Value to return if this preference does not exist.
     * @return Returns the preference value if it exists, or defValue.
     * @throws ClassCastException if there is a preference with this name that is not
     * an int.
     * @see android.content.SharedPreferences.getInt
     */
    fun getInt(
        key: String,
        defValue: Int,
    ): Int = preferences.getInt(key, defValue)

    /**
     * Retrieves a stored int value, or 0 if the preference does not exist.
     *
     * @param key      The name of the preference to retrieve.
     * @return Returns the preference value if it exists, or 0.
     * @throws ClassCastException if there is a preference with this name that is not
     * an int.
     * @see android.content.SharedPreferences.getInt
     */
    fun getInt(key: String): Int = preferences.getInt(key, 0)

    /**
     * Retrieves a stored boolean value.
     *
     * @param key      The name of the preference to retrieve.
     * @param defValue Value to return if this preference does not exist.
     * @return Returns the preference value if it exists, or defValue.
     * @throws ClassCastException if there is a preference with this name that is not a boolean.
     * @see android.content.SharedPreferences.getBoolean
     */
    fun getBoolean(
        key: String,
        defValue: Boolean,
    ): Boolean = preferences.getBoolean(key, defValue)

    /**
     * Retrieves a stored boolean value, or false if the preference does not exist.
     *
     * @param key      The name of the preference to retrieve.
     * @return Returns the preference value if it exists, or false.
     * @throws ClassCastException if there is a preference with this name that is not a boolean.
     * @see android.content.SharedPreferences.getBoolean
     */
    fun getBoolean(key: String): Boolean = getBoolean(key, false)

    fun getBoolean(key: EnvironmentKey): Boolean = getBoolean(key.name)

    fun getBoolean(
        key: EnvironmentKey,
        defValue: Boolean,
    ): Boolean = getBoolean(key.name, defValue)

    /**
     * Retrieves a stored long value.
     *
     * @param key      The name of the preference to retrieve.
     * @param defValue Value to return if this preference does not exist.
     * @return Returns the preference value if it exists, or defValue.
     * @throws ClassCastException if there is a preference with this name that is not a long.
     * @see android.content.SharedPreferences.getLong
     */
    fun getLong(
        key: String,
        defValue: Long,
    ): Long = preferences.getLong(key, defValue)

    /**
     * Retrieves a stored long value, or 0 if the preference does not exist.
     *
     * @param key      The name of the preference to retrieve.
     * @return Returns the preference value if it exists, or 0.
     * @throws ClassCastException if there is a preference with this name that is not a long.
     * @see android.content.SharedPreferences.getLong
     */
    fun getLong(key: String): Long = preferences.getLong(key, 0L)

    /**
     * Returns the double that has been saved as a long raw bits value in the long preferences.
     *
     * @param key      The name of the preference to retrieve.
     * @param defValue the double Value to return if this preference does not exist.
     * @return Returns the preference value if it exists, or defValue.
     * @throws ClassCastException if there is a preference with this name that is not a long.
     * @see android.content.SharedPreferences.getLong
     */
    fun getDouble(
        key: String,
        defValue: Double,
    ): Double =
        java.lang.Double.longBitsToDouble(
            preferences.getLong(
                key,
                java.lang.Double.doubleToLongBits(defValue),
            ),
        )

    /**
     * Returns the double that has been saved as a long raw bits value in the long preferences.
     * Returns 0 if the preference does not exist.
     *
     * @param key      The name of the preference to retrieve.
     * @return Returns the preference value if it exists, or 0.
     * @throws ClassCastException if there is a preference with this name that is not a long.
     * @see android.content.SharedPreferences.getLong
     */
    fun getDouble(key: String): Double =
        java.lang.Double.longBitsToDouble(
            preferences.getLong(
                key,
                java.lang.Double.doubleToLongBits(0.0),
            ),
        )

    /**
     * Retrieves a stored float value.
     *
     * @param key      The name of the preference to retrieve.
     * @param defValue Value to return if this preference does not exist.
     * @return Returns the preference value if it exists, or defValue.
     * @throws ClassCastException if there is a preference with this name that is not a float.
     * @see android.content.SharedPreferences.getFloat
     */
    fun getFloat(
        key: String,
        defValue: Float,
    ): Float = preferences.getFloat(key, defValue)

    /**
     * Retrieves a stored float value, or 0 if the preference does not exist.
     *
     * @param key      The name of the preference to retrieve.
     * @return Returns the preference value if it exists, or 0.
     * @throws ClassCastException if there is a preference with this name that is not a float.
     * @see android.content.SharedPreferences.getFloat
     */
    fun getFloat(key: String): Float = preferences.getFloat(key, 0.0f)

    /**
     * Retrieves a stored String value.
     *
     * @param key      The name of the preference to retrieve.
     * @param defValue Value to return if this preference does not exist.
     * @return Returns the preference value if it exists, or defValue.
     * @throws ClassCastException if there is a preference with this name that is not a String.
     * @see android.content.SharedPreferences.getString
     */
    fun getString(
        key: String,
        defValue: String?,
    ): String? = preferences.getString(key, defValue)

    /**
     * Retrieves a stored String value, or an empty string if the preference does not exist.
     *
     * @param key      The name of the preference to retrieve.
     * @return Returns the preference value if it exists, or "".
     * @throws ClassCastException if there is a preference with this name that is not a String.
     * @see android.content.SharedPreferences.getString
     */
    fun getString(key: String): String? = preferences.getString(key, null)

    /**
     * Stores a long value.
     *
     * @param key   The name of the preference to modify.
     * @param value The new value for the preference.
     * @see android.content.SharedPreferences.Editor.putLong
     */
    fun putLong(
        key: String,
        value: Long,
    ) {
        preferences.edit {
            putLong(key, value)
        }
        if (key == EnvironmentKey.USER_ID.name) {
            cachedUserId = value
        }
    }

    /**
     * Stores an integer value.
     *
     * @param key   The name of the preference to modify.
     * @param value The new value for the preference.
     * @see android.content.SharedPreferences.Editor.putInt
     */
    fun putInt(
        key: String,
        value: Int,
    ) {
        preferences.edit {
            putInt(key, value)
        }
    }

    /**
     * Stores a double value as a long raw bits value.
     *
     * @param key   The name of the preference to modify.
     * @param value The double value to be save in the preferences.
     * @see android.content.SharedPreferences.Editor.putLong
     */
    fun putDouble(
        key: String,
        value: Double,
    ) {
        preferences.edit {
            putLong(key, java.lang.Double.doubleToRawLongBits(value))
        }
    }

    /**
     * Stores a float value.
     *
     * @param key   The name of the preference to modify.
     * @param value The new value for the preference.
     * @see android.content.SharedPreferences.Editor.putFloat
     */
    fun putFloat(
        key: String,
        value: Float,
    ) {
        preferences.edit {
            putFloat(key, value)
        }
    }

    /**
     * Stores a boolean value.
     *
     * @param key   The name of the preference to modify.
     * @param value The new value for the preference.
     * @see android.content.SharedPreferences.Editor.putBoolean
     */
    fun putBoolean(
        key: String,
        value: Boolean,
    ) {
        preferences.edit {
            putBoolean(key, value)
        }
    }

    fun putBoolean(
        key: EnvironmentKey,
        value: Boolean,
    ) {
        putBoolean(key.name, value)
    }

    /**
     * Stores a String value.
     *
     * @param key   The name of the preference to modify.
     * @param value The new value for the preference.
     * @param commit Writes synchronously when true. Needed only by callers that cannot rely on
     * the usual lifecycle flush - the default apply() can lose the write if the process is
     * killed before it reaches disk.
     * @see android.content.SharedPreferences.Editor.putString
     */
    fun putString(
        key: String,
        value: String?,
        commit: Boolean = false,
    ) {
        preferences.edit(commit = commit) {
            putString(key, value)
        }
    }

    /**
     * Removes a preference value.
     *
     * @param key The name of the preference to remove.
     * @see android.content.SharedPreferences.Editor.remove
     */
    fun remove(
        key: String,
        commit: Boolean = false,
    ) {
        val prefs = preferences
        prefs.edit(commit = commit) {
            remove(key)
        }
    }

    /**
     * Removes a preference value.
     *
     * @param key The name of the preference to remove.
     * @see android.content.SharedPreferences.Editor.remove
     */
    fun remove(
        key: EnvironmentKey,
        commit: Boolean = false,
    ) {
        remove(key.name, commit)
    }

    /**
     * Checks if a value is stored for the given key.
     *
     * @param key The name of the preference to check.
     * @return `true` if the storage contains this key value, `false` otherwise.
     * @see android.content.SharedPreferences.contains
     */
    operator fun contains(key: String): Boolean = preferences.contains(key)

    fun saveStringArray(
        key: String,
        array: Array<String>,
        commit: Boolean = false,
    ) {
        preferences.edit(commit = commit) {
            val set = HashSet<String>()
            set.addAll(array)
            putStringSet(key, set)
        }
    }

    fun getStringArray(key: String): Array<String>? {
        val set = preferences.getStringSet(key, null)
        return set?.toTypedArray()
    }

    fun saveLongList(
        key: String,
        list: List<Long>,
    ) {
        preferences.edit {
            val jsonString = gson.toJson(list)
            putString(key, jsonString)
        }
    }

    fun getLongList(key: String): List<Long> {
        val jsonString = preferences.getString(key, null)
        return if (jsonString != null) {
            val type = object : TypeToken<List<Long>>() {}.type
            gson.fromJson(jsonString, type)
        } else {
            emptyList()
        }
    }

    fun clear(context: Context) =
        clearWithFallback {
            context.getSharedPreferences("SecuredPreference", Context.MODE_PRIVATE).edit { clear() }
        }

    internal fun clearWithFallback(clearFallback: () -> Unit) {
        val username = getString(EnvironmentKey.USERNAME.name)
        val phoneNumber = getString(EnvironmentKey.PHONE_NUMBER.name)
        val password = getString(EnvironmentKey.PASSWORD.name)
        val requestIds =
            getStringArray(EnvironmentKey.OFFLINE_SYNC_REQUEST_ID.name)
        val followUpCriteria = getString(EnvironmentKey.FOLLOW_UP_CRITERIA.name)
        val villageIds = getString(EnvironmentKey.VILLAGE_IDS.name)
        val serverLastSyncedTime = getString(EnvironmentKey.SERVER_LAST_SYNCED.name)
        val householdsLastSynced = getString(EnvironmentKey.HOUSEHOLDS_LAST_SYNCED.name)
        val membersLastSynced = getString(EnvironmentKey.MEMBERS_LAST_SYNCED.name)
        val followUpsLastSynced = getString(EnvironmentKey.FOLLOW_UPS_LAST_SYNCED_V2.name)
        // Kept so an auth-token expiry in the middle of a resync doesn't lose it. RESYNC_FROZEN is
        // not kept: every online login writes it again.
        val resyncPendingToken = getString(EnvironmentKey.RESYNC_PENDING_TOKEN.name)
        val resyncPendingScope = getString(EnvironmentKey.RESYNC_PENDING_SCOPE.name)
        val lastAppliedResyncToken = getString(EnvironmentKey.LAST_APPLIED_RESYNC_TOKEN.name)
        val deviceId = getString(EnvironmentKey.DEVICE_ID.name)
        val community = getBoolean(EnvironmentKey.IS_COMMUNITY.name)
        val nonCommunity = getBoolean(EnvironmentKey.IS_NON_COMMUNITY.name)
        val isTermsAndConditionsApproved = getBoolean(EnvironmentKey.IS_TERMS_AND_CONDITIONS_APPROVED.name)
        val userFhirId = getString(EnvironmentKey.USER_FHIR_ID.name)
        val organizationFhirId = getString(EnvironmentKey.ORGANIZATION_FHIR_ID.name)
        val spiceUserId = getLong(EnvironmentKey.USER_ID.name)
        // Kept so an offline login after a session expiry runs with the same feature flags.
        // Only an online login reloads them from user-data.
        val features = getStringArray(EnvironmentKey.FEATURES.name)
        val riskBands = getString(RiskBands.PREFERENCE_KEY)
        val appliedConfigVersion = if (contains(EnvironmentKey.APPLIED_CONFIG_VERSION.name)) {
            getLong(EnvironmentKey.APPLIED_CONFIG_VERSION.name)
        } else {
            null
        }
        val manifestsProvided = getBoolean(EnvironmentKey.WORKFLOW_MANIFESTS_PROVIDED.name)
        try {
            preferences.edit { clear() }
        } catch (e: Exception) {
            clearFallback()
        } finally {
            putString(EnvironmentKey.USERNAME.name, username)
            putString(EnvironmentKey.PHONE_NUMBER.name, phoneNumber)
            putString(EnvironmentKey.PASSWORD.name, password)
            putString(EnvironmentKey.USER_FHIR_ID.name, userFhirId)
            putString(EnvironmentKey.ORGANIZATION_FHIR_ID.name, organizationFhirId)
            putLong(EnvironmentKey.USER_ID.name, spiceUserId)
            putString(EnvironmentKey.FOLLOW_UP_CRITERIA.name, followUpCriteria)
            // Committed synchronously, same reasoning as every other write to this key - it's the
            // only durable record that a sync batch is outstanding.
            requestIds?.let { saveStringArray(EnvironmentKey.OFFLINE_SYNC_REQUEST_ID.name, it, commit = true) }
            putString(EnvironmentKey.VILLAGE_IDS.name, villageIds)
            putString(EnvironmentKey.SERVER_LAST_SYNCED.name, serverLastSyncedTime)
            putString(EnvironmentKey.HOUSEHOLDS_LAST_SYNCED.name, householdsLastSynced)
            putString(EnvironmentKey.MEMBERS_LAST_SYNCED.name, membersLastSynced)
            putString(EnvironmentKey.FOLLOW_UPS_LAST_SYNCED_V2.name, followUpsLastSynced)
            putString(EnvironmentKey.RESYNC_PENDING_TOKEN.name, resyncPendingToken)
            putString(EnvironmentKey.RESYNC_PENDING_SCOPE.name, resyncPendingScope)
            putString(EnvironmentKey.LAST_APPLIED_RESYNC_TOKEN.name, lastAppliedResyncToken)
            putString(EnvironmentKey.DEVICE_ID.name, deviceId)
            putBoolean(EnvironmentKey.IS_COMMUNITY.name, community)
            putBoolean(EnvironmentKey.IS_NON_COMMUNITY.name, nonCommunity)
            putBoolean(EnvironmentKey.IS_TERMS_AND_CONDITIONS_APPROVED.name, isTermsAndConditionsApproved)
            features?.let { saveStringArray(EnvironmentKey.FEATURES.name, it) }
            putString(RiskBands.PREFERENCE_KEY, riskBands)
            appliedConfigVersion?.let { putLong(EnvironmentKey.APPLIED_CONFIG_VERSION.name, it) }
            putBoolean(EnvironmentKey.WORKFLOW_MANIFESTS_PROVIDED.name, manifestsProvided)
        }
    }

    /**
     * Replaces the saved feature flags with [features], so a flag the response leaves out is
     * turned off. Unknown values (null) are dropped.
     */
    fun putFeatures(features: List<FeatureFlag?>?) {
        saveStringArray(
            EnvironmentKey.FEATURES.name,
            features.orEmpty().mapNotNull { it?.name }.toTypedArray(),
        )
    }

    /**
     * Whether the last user-data response enabled [flag].
     */
    fun isFeatureEnabled(flag: FeatureFlag): Boolean = getStringArray(EnvironmentKey.FEATURES.name)?.contains(flag.name) == true

    /**
     * Saves the maximum Tele Support call attempts from user-data: per follow-up tab type, and
     * the single count used for a tab the per-type value misses. A null count is saved as 0,
     * which reads back as missing.
     */
    fun putTeleSupportMaxAttempts(
        maxAttemptsByType: RemainingAttemptsCountByType?,
        maxAttempts: Int?,
    ) {
        putString(
            EnvironmentKey.TELE_SUPPORT_MAX_ATTEMPTS_BY_TYPE.name,
            maxAttemptsByType?.let { gson.toJson(it) },
        )
        putInt(EnvironmentKey.TELE_SUPPORT_MAX_ATTEMPTS.name, maxAttempts ?: 0)
    }

    /**
     * Maximum Tele Support call attempts for the [followUpType] tab, as last sent by user-data.
     * The first positive value of: that tab's `remainingAttemptsCountByType` value, then
     * `remainingAttemptsCount`, then [FollowUpDefinedParams.DEFAULT_MAX_CALL_ATTEMPTS].
     */
    fun getTeleSupportMaxAttempts(followUpType: String): Int {
        val maxAttemptsByType = getString(EnvironmentKey.TELE_SUPPORT_MAX_ATTEMPTS_BY_TYPE.name)?.let { json ->
            runCatching { gson.fromJson(json, RemainingAttemptsCountByType::class.java) }.getOrNull()
        }
        return maxAttemptsByType?.forType(followUpType)?.takeIf { it > 0 }
            ?: getInt(EnvironmentKey.TELE_SUPPORT_MAX_ATTEMPTS.name).takeIf { it > 0 }
            ?: FollowUpDefinedParams.DEFAULT_MAX_CALL_ATTEMPTS
    }

    fun putUserDetails(loginResponse: LoginResponse) {
        val loginResponseString = gson.toJson(loginResponse)
        putLong(EnvironmentKey.USER_ID.name, loginResponse.id)
        putString(EnvironmentKey.USER_RESPONSE.name, loginResponseString)
    }

    fun getUserDetails(): LoginResponse? {
        val userResponseString = getString(EnvironmentKey.USER_RESPONSE.name)
        val type: Type = object : TypeToken<LoginResponse>() {}.type
        return try {
            gson.fromJson(userResponseString, type)
        } catch (e: Exception) {
            null
        }
    }

    fun putFollowUpCriteria(followUpCriteria: FollowUpCriteria) {
        val followUpCriteriaString = gson.toJson(followUpCriteria)
        putString(EnvironmentKey.FOLLOW_UP_CRITERIA.name, followUpCriteriaString)
    }

    fun getFollowUpCriteria(): FollowUpCriteria? {
        val followUpCriteriaString = getString(EnvironmentKey.FOLLOW_UP_CRITERIA.name)
        val type: Type = object : TypeToken<FollowUpCriteria>() {}.type
        return gson.fromJson(followUpCriteriaString, type)
    }

    fun getUserId(): Long = cachedUserId ?: getLong(EnvironmentKey.USER_ID.name).also { cachedUserId = it }

    fun getOldUserId(): Long = getLong(EnvironmentKey.OLD_USER_ID.name)

    fun getDeviceId(): String? = getString(EnvironmentKey.DEVICE_ID.name)

    fun getPhoneNumberCode(): String? = getUserDetails()?.country?.phoneNumberCode

    fun getRole(): String = getUserDetails()?.roles?.first()?.name ?: ""

    fun getTermsAndConditionsStatus(): Boolean = getBoolean(EnvironmentKey.IS_TERMS_AND_CONDITIONS_APPROVED.name)

    fun putIdentityTypes(types: List<IdentityType>) {
        val typesString = gson.toJson(types)
        putString(EnvironmentKey.IDENTITY_TYPES.name, typesString)
    }

    fun getIdentityTypes(): List<IdentityType>? {
        val identityTypesString = getString(EnvironmentKey.IDENTITY_TYPES.name)
        val type: Type = object : TypeToken<List<IdentityType>>() {}.type
        return gson.fromJson(identityTypesString, type)
    }

    fun logout(isNetworkAvailable: Boolean): Boolean {
        if (isNetworkAvailable) { // If network available usual logout
            return logout()
        } else { // If network not available the clear logged in flag
            remove(EnvironmentKey.ISLOGGEDIN.name)
            remove(EnvironmentKey.ISOFFLINELOGIN.name)
        }
        return true
    }

    fun logout(): Boolean {
        remove(EnvironmentKey.ISLOGGEDIN.name)
        remove(EnvironmentKey.TOKEN.name)
        remove(EnvironmentKey.ISOFFLINELOGIN.name)
        return true
    }

    fun getUserFhirId(): String = getString(EnvironmentKey.USER_FHIR_ID.name) ?: ""

    fun getOrganizationId(): Long = getLong(EnvironmentKey.ORGANIZATION_ID.name)

    fun getOrganizationFhirId(): String = getString(EnvironmentKey.ORGANIZATION_FHIR_ID.name) ?: ""

    fun getTenantId(): Long = getLong(EnvironmentKey.TENANT_ID.name)

    fun getDistrictId(): Long = getLong(EnvironmentKey.DISTRICT_ID.name)

    fun getChiefdomId(): Long = getLong(EnvironmentKey.CHIEFDOM_ID.name)

    fun getTimeZoneId(): String? {
        getString(EnvironmentKey.USER_RESPONSE.name)?.let { userResponseString ->
            val type: Type = object : TypeToken<LoginResponse>() {}.type
            val usersResponse = gson.fromJson<LoginResponse>(userResponseString, type)
            return usersResponse.timezone?.offset
        }
        return null
    }

    fun getDeviceID(): Long? = getUserDetails()?.deviceInfoId

    fun getCountryId(): Long? = getUserDetails()?.country?.id

    fun setUserPreference(
        locale: Long,
        name: String,
        enabled: Boolean,
    ) {
        val culture = getCulturePreference()
        if (culture == null) {
            saveCulturePreference(CulturePreference(locale, name, enabled))
        } else {
            culture.cultureId = locale
            culture.name = name
            culture.isTranslationEnabled = enabled
            saveCulturePreference(culture)
        }
    }

    fun getIsTranslationEnabled() = getCulturePreference()?.isTranslationEnabled ?: false

    fun getCultureName() = getCulturePreference()?.name ?: DefinedParams.EN_LOCALE

    private fun saveCulturePreference(model: CulturePreference) {
        val culture = gson.toJson(model)
        putString(EnvironmentKey.USER_CULTURE.name, culture)
    }

    /**
     * Saves culture preference synchronously (commit) so it is visible immediately
     * before navigating to login screen after language change.
     */
    fun setUserPreferenceSync(
        locale: Long,
        name: String,
        enabled: Boolean,
    ) {
        val culture = getCulturePreference()
        val toSave = if (culture == null) {
            CulturePreference(locale, name, enabled)
        } else {
            culture.cultureId = locale
            culture.name = name
            culture.isTranslationEnabled = enabled
            culture
        }
        val cultureJson = gson.toJson(toSave)
        preferences.edit(commit = true) { putString(EnvironmentKey.USER_CULTURE.name, cultureJson) }
    }

    private fun getCulturePreference(): CulturePreference? {
        val userResponseString = getString(EnvironmentKey.USER_CULTURE.name)
        val type: Type = object : TypeToken<CulturePreference>() {}.type
        return gson.fromJson(userResponseString, type)
    }

    fun getCultureId() = getCulturePreference()?.cultureId ?: 0

    fun canDoRegistration(): Boolean = true
}
