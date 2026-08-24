package org.medtroniclabs.uhis.app.analytics.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsUtils.getCurrentDateTimeInUTC
import java.util.UUID

@Entity(tableName = "analytics")
data class Analytics(
    @PrimaryKey(autoGenerate = true)
    var id: Long = 0,
    val eventId: String = UUID.randomUUID().toString(),
    val userId: String,
    val role: String,
    val eventType: String,
    val parameter: String,
    val sessionId: String? = null,
    val lastSyncDate: String? = null,
    val createdAt: String = getCurrentDateTimeInUTC(),
    var updateAt: String = getCurrentDateTimeInUTC(),
)
