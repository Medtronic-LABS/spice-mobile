package org.medtroniclabs.uhis.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import org.medtroniclabs.uhis.db.entity.FollowUpCall

@Dao
interface FollowUpCallsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFollowUpCall(followUpCall: FollowUpCall)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFollowUpCalls(followUpCalls: List<FollowUpCall>)

    @Query("SELECT * FROM FollowUpCall WHERE followUpId = :followUpId AND isSynced = 0")
    suspend fun getAllFollowUpCalls(followUpId: Long): List<FollowUpCall>

    @Query("DELETE FROM FollowUpCall")
    suspend fun deleteAllFollowUpCalls()

    @Query("SELECT * FROM FollowUpCall WHERE followUpId IN (:followUpIds)")
    suspend fun getFollowUpCallsByFollowUpIds(followUpIds: List<Long>): List<FollowUpCall>

    @Query("UPDATE FollowUpCall SET isSynced = :isSynced WHERE id IN (:ids)")
    suspend fun updateSyncSuccess(
        ids: List<Long>,
        isSynced: Int = 1,
    )

    @Query("SELECT * FROM FollowUpCall WHERE followUpId = :followUpId AND callDate = :callDate AND calledByUserId =:userId")
    suspend fun getFollowupCall(
        followUpId: Long,
        callDate: String,
        userId: String,
    ): FollowUpCall?
}
