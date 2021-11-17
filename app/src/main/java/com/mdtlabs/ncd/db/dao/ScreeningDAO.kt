package com.mdtlabs.ncd.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mdtlabs.ncd.db.tables.ScreeningEntity

@Dao
interface ScreeningDAO {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScreening(screeningEntity: ScreeningEntity)

    /**
     * Fetch screening detail
     */
    @Query("SELECT * FROM ScreeningEntity")
    suspend fun getAllScreening(): List<ScreeningEntity>


    /**
     * delete screening entries from db
     */
    @Query("DELETE FROM ScreeningEntity")
    suspend fun deleteAllScreening()

    @Query("SELECT count(*) FROM ScreeningEntity WHERE userId=:userId AND createdAt BETWEEN :startDate AND :endDate")
    suspend fun getScreenedPatientCount(
        startDate: Long,
        endDate: Long,
        userId: String
    ): Long

}