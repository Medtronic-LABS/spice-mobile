package org.medtroniclabs.uhis.app.analytics.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import org.medtroniclabs.uhis.app.analytics.model.Analytics
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams

@Dao
interface AnalyticsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnalytics(analytics: Analytics): Long

    // Bounded on purpose: the table is unbounded otherwise, so a backlogged device would load
    // every row into memory and serialize the lot into one upload. Whatever is left over goes
    // out on the next run, 15 minutes later.
    @Query("SELECT * FROM analytics ORDER BY id ASC LIMIT :limit")
    suspend fun getAllAnalytics(limit: Int): List<Analytics>

    @Query("DELETE FROM analytics WHERE id IN (:ids)")
    suspend fun deleteAnalyticsByIds(ids: List<Long>)

    /**
     * Deletes the given ids in batches that stay under SQLite's bind-variable ceiling.
     *
     * Room expands a collection parameter into one bind variable per element and does not chunk
     * it, and SQLite caps those at 999 before v3.32 - which Android ships only from API 31. Above
     * that limit the statement throws and, because `IN` is all-or-nothing, deletes nothing at all;
     * the store then never drains and every later upload re-sends the device's full history
     * (UHIS-3045). The transaction keeps a mid-way failure from leaving half the batch deleted.
     */
    @Transaction
    suspend fun deleteAnalyticsByIdsInBatches(ids: List<Long>) {
        ids.chunked(AnalyticsDefinedParams.DELETE_BATCH_SIZE).forEach { batch -> deleteAnalyticsByIds(batch) }
    }
}
