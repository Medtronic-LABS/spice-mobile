package org.medtroniclabs.uhis.db.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import org.medtroniclabs.uhis.db.entity.ScreeningEntity

@Dao
interface ScreeningDAO {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScreening(screeningEntity: ScreeningEntity): Long

    @Query("SELECT * FROM ScreeningEntity WHERE id = :id")
    suspend fun getScreeningById(id: Long): ScreeningEntity

    @Query("SELECT COUNT(screeningDetails) FROM screeningentity WHERE uploadStatus=0")
    fun getUnSyncedDataCountForNCDScreening(): LiveData<Long>
}
