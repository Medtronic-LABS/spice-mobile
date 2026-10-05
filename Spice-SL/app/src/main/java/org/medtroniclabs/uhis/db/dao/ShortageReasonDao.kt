package org.medtroniclabs.uhis.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import org.medtroniclabs.uhis.db.entity.ShortageReasonEntity

@Dao
interface ShortageReasonDao {
    @Query("SELECT * FROM shortageReason where type=:type")
    suspend fun getNCDShortageEntries(type: String): List<ShortageReasonEntity>

    @Query("DELETE FROM shortageReason")
    suspend fun deleteNCDShortageReason()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveNCDShortageReason(diseaseEntityList: List<ShortageReasonEntity>)
}
