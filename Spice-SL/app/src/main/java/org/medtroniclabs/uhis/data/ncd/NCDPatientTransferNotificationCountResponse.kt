package org.medtroniclabs.uhis.data.ncd

import com.google.gson.annotations.SerializedName

data class NCDPatientTransferNotificationCountResponse(
    @SerializedName("count")
    val patientTransferCount: Long,
)
