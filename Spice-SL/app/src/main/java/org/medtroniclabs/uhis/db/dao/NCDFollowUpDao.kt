package org.medtroniclabs.uhis.db.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import org.medtroniclabs.uhis.db.entity.NCDCallDetails
import org.medtroniclabs.uhis.db.entity.NCDFollowUp
import org.medtroniclabs.uhis.db.entity.NCDPatientDetailsEntity

@Dao
interface NCDFollowUpDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNCDFollowUp(followUp: NCDFollowUp): Long

    @Query("DELETE FROM NCDFollowUp")
    suspend fun deleteAllNCDFollowUps()

    @Query("SELECT * FROM NCDCallDetails WHERE isSynced = 0")
    suspend fun getAllNCDCallDetails(): List<NCDCallDetails>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNCDPatientDetails(patients: NCDPatientDetailsEntity): Long

    @Query("DELETE FROM NCDPatientDetailsEntity")
    suspend fun deleteAllNCDPatientDetails()

    @Query("SELECT * FROM NCDPatientDetailsEntity WHERE id = :id")
    suspend fun getPatientBasedOnId(id: String): NCDPatientDetailsEntity

    @Query("DELETE FROM NCDCallDetails WHERE id = :id")
    suspend fun deleteCallDetails(id: Long)

    @Query("SELECT COUNT(id) FROM NCDCallDetails WHERE isSynced = 0")
    fun getUnSyncedNCDFollowUpCount(): LiveData<Long>
}
