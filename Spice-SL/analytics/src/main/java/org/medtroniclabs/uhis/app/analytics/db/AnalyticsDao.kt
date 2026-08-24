package org.medtroniclabs.uhis.app.analytics.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import org.medtroniclabs.uhis.app.analytics.model.Analytics

@Dao
interface AnalyticsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnalytics(analytics: Analytics): Long

    @Query("SELECT * FROM analytics ORDER BY id ASC")
    suspend fun getAllAnalytics(): List<Analytics>

    @Query("DELETE FROM analytics WHERE id IN (:ids)")
    suspend fun deleteAnalyticsByIds(ids: List<Long>)
}
