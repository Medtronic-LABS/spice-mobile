package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class SwitchOrganizationRequest(
    @SerializedName("tenant_id") val tenantId: String,
    @SerializedName("device_info") var deviceInfo: DeviceInfo
)