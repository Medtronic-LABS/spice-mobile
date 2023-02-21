package com.medtroniclabs.spice.common

import ai.causalfoundry.android.sdk.core.builders.CfLogIdentityEvent
import ai.causalfoundry.android.sdk.core.event_types.IdentityAction

object BenshiUtils {

    fun identityEvent(userId: Long, type: IdentityAction, update: Boolean = false) {
        CfLogIdentityEvent.Builder()
            .setAppUserId(userId.toString())
            .setIdentifyAction(type)
            .updateImmediately(update)
            .build()
    }
}