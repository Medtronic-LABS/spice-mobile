package org.medtroniclabs.uhis.data.resource

import org.medtroniclabs.uhis.BuildConfig
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.common.SecuredPreference

data class RequestAllEntities(
    var villageIds: List<Long> = listOf(),
    val lastSyncTime: String? = null,
    var memberIds: List<Long> = listOf(),
    var practitionerId: String? = null,
    val userId: Long = SecuredPreference.getUserId(),
    val appVersionName: String = BuildConfig.VERSION_NAME,
    val appVersionCode: Int = BuildConfig.VERSION_CODE,
    val deviceId: String? = SecuredPreference.getDeviceId(),
    val appType: String = DefinedParams.COMMUNITY,
    // Null, and so left out of the JSON, unless a resync is pending; the backend logs them in
    // offline_sync_log to track which devices have applied it.
    val resyncToken: String? = SecuredPreference.getString(SecuredPreference.EnvironmentKey.RESYNC_PENDING_TOKEN.name),
    val resyncScope: String? = SecuredPreference.getString(SecuredPreference.EnvironmentKey.RESYNC_PENDING_SCOPE.name),
)
