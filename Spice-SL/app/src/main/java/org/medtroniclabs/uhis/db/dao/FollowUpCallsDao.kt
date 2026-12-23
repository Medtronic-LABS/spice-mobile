package org.medtroniclabs.uhis.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Transaction
import androidx.sqlite.db.SupportSQLiteQuery
import org.medtroniclabs.uhis.db.entity.FollowUpCall
import org.medtroniclabs.uhis.db.local.FollowUpCallBulkInsertSql
import org.medtroniclabs.uhis.db.response.TeleSupportDashboardCountsRow

@Dao
interface FollowUpCallsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFollowUpCall(followUpCall: FollowUpCall)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFollowUpCalls(followUpCalls: List<FollowUpCall>)

    /**
     * Saves downloaded calls with chunked multi-row INSERT OR REPLACE statements
     * ([FollowUpCallBulkInsertSql]) instead of one insert per row.
     */
    @Transaction
    suspend fun insertDownloadedCalls(followUpCalls: List<FollowUpCall>) {
        FollowUpCallBulkInsertSql.buildChunkedQueries(followUpCalls).forEach { query -> executeFollowUpCallBulkInsert(query) }
    }

    @RawQuery
    suspend fun executeFollowUpCallBulkInsert(query: SupportSQLiteQuery): Int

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

    /**
     * Counts the logged-in user's calls for the dashboard's Tele Support tab.
     *
     * A call counts when [callerUserId] made it and its date, as a device-local calendar day, is in
     * the range. Each date bound is skipped when null. The SS / sub-village filter matches the
     * patient's sub-village: the member's, else the household's, else the follow-up's.
     *
     * Total L2C counts unique patients with an `enrollment` visit in the range (same SS / sub-village
     * rule, on the member's or household's sub-village) whose last call at or before that visit, by
     * any user, was by [callerUserId]. The call itself may be from any date.
     *
     * Feeds the dashboard's Tele Support cards; see `docs/dashboard_kpi_calculation.md` and update
     * it when this query changes.
     */
    @Query(
        """
        SELECT COUNT(c.id) AS totalCalls,
            SUM(CASE WHEN c.status = 'SUCCESSFUL' THEN 1 ELSE 0 END) AS successfulCalls,
            SUM(CASE WHEN c.status != 'SUCCESSFUL' THEN 1 ELSE 0 END) AS unsuccessfulCalls,
            AVG(CASE WHEN c.status = 'SUCCESSFUL' THEN COALESCE(c.duration, 0) END) AS avgSuccessfulCallMinutes,
            (
                SELECT COUNT(DISTINCT COALESCE(CAST(e.memberId AS TEXT), e.memberFhirId))
                FROM memberassessmenthistory AS e
                LEFT JOIN HouseholdMember AS ehm ON ehm.id = e.memberId
                LEFT JOIN Household AS ehh ON ehh.id = ehm.household_id
                WHERE LOWER(e.serviceProvided) = 'enrollment'
                  AND (:startDate IS NULL OR date(datetime(e.visitDate, 'localtime')) >= :startDate)
                  AND (:endDate IS NULL OR date(datetime(e.visitDate, 'localtime')) <= :endDate)
                  AND (
                      CASE
                          WHEN :subVillageIdsSize > 0
                          THEN COALESCE(ehm.sub_village_id, ehh.sub_village_id) IN (:subVillageIds)

                          WHEN :ssIdsSize > 0
                          THEN COALESCE(ehm.sub_village_id, ehh.sub_village_id) IN (
                              SELECT DISTINCT sslv.subVillageId
                              FROM ShasthyaShebikaLinkedVillageEntity AS sslv
                              WHERE sslv.shasthyaShebikaId IN (:ssIds)
                          )

                          ELSE 1
                      END
                  )
                  -- The last call to this patient at or before the enrolment, by anyone, is this user's.
                  AND (
                      SELECT lc.calledByUserId
                      FROM FollowUpCall AS lc
                      INNER JOIN FollowUp AS lf ON lf.id = lc.followUpId
                      INNER JOIN HouseholdMember AS lm ON lm.fhir_id = lf.memberId
                      WHERE (lm.id = e.memberId OR (NULLIF(e.memberFhirId, '') IS NOT NULL AND lm.fhir_id = e.memberFhirId))
                        AND datetime(lc.callDate) <= datetime(e.visitDate)
                      ORDER BY datetime(lc.callDate) DESC, lc.id DESC
                      LIMIT 1
                  ) = :callerUserId
            ) AS teleL2cCount
        FROM FollowUpCall AS c
        LEFT JOIN FollowUp AS f ON f.id = c.followUpId
        LEFT JOIN HouseholdMember AS hm ON hm.fhir_id = f.memberId
        LEFT JOIN Household AS hh ON hh.id = hm.household_id
        WHERE c.calledByUserId = :callerUserId
          AND (:startDate IS NULL OR date(datetime(c.callDate, 'localtime')) >= :startDate)
          AND (:endDate IS NULL OR date(datetime(c.callDate, 'localtime')) <= :endDate)
          AND (
              CASE
                  WHEN :subVillageIdsSize > 0
                  THEN COALESCE(hm.sub_village_id, hh.sub_village_id, f.villageId) IN (:subVillageIds)

                  WHEN :ssIdsSize > 0
                  THEN COALESCE(hm.sub_village_id, hh.sub_village_id, f.villageId) IN (
                      SELECT DISTINCT sslv.subVillageId
                      FROM ShasthyaShebikaLinkedVillageEntity AS sslv
                      WHERE sslv.shasthyaShebikaId IN (:ssIds)
                  )

                  ELSE 1
              END
          )
        """,
    )
    suspend fun getTeleSupportDashboardCounts(
        startDate: String?,
        endDate: String?,
        callerUserId: String,
        ssIds: List<Long>,
        ssIdsSize: Int,
        subVillageIds: List<Long>,
        subVillageIdsSize: Int,
    ): TeleSupportDashboardCountsRow
}
