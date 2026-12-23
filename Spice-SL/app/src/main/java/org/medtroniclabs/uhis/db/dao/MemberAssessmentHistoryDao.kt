package org.medtroniclabs.uhis.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Transaction
import androidx.sqlite.db.SupportSQLiteQuery
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.db.entity.EntitiesName.MEMBER_ASSESSMENT_HISTORY_ENTITY
import org.medtroniclabs.uhis.db.entity.MemberAssessmentHistoryEntity
import org.medtroniclabs.uhis.db.response.DashboardCountsRow
import org.medtroniclabs.uhis.db.response.MaternalDashboardCountsRow
import org.medtroniclabs.uhis.workflow.VisitRules

@Dao
interface MemberAssessmentHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemberAssessmentHistory(historyList: List<MemberAssessmentHistoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemberAssessmentHistory(history: MemberAssessmentHistoryEntity): Long

    /**
     * PROTOTYPE for UHIS-2678 - executes a hand-built multi-row `INSERT OR REPLACE ... VALUES
     * (...), (...), ...` statement (one query covers a whole chunk of rows), as built by
     * [org.medtroniclabs.uhis.db.local.MemberAssessmentHistoryBulkInsertSql]. This bypasses the
     * per-row bind/execute/reset loop the generated adapter above uses for the list overload, to
     * measure whether that loop (rather than index maintenance) is the dominant cost.
     */
    @RawQuery
    suspend fun insertOrReplaceBulk(query: SupportSQLiteQuery): Int

    /**
     * Sets only `nextFollowUpDate` on the row with [id]. Deliberately not a whole-entity `@Update`:
     * the caller holds the row as it was at submit, and writing all of it back would undo anything
     * the sync stamped on the row since, such as its encounterId or the server's copy of it.
     */
    @Query("UPDATE memberassessmenthistory SET nextFollowUpDate = :nextFollowUpDate WHERE id = :id")
    suspend fun updateAssessmentHistoryNextFollowUpDate(
        id: Long,
        nextFollowUpDate: String?,
    )

    /**
     * Sets only `referralFacilityType` on the row with [id]; see [updateAssessmentHistoryNextFollowUpDate]
     * for why this is not a whole-entity update.
     */
    @Query("UPDATE memberassessmenthistory SET referralFacilityType = :referralFacilityType WHERE id = :id")
    suspend fun updateAssessmentHistoryReferralFacilityType(
        id: Long,
        referralFacilityType: String?,
    )

    @Query(
        """
        SELECT * FROM memberassessmenthistory
        WHERE encounterId = :encounterId
        LIMIT 1
        """,
    )
    suspend fun getAssessmentHistoryByEncounterId(encounterId: String): MemberAssessmentHistoryEntity?

    /**
     * The row created at submit time for the local assessment [localAssessmentId], if it is still
     * there (a downloaded row that replaced it carries no local assessment id).
     */
    @Query("SELECT * FROM memberassessmenthistory WHERE localAssessmentId = :localAssessmentId LIMIT 1")
    suspend fun getAssessmentHistoryByLocalAssessmentId(localAssessmentId: Long): MemberAssessmentHistoryEntity?

    /**
     * Stamps the backend [encounterId] on the row with [id], leaving every other column as it is.
     */
    @Query("UPDATE memberassessmenthistory SET encounterId = :encounterId WHERE id = :id")
    suspend fun updateAssessmentHistoryEncounterId(
        id: Long,
        encounterId: String,
    )

    /**
     * Moves history rows from a duplicate member local id onto the row we keep before that
     * duplicate is deleted during status stamp recovery.
     */
    @Query("UPDATE memberassessmenthistory SET memberId = :toMemberId WHERE memberId = :fromMemberId")
    suspend fun remapMemberId(
        fromMemberId: Long,
        toMemberId: Long,
    ): Int

    @Delete
    suspend fun deleteAssessmentHistory(assessmentHistory: MemberAssessmentHistoryEntity)

    @Query(
        """
        SELECT * FROM memberassessmenthistory
        WHERE (memberFhirId = :memberFhirId OR memberId = :memberId)
            AND visitDate = :visitDate
            AND LOWER(serviceProvided) = LOWER(:serviceProvided)
        LIMIT 1
        """,
    )
    suspend fun getAssessmentHistory(
        memberFhirId: String?,
        memberId: Long?,
        visitDate: String?,
        serviceProvided: String?,
    ): MemberAssessmentHistoryEntity?

    /**
     * Batch form of [getAssessmentHistoryByEncounterId] for rows that carry an encounterId - keys
     * the result by encounterId itself in Kotlin rather than one query per incoming row (see
     * [getHouseholdMemberIdsByFhirIds][org.medtroniclabs.uhis.db.dao.MemberDAO.getHouseholdMemberIdsByFhirIds]
     * for why this matters on real hardware).
     */
    @Query("SELECT * FROM memberassessmenthistory WHERE encounterId IN (:encounterIds)")
    suspend fun getAssessmentHistoriesByEncounterIds(encounterIds: List<String>): List<MemberAssessmentHistoryEntity>

    /**
     * Batch form of [getAssessmentHistory]'s fallback match (no encounterId) - fetches every
     * candidate row for the given members in one query; the caller narrows to the exact
     * visitDate/serviceProvided match in memory, same precedence as the per-row version.
     */
    @Query("SELECT * FROM memberassessmenthistory WHERE memberFhirId IN (:memberFhirIds) OR memberId IN (:memberIds)")
    suspend fun getAssessmentHistoriesByMemberFhirIdsOrMemberIds(
        memberFhirIds: List<String>,
        memberIds: List<Long>,
    ): List<MemberAssessmentHistoryEntity>

    @Query("DELETE FROM memberassessmenthistory")
    suspend fun deleteMemberAssessmentHistory()

    @Query(
        """
        SELECT * FROM memberassessmenthistory
        WHERE memberId = :memberLocalId AND LOWER(serviceProvided) = :serviceTypeFor
        ORDER BY visitDate DESC, id DESC
        LIMIT 1
        """,
    )
    suspend fun getLatestMemberAssessmentHistoryByMemberLocalIdAndType(
        memberLocalId: Long,
        serviceTypeFor: String,
    ): MemberAssessmentHistoryEntity?

    /**
     * Latest row for [memberLocalId] across any of [serviceTypesFor] (case-insensitive) - used to
     * resolve the currently open pregnancy episode id at save time, independent of `PregnancyDetail`.
     */
    @Query(
        """
        SELECT * FROM memberassessmenthistory
        WHERE memberId = :memberLocalId AND LOWER(serviceProvided) IN (:serviceTypesFor)
        ORDER BY visitDate DESC, id DESC
        LIMIT 1
        """,
    )
    suspend fun getLatestMemberAssessmentHistoryByMemberLocalIdAndTypes(
        memberLocalId: Long,
        serviceTypesFor: List<String>,
    ): MemberAssessmentHistoryEntity?

    /**
     * Every row for any of [memberLocalIds] across any of [serviceTypesFor] (case-insensitive),
     * oldest first per member - the input [PregnancyDetailRebuilder][org.medtroniclabs.uhis.db.local.PregnancyDetailRebuilder]
     * folds over (grouped by `memberId`) to rebuild each member's `PregnancyDetail`/`ChildVisitDetail`
     * row(s). Takes a list even for a single member so a sync batch touching many members needs one
     * query total instead of one per member.
     */
    @Query(
        """
        SELECT * FROM memberassessmenthistory
        WHERE memberId IN (:memberLocalIds) AND LOWER(serviceProvided) IN (:serviceTypesFor)
        ORDER BY memberId ASC, visitDate ASC, id ASC
        """,
    )
    suspend fun getMemberAssessmentHistoryByMemberLocalIdsAndTypes(
        memberLocalIds: List<Long>,
        serviceTypesFor: List<String>,
    ): List<MemberAssessmentHistoryEntity>

    @Query(
        """
        SELECT * FROM memberassessmenthistory
        WHERE memberId = :memberLocalId AND LOWER(serviceProvided) = :serviceTypeFor
            AND date(datetime(visitDate, 'localtime')) = date('now', 'localtime')
        ORDER BY visitDate DESC
        """,
    )
    suspend fun getTodayServiceHistoryByMemberLocalIdAndType(
        memberLocalId: Long,
        serviceTypeFor: String,
    ): List<MemberAssessmentHistoryEntity>

    /**
     * Dashboard encounter counts with optional SS / sub-village filters.
     *
     * [useEncounterSsFilter] comes from the dashboard ViewModel via the request:
     * `1` = match encounter [MemberAssessmentHistoryEntity.shasthyaShebikaId] first; if missing,
     * fall back to selected SS villages vs member village (PO/FO).
     * `0` = village-based SS match only.
     *
     * Documented per card in `docs/dashboard_kpi_calculation.md`; update it when this query changes.
     */
    @Query(
        """
        SELECT
            SUM(CASE WHEN LOWER(h.serviceProvided) IN ('screened') THEN 1 ELSE 0 END) AS screened,
            SUM(CASE WHEN LOWER(h.serviceProvided) IN ('referred','referral') THEN 1 ELSE 0 END) AS referred,
            SUM(CASE WHEN LOWER(h.serviceProvided) IN ('registration','pwprofile') THEN 1 ELSE 0 END) AS registered,
            SUM(CASE WHEN LOWER(h.serviceProvided) IN ('assessment','generalassessment','followupassessment','anc','pncmother','pncchild','childvisit','tb') THEN 1 ELSE 0 END) AS assessed,
            SUM(CASE WHEN LOWER(h.serviceProvided) IN ('dispensed','pharmacydispense') THEN 1 ELSE 0 END) AS dispensed,
            SUM(CASE WHEN LOWER(h.serviceProvided) IN ('investigation','labinvestigation','labtest') THEN 1 ELSE 0 END) AS investigated,
            SUM(CASE WHEN LOWER(h.serviceProvided) IN ('lifestylereview','nutritionistlifestyle','lifestylecounselling') THEN 1 ELSE 0 END) AS nutritionistLifestyleCount,
            SUM(CASE WHEN LOWER(h.serviceProvided) IN ('psychologicalcounselling','psychologicalnotes') THEN 1 ELSE 0 END) AS psychologicalNotesCount,
            SUM(CASE WHEN LOWER(h.serviceProvided) IN ('family_planning','familyplanning') THEN 1 ELSE 0 END) AS familyPlanningCount,
            SUM(CASE WHEN LOWER(h.serviceProvided) IN ('pwprofile') THEN 1 ELSE 0 END) AS pregnantWomenRegistrationCount,
            SUM(CASE WHEN LOWER(h.serviceProvided) IN ('pregnancyoutcome') THEN 1 ELSE 0 END) AS pregnancyOutcomeCount,
            SUM(CASE WHEN LOWER(h.serviceProvided) IN ('anc') THEN 1 ELSE 0 END) AS ancCount,
            SUM(CASE WHEN LOWER(h.serviceProvided) IN ('childhood_visit') THEN 1 ELSE 0 END) AS childVisitCount,
            SUM(CASE WHEN LOWER(h.serviceProvided) IN ('tb') THEN 1 ELSE 0 END) AS tbAssessmentCount,
            SUM(CASE WHEN LOWER(h.serviceProvided) IN ('tbcontacttracing') THEN 1 ELSE 0 END) AS tbContactTracingCount,
            SUM(CASE WHEN LOWER(h.serviceProvided) IN ('eye_care') THEN 1 ELSE 0 END) AS eyeCareCount,
            SUM(CASE WHEN LOWER(h.serviceProvided) IN ('cataract') THEN 1 ELSE 0 END) AS cataractCount,
            SUM(CASE WHEN LOWER(h.serviceProvided) IN ('other_services') THEN 1 ELSE 0 END) AS otherServicesCount,
            0 AS householdRegisteredCount,
            0 AS pwIdentifiedFirst4MonthsWithAncCount,
            0 AS anc3PlusCount,
            SUM(
                CASE
                    WHEN LOWER(h.serviceProvided) IN ('anc')
                        AND h.customStatus IS NOT NULL
                        AND INSTR(h.customStatus, 'HIGH_RISK_PW') > 0
                    THEN 1
                    ELSE 0
                END
            ) AS highRiskPregnantWomenCount,
            SUM(
                CASE
                    WHEN LOWER(h.serviceProvided) = 'ncd' THEN 1
                    WHEN LOWER(h.serviceProvided) = 'cataract'
                        AND h.customStatus IS NOT NULL
                        AND INSTR(h.customStatus, 'NCD_SERVICE_IN_CATARACT_CAMP') > 0
                    THEN 1
                    ELSE 0
                END
            ) AS totalNcdServicesCount,
            SUM(
                CASE
                    -- NCD-360 only: skipped (and its EXISTS not run) for Non-NCD 360 facilities
                    WHEN :includeNcd360Kpis = 1
                    AND LOWER(h.serviceProvided) = 'ncd'
                    AND NOT EXISTS (
                        SELECT 1 FROM memberassessmenthistory p
                        WHERE p.memberId = h.memberId
                        AND LOWER(p.serviceProvided) = 'ncd'
                        AND (
                            p.visitDate < h.visitDate
                            OR (
                                p.visitDate = h.visitDate
                                AND p.id < h.id
                            )
                        )
                    )
                    THEN 1
                    ELSE 0
                END
            ) AS ncdScreeningFirstServiceCount,
            SUM(
                CASE
                    -- NCD-360 only: skipped (and its EXISTS not run) for Non-NCD 360 facilities
                    WHEN :includeNcd360Kpis = 1
                    AND LOWER(h.serviceProvided) = 'ncd'
                    AND EXISTS (
                        SELECT 1 FROM memberassessmenthistory p
                        WHERE p.memberId = h.memberId
                        AND LOWER(p.serviceProvided) = 'ncd'
                        AND (
                            p.visitDate < h.visitDate
                            OR (
                                p.visitDate = h.visitDate
                                AND p.id < h.id
                            )
                        )
                    )
                    THEN 1
                    ELSE 0
                END
            ) AS ncdFollowUpAssessmentCount,
            SUM(
                CASE
                    WHEN h.referralStatus IS NOT NULL
                    AND (
                        h.referralStatus = 'Referred'
                        OR h.referralStatus LIKE 'Referred To%'
                    )
                    AND (
                        LOWER(h.serviceProvided) = 'ncd'
                        OR (
                            LOWER(h.serviceProvided) = 'cataract'
                            AND h.customStatus IS NOT NULL
                            AND INSTR(h.customStatus, 'NCD_SERVICE_IN_CATARACT_CAMP') > 0
                        )
                    )
                    AND (h.memberId IS NOT NULL OR NULLIF(h.memberFhirId, '') IS NOT NULL)
                    AND NOT EXISTS (
                        SELECT 1 FROM memberassessmenthistory AS previous
                        WHERE (
                            (h.memberId IS NOT NULL AND previous.memberId = h.memberId)
                            OR (
                                NULLIF(h.memberFhirId, '') IS NOT NULL
                                AND previous.memberFhirId = h.memberFhirId
                            )
                        )
                        AND (
                            previous.referralStatus = 'Referred'
                            OR previous.referralStatus LIKE 'Referred To%'
                        )
                        AND (
                            LOWER(previous.serviceProvided) = 'ncd'
                            OR (
                                LOWER(previous.serviceProvided) = 'cataract'
                                AND previous.customStatus IS NOT NULL
                                AND INSTR(previous.customStatus, 'NCD_SERVICE_IN_CATARACT_CAMP') > 0
                            )
                        )
                        AND (
                            previous.visitDate < h.visitDate
                            OR (previous.visitDate = h.visitDate AND previous.id < h.id)
                        )
                    )
                    THEN 1
                    ELSE 0
                END
            ) AS ncdFollowUpReferralCount,
            SUM(
                CASE
                    WHEN h.customStatus IS NOT NULL AND INSTR(h.customStatus, 'GLASSES_SOLD') > 0
                    THEN 1
                    ELSE 0
                END
            ) AS glassesSoldCustomStatusCount,
            SUM(
                CASE
                    WHEN LOWER(h.serviceProvided) = 'ncd'
                    AND (
                        -- New visits: explicit marker set whenever the eye section was answered
                        INSTR(COALESCE(h.customStatus, ''), '"EYE_CARE_PROVIDED"') > 0
                        OR (
                            -- Legacy visits only (saved before the markers existed): no marker of either kind.
                            -- This branch encodes the NCD eye-section gate AS IT WAS then (member >= 35 on the
                            -- visit date, visit not by a CHCP; the section was mandatory when shown). Do NOT
                            -- update it when the gate changes later: new visits are counted by marker.
                            INSTR(COALESCE(h.customStatus, ''), '"EYE_CARE_PROVIDED"') = 0
                            AND INSTR(COALESCE(h.customStatus, ''), '"EYE_CARE_NOT_PROVIDED"') = 0
                            AND (
                                INSTR(COALESCE(h.customStatus, ''), 'CATARACTS') > 0
                                OR INSTR(COALESCE(h.customStatus, ''), 'LECRIMAL_TEAR_DUCT_PROBLEM') > 0
                                OR INSTR(COALESCE(h.customStatus, ''), 'PTERYGIUM') > 0
                                OR INSTR(COALESCE(h.customStatus, ''), 'GLAUCOMA') > 0
                                OR INSTR(COALESCE(h.customStatus, ''), 'MYOPIA') > 0
                                OR INSTR(COALESCE(h.customStatus, ''), 'PRESBYOPIA') > 0
                                OR INSTR(COALESCE(h.customStatus, ''), 'OTHER_EYE_PROBLEM') > 0
                                OR (
                                    NULLIF(hm.date_of_birth, '') IS NOT NULL
                                    AND date(substr(hm.date_of_birth, 1, 10), '+35 years')
                                        <= date(datetime(h.visitDate, 'localtime'))
                                    -- Blank role means the visit was by an SK
                                    AND NOT (
                                        UPPER(COALESCE(h.serviceProvidedByRole, '')) = 'CHCP'
                                        OR INSTR(UPPER(COALESCE(h.serviceProvidedByRole, '')), 'COMMUNITY HEALTH CARE PROVIDER') > 0
                                        OR INSTR(UPPER(COALESCE(h.serviceProvidedByRole, '')), 'COMMUNITY_HEALTH_CARE_PROVIDER') > 0
                                    )
                                )
                            )
                        )
                    )
                    THEN 1
                    ELSE 0
                END
            ) AS ncdEyeScreeningCount,
            -- Eye test outcome = Presbyopia, split by the service it was recorded in
            SUM(
                CASE
                    WHEN LOWER(h.serviceProvided) = 'ncd'
                    AND h.customStatus IS NOT NULL AND INSTR(h.customStatus, 'PRESBYOPIA') > 0
                    THEN 1
                    ELSE 0
                END
            ) AS presbyopiaNcdCount,
            SUM(
                CASE
                    WHEN LOWER(h.serviceProvided) = 'eye_care'
                    AND h.customStatus IS NOT NULL AND INSTR(h.customStatus, 'PRESBYOPIA') > 0
                    THEN 1
                    ELSE 0
                END
            ) AS presbyopiaEyeCareCount,
            SUM(
                CASE
                    WHEN LOWER(h.serviceProvided) = 'cataract'
                    AND h.customStatus IS NOT NULL AND INSTR(h.customStatus, 'PRESBYOPIA') > 0
                    THEN 1
                    ELSE 0
                END
            ) AS presbyopiaCataractCount,
            -- Eye disease type = Cataracts, recorded in Cataract Screening
            SUM(
                CASE
                    WHEN LOWER(h.serviceProvided) = 'cataract'
                    AND h.customStatus IS NOT NULL AND INSTR(h.customStatus, 'CATARACTS') > 0
                    THEN 1
                    ELSE 0
                END
            ) AS cataractIdentifiedCount,
            SUM(
                CASE
                    WHEN LOWER(h.serviceProvided) = 'cataract'
                    AND h.customStatus IS NOT NULL
                    AND INSTR(h.customStatus, 'NCD_SERVICE_IN_CATARACT_CAMP') > 0
                    THEN 1
                    ELSE 0
                END
            ) AS ncdServicesInCataractCampCount,
            SUM(
                CASE
                    WHEN LOWER(h.serviceProvided) = 'cataract'
                    AND h.customStatus IS NOT NULL
                    AND INSTR(h.customStatus, 'REFERRED_FOR_OPERATION') > 0
                    THEN 1
                    ELSE 0
                END
            ) AS patientsReferredForOperationCount,
            -- NCD-360 only: sub-select is not run for Non-NCD 360 facilities
            CASE WHEN :includeNcd360Kpis = 1 THEN (
                SELECT COUNT(DISTINCT COALESCE(CAST(e.memberId AS TEXT), e.memberFhirId))
                FROM memberassessmenthistory AS e
                LEFT JOIN householdmember AS ehm ON ehm.id = e.memberId
                LEFT JOIN household AS ehh ON ehh.id = ehm.household_id
                WHERE LOWER(e.serviceProvided) = 'enrollment'
                  AND (:startDate IS NULL OR date(datetime(e.visitDate, 'localtime')) >= :startDate)
                  AND (:endDate IS NULL OR date(datetime(e.visitDate, 'localtime')) <= :endDate)
                  AND (
                      CASE
                          WHEN :subVillageIdsSize > 0
                          THEN COALESCE(ehm.sub_village_id, ehh.sub_village_id) IN (:subVillageIds)

                          -- PO/FO: encounter SS first; village match only if encounter SS is missing
                          WHEN :ssIdsSize > 0 AND :useEncounterSsFilter = 1
                          THEN (
                              (
                                  NULLIF(e.shasthyaShebikaId, '') IS NOT NULL
                                  AND CAST(e.shasthyaShebikaId AS INTEGER) IN (:ssIds)
                              )
                              OR
                              (
                                  NULLIF(e.shasthyaShebikaId, '') IS NULL
                                  AND COALESCE(ehm.sub_village_id, ehh.sub_village_id) IN (
                                      SELECT DISTINCT sslv.subVillageId
                                      FROM ShasthyaShebikaLinkedVillageEntity AS sslv
                                      WHERE sslv.shasthyaShebikaId IN (:ssIds)
                                  )
                              )
                          )

                          -- Other roles: village-based SS filter
                          WHEN :ssIdsSize > 0
                          THEN COALESCE(ehm.sub_village_id, ehh.sub_village_id) IN (
                              SELECT DISTINCT sslv.subVillageId
                              FROM ShasthyaShebikaLinkedVillageEntity AS sslv
                              WHERE sslv.shasthyaShebikaId IN (:ssIds)
                          )

                          ELSE 1
                      END
                  )
                  AND EXISTS (
                      SELECT 1 FROM memberassessmenthistory AS n
                      WHERE (
                            (e.memberId IS NOT NULL AND n.memberId = e.memberId)
                            OR (
                                e.memberFhirId IS NOT NULL AND e.memberFhirId != ''
                                AND n.memberFhirId = e.memberFhirId
                            )
                        )
                        AND (
                            LOWER(n.serviceProvided) = 'ncd'
                            OR (
                                LOWER(n.serviceProvided) = 'cataract'
                                AND n.customStatus IS NOT NULL
                                AND INSTR(n.customStatus, 'NCD_SERVICE_IN_CATARACT_CAMP') > 0
                            )
                        )
                        AND n.visitDate <= e.visitDate
                        AND n.practitionerId IS :userId
                        AND NOT EXISTS (
                            SELECT 1 FROM memberassessmenthistory AS n2
                            WHERE (
                                (e.memberId IS NOT NULL AND n2.memberId = e.memberId)
                                OR (
                                    e.memberFhirId IS NOT NULL AND e.memberFhirId != ''
                                    AND n2.memberFhirId = e.memberFhirId
                                )
                              )
                              AND (
                                  LOWER(n2.serviceProvided) = 'ncd'
                                  OR (
                                      LOWER(n2.serviceProvided) = 'cataract'
                                      AND n2.customStatus IS NOT NULL
                                      AND INSTR(n2.customStatus, 'NCD_SERVICE_IN_CATARACT_CAMP') > 0
                                  )
                              )
                              AND n2.visitDate <= e.visitDate
                              AND (
                                  n2.visitDate > n.visitDate
                                  OR (
                                      n2.visitDate = n.visitDate
                                      AND n2.id > n.id
                                  )
                              )
                        )
                  )
            ) ELSE 0 END AS linkedToCareCount,
            0 AS memberRegisteredCount,
            0 AS pncWithin72HoursCount,
            0 AS pncAfter72HoursCount
        FROM memberassessmenthistory AS h
        LEFT JOIN householdmember AS hm ON hm.id = h.memberId
        LEFT JOIN household AS hh ON hh.id = hm.household_id
        WHERE (:startDate IS NULL OR date(datetime(h.visitDate, 'localtime')) >= :startDate)
        AND (:endDate IS NULL OR date(datetime(h.visitDate, 'localtime')) <= :endDate)
        AND (
            CASE
                WHEN :subVillageIdsSize > 0
                THEN COALESCE(hm.sub_village_id, hh.sub_village_id) IN (:subVillageIds)

                -- PO/FO: encounter SS first; village match only if encounter SS is missing
                WHEN :ssIdsSize > 0 AND :useEncounterSsFilter = 1
                THEN (
                    (
                        NULLIF(h.shasthyaShebikaId, '') IS NOT NULL
                        AND CAST(h.shasthyaShebikaId AS INTEGER) IN (:ssIds)
                    )
                    OR
                    (
                        NULLIF(h.shasthyaShebikaId, '') IS NULL
                        AND COALESCE(hm.sub_village_id, hh.sub_village_id) IN (
                            SELECT DISTINCT sslv.subVillageId
                            FROM ShasthyaShebikaLinkedVillageEntity AS sslv
                            WHERE sslv.shasthyaShebikaId IN (:ssIds)
                        )
                    )
                )

                -- Other roles: village-based SS filter
                WHEN :ssIdsSize > 0
                THEN COALESCE(hm.sub_village_id, hh.sub_village_id) IN (
                    SELECT DISTINCT sslv.subVillageId
                    FROM ShasthyaShebikaLinkedVillageEntity AS sslv
                    WHERE sslv.shasthyaShebikaId IN (:ssIds)
                )

                ELSE 1
            END
        )
        AND (practitionerId IS NULL OR practitionerId IS :userId)
        """,
    )
    suspend fun getDashboardCounts(
        startDate: String?,
        endDate: String?,
        ssIds: List<Long>,
        ssIdsSize: Int,
        subVillageIds: List<Long>,
        subVillageIdsSize: Int,
        useEncounterSsFilter: Int,
        includeNcd360Kpis: Int = 1,
        userId: String = SecuredPreference.getUserFhirId(),
    ): DashboardCountsRow?

    /**
     * Maternal KPI counts for the in-app dashboard.
     *
     * A pregnancy is included in the first-trimester registration count when it was
     * registered on or after LMP and no more than 90 days later, and the woman has
     * at least one ANC visit. SS, sub-village, period, and practitioner filters still
     * apply to that ANC visit. Village-based SS filtering is kept; encounter-SS mode
     * is not applied here.
     *
     * PNC within 72 hours and PNC after 72 hours each count individual PNC visits,
     * not unique beneficiaries. Together they equal every PNC visit that passes the
     * period, practitioner, and village filters.
     *
     * A visit is within 72 hours when its local calendar day is the delivery day or
     * one of the next 3 days. The local day is
     * `date(datetime(substr(value, 1, 19), 'localtime'))`, the same conversion the
     * period filter uses, so the phone timezone (Bangladesh, UTC+6, for an SK)
     * decides the day. Delivery is the `dateOfDelivery` on the latest
     * pregnancy-outcome visit for the PNC visit's own episode, when that local day
     * is on or before the visit day. Otherwise it is the latest such outcome for
     * the member whose delivery day is on or before the visit day. A visit with no
     * usable delivery, or a visit more than 3 local days after delivery, counts as
     * after 72 hours.
     *
     * The pregnancy behind the first-trimester count is the member's latest mother-side
     * episode, the one with the latest visit. Its last menstrual period and estimated
     * delivery date come from that episode's first pregnant-women profile visit, and
     * its delivery date from its latest pregnancy-outcome visit. Episodes are the
     * `pregnancyEpisodeId` stamped on those assessment rows.
     *
     * Documented per card in `docs/dashboard_kpi_calculation.md`; update it when this query changes.
     */
    @Query(
        """
        WITH filtered_members AS (
            SELECT
                hm.id AS memberId,
                hm.fhir_id AS memberFhirId,
                COALESCE(hm.shasthya_shebika_id, hh.shasthya_shebika_id) AS ssId,
                COALESCE(hm.sub_village_id, hh.sub_village_id) AS subVillageId
            FROM HouseholdMember AS hm
            LEFT JOIN Household AS hh ON hh.id = hm.household_id
        ),
        episode_visits AS (
            SELECT
                COALESCE(h.memberId, fm.memberId) AS memberId,
                json_extract(h.observations, '$.pregnancyEpisodeId') AS pregnancyEpisodeId,
                h.visitDate AS visitDate,
                h.id AS historyId,
                LOWER(h.serviceProvided) AS serviceProvided,
                json_extract(h.observations, '$.lastMenstrualPeriod') AS lastMenstrualPeriod,
                json_extract(h.observations, '$.estimatedDeliveryDate') AS estimatedDeliveryDate,
                json_extract(h.observations, '$.dateOfDelivery') AS dateOfDelivery
            FROM MemberAssessmentHistory AS h
            INNER JOIN filtered_members AS fm
                ON fm.memberId = h.memberId
                OR (
                    h.memberId IS NULL
                    AND NULLIF(TRIM(h.memberFhirId), '') IS NOT NULL
                    AND fm.memberFhirId = h.memberFhirId
                )
            WHERE NULLIF(TRIM(json_extract(h.observations, '$.pregnancyEpisodeId')), '') IS NOT NULL
              AND LOWER(h.serviceProvided) IN ('pwprofile', 'anc', 'pnc_mother', 'pncmother', 'pregnancyoutcome')
        ),
        episode_profile AS (
            SELECT memberId, pregnancyEpisodeId, lastMenstrualPeriod, estimatedDeliveryDate
            FROM (
                SELECT
                    memberId,
                    pregnancyEpisodeId,
                    lastMenstrualPeriod,
                    estimatedDeliveryDate,
                    ROW_NUMBER() OVER (
                        PARTITION BY memberId, pregnancyEpisodeId
                        ORDER BY visitDate ASC, historyId ASC
                    ) AS rn
                FROM episode_visits
                WHERE serviceProvided = 'pwprofile'
            ) AS ranked_profile
            WHERE rn = 1
        ),
        episode_outcome AS (
            SELECT memberId, pregnancyEpisodeId, dateOfDelivery
            FROM (
                SELECT
                    memberId,
                    pregnancyEpisodeId,
                    dateOfDelivery,
                    ROW_NUMBER() OVER (
                        PARTITION BY memberId, pregnancyEpisodeId
                        ORDER BY visitDate DESC, historyId DESC
                    ) AS rn
                FROM episode_visits
                WHERE serviceProvided = 'pregnancyoutcome'
            ) AS ranked_outcome
            WHERE rn = 1
        ),
        latest_pregnancy AS (
            SELECT
                episode.memberId AS householdMemberLocalId,
                episode.pregnancyEpisodeId AS pregnancyEpisodeId,
                profile.lastMenstrualPeriod AS lastMenstrualPeriod,
                profile.estimatedDeliveryDate AS estimatedDeliveryDate,
                outcome.dateOfDelivery AS dateOfDelivery
            FROM (
                SELECT memberId, pregnancyEpisodeId
                FROM (
                    SELECT
                        memberId,
                        pregnancyEpisodeId,
                        ROW_NUMBER() OVER (
                            PARTITION BY memberId
                            ORDER BY endAt DESC, latestHistoryId DESC
                        ) AS rn
                    FROM (
                        SELECT
                            memberId,
                            pregnancyEpisodeId,
                            MAX(visitDate) AS endAt,
                            MAX(historyId) AS latestHistoryId
                        FROM episode_visits
                        GROUP BY memberId, pregnancyEpisodeId
                    ) AS episode_end
                ) AS ranked_episode
                WHERE rn = 1
            ) AS episode
            LEFT JOIN episode_profile AS profile
                ON profile.memberId = episode.memberId
               AND profile.pregnancyEpisodeId = episode.pregnancyEpisodeId
            LEFT JOIN episode_outcome AS outcome
                ON outcome.memberId = episode.memberId
               AND outcome.pregnancyEpisodeId = episode.pregnancyEpisodeId
        ),
        pnc_visit_base AS (
            SELECT
                h.visitDate AS visitDate,
                COALESCE(h.memberId, fm.memberId) AS memberId,
                json_extract(h.observations, '$.pregnancyEpisodeId') AS pregnancyEpisodeId
            FROM MemberAssessmentHistory AS h
            INNER JOIN filtered_members AS fm
                ON fm.memberId = h.memberId
                OR (
                    h.memberId IS NULL
                    AND NULLIF(TRIM(h.memberFhirId), '') IS NOT NULL
                    AND fm.memberFhirId = h.memberFhirId
                )
            WHERE LOWER(h.serviceProvided) IN ('pnc_mother', 'pncmother')
              AND NULLIF(TRIM(h.visitDate), '') IS NOT NULL
              AND (h.practitionerId IS NULL OR h.practitionerId IS :userId)
              AND (:startDate IS NULL OR date(datetime(substr(h.visitDate, 1, 19), 'localtime')) >= :startDate)
              AND (:endDate IS NULL OR date(datetime(substr(h.visitDate, 1, 19), 'localtime')) <= :endDate)
              AND (
                  CASE
                      WHEN :subVillageIdsSize > 0
                          THEN fm.subVillageId IN (:subVillageIds)
                      WHEN :ssIdsSize > 0
                          THEN fm.subVillageId IN (
                              SELECT DISTINCT sslv.subVillageId
                              FROM ShasthyaShebikaLinkedVillageEntity AS sslv
                              WHERE sslv.shasthyaShebikaId IN (:ssIds)
                          )
                      ELSE 1
                  END
              )
        ),
        pnc_visits AS (
            SELECT
                pnc.visitDay AS visitDay,
                date(datetime(substr(COALESCE(
                    (
                        SELECT outcome.dateOfDelivery
                        FROM episode_outcome AS outcome
                        WHERE outcome.memberId = pnc.memberId
                          AND outcome.pregnancyEpisodeId = pnc.pregnancyEpisodeId
                          AND NULLIF(TRIM(outcome.dateOfDelivery), '') IS NOT NULL
                          AND date(datetime(substr(outcome.dateOfDelivery, 1, 19), 'localtime'))
                              <= pnc.visitDay
                        LIMIT 1
                    ),
                    (
                        SELECT outcome.dateOfDelivery
                        FROM episode_outcome AS outcome
                        WHERE outcome.memberId = pnc.memberId
                          AND NULLIF(TRIM(outcome.dateOfDelivery), '') IS NOT NULL
                          AND date(datetime(substr(outcome.dateOfDelivery, 1, 19), 'localtime'))
                              <= pnc.visitDay
                        ORDER BY outcome.dateOfDelivery DESC
                        LIMIT 1
                    )
                ), 1, 19), 'localtime')) AS deliveryDay
            FROM (
                SELECT
                    memberId,
                    pregnancyEpisodeId,
                    date(datetime(substr(visitDate, 1, 19), 'localtime')) AS visitDay
                FROM pnc_visit_base
            ) AS pnc
        )
        SELECT
            COALESCE(
                (
                    SELECT SUM(
                        CASE
                            WHEN EXISTS (
                                SELECT 1
                                FROM MemberAssessmentHistory AS h
                                WHERE h.memberId = lp.householdMemberLocalId
                                  AND LOWER(h.serviceProvided) = 'anc'
                                  AND (:startDate IS NULL OR date(datetime(h.visitDate, 'localtime')) >= :startDate)
                                  AND (:endDate IS NULL OR date(datetime(h.visitDate, 'localtime')) <= :endDate)
                                  AND (h.practitionerId IS NULL OR h.practitionerId IS :userId)
                            )
                            AND EXISTS (
                                SELECT 1
                                FROM MemberAssessmentHistory AS reg
                                WHERE reg.memberId = lp.householdMemberLocalId
                                  AND LOWER(reg.serviceProvided) = 'pwprofile'
                                  AND json_extract(reg.observations, '$.pregnancyEpisodeId') = lp.pregnancyEpisodeId
                                  AND date(datetime(reg.visitDate, 'localtime')) >= substr(lp.lastMenstrualPeriod, 1, 10)
                                  AND date(datetime(reg.visitDate, 'localtime')) <= date(substr(lp.lastMenstrualPeriod, 1, 10), '+90 days')
                            )
                            THEN 1 ELSE 0
                        END
                    )
                    FROM latest_pregnancy AS lp
                    INNER JOIN filtered_members AS fm ON fm.memberId = lp.householdMemberLocalId
                    WHERE (lp.dateOfDelivery IS NULL OR lp.dateOfDelivery = '')
                    AND (lp.lastMenstrualPeriod IS NOT NULL AND lp.lastMenstrualPeriod != '')
                    AND (lp.estimatedDeliveryDate IS NULL OR substr(lp.estimatedDeliveryDate, 1, 10) > date('now', :overdueGraceModifier))
                    AND (
                        CASE
                            WHEN :subVillageIdsSize > 0
                            THEN fm.subVillageId IN (:subVillageIds)

                            WHEN :ssIdsSize > 0
                            THEN fm.subVillageId IN (
                                SELECT DISTINCT sslv.subVillageId
                                FROM ShasthyaShebikaLinkedVillageEntity AS sslv
                                WHERE sslv.shasthyaShebikaId IN (:ssIds)
                            )

                            ELSE 1
                        END
                    )
                ),
                0
            ) AS pwIdentifiedFirst4MonthsWithAncCount,
            COALESCE(
                (
                    SELECT COUNT(DISTINCT h.memberFhirId)
                    FROM MemberAssessmentHistory AS h
                    INNER JOIN filtered_members AS fm ON fm.memberFhirId = h.memberFhirId
                    WHERE LOWER(h.serviceProvided) = 'anc'
                      AND h.memberFhirId IS NOT NULL
                      AND h.memberFhirId != ''
                      AND (h.practitionerId IS NULL OR h.practitionerId IS :userId)
                      AND CAST(json_extract(h.observations, '$.ancVisitNumber') AS INTEGER) = 3
                      AND (:startDate IS NULL OR date(datetime(h.visitDate, 'localtime')) >= :startDate)
                      AND (:endDate   IS NULL OR date(datetime(h.visitDate, 'localtime')) <= :endDate)
                      AND (
                          CASE
                              WHEN :subVillageIdsSize > 0
                                  THEN fm.subVillageId IN (:subVillageIds)
                              WHEN :ssIdsSize > 0
                                  THEN fm.subVillageId IN (
                                      SELECT DISTINCT sslv.subVillageId
                                      FROM ShasthyaShebikaLinkedVillageEntity AS sslv
                                      WHERE sslv.shasthyaShebikaId IN (:ssIds)
                                  )
                              ELSE 1
                          END
                      )
                ),
                0
            ) AS anc3PlusCount,
            0 AS highRiskPregnantWomenCount,
            COALESCE(
                (
                    SELECT SUM(
                        CASE
                            WHEN deliveryDay IS NOT NULL
                                AND visitDay BETWEEN deliveryDay AND date(deliveryDay, '+3 days')
                            THEN 1
                            ELSE 0
                        END
                    )
                    FROM pnc_visits
                ),
                0
            ) AS pncWithin72HoursCount,
            COALESCE(
                (
                    SELECT SUM(
                        CASE
                            WHEN deliveryDay IS NULL
                                OR visitDay IS NULL
                                OR visitDay < deliveryDay
                                OR visitDay > date(deliveryDay, '+3 days')
                            THEN 1
                            ELSE 0
                        END
                    )
                    FROM pnc_visits
                ),
                0
            ) AS pncAfter72HoursCount
        """,
    )
    suspend fun getMaternalDashboardCounts(
        startDate: String?,
        endDate: String?,
        ssIds: List<Long>,
        ssIdsSize: Int,
        subVillageIds: List<Long>,
        subVillageIdsSize: Int,
        userId: String = SecuredPreference.getUserFhirId(),
        overdueGraceModifier: String = "-${VisitRules.overdueGraceDays} days",
    ): MaternalDashboardCountsRow?

    /**
     * Method updates and sets visit date as visit date - [noOfDays] for given member [memberId]
     */
    @Query(
        """
            UPDATE memberassessmenthistory
                SET visitDate = strftime(
                    '%Y-%m-%dT%H:%M:%S+00:00',
                    datetime(
                        visitDate,
                        :noOfDays || ' day'
                    )
                )
            WHERE memberId = :memberId
        """,
    )
    suspend fun mutateDateByDays(
        memberId: Long,
        noOfDays: Int,
    )

    /**
     * This will return a recent service which occurred after a particular recent service
     */
    @Query(
        """
            SELECT * FROM memberassessmenthistory
                WHERE memberId = :memberId
                AND serviceProvided = :serviceB
                AND visitDate > (
                    SELECT MAX(visitDate)
                    FROM memberassessmenthistory
                    WHERE memberId = :memberId
                    AND serviceProvided = :serviceA
                )
                ORDER BY visitDate DESC
                LIMIT 1
        """,
    )
    suspend fun getLatestMemberServiceBAfterServiceA(
        memberId: Long,
        serviceA: String,
        serviceB: String,
    ): MemberAssessmentHistoryEntity?

    @Query(
        """
            SELECT CAST(memberFhirId AS INTEGER) FROM memberassessmenthistory
            WHERE memberFhirId IS NOT NULL AND memberFhirId !=''
            AND (LOWER(serviceProvided) = 'ncd'
                            OR (
                                LOWER(serviceProvided) = 'cataract'
                                AND customStatus IS NOT NULL
                                AND INSTR(customStatus, 'NCD_SERVICE_IN_CATARACT_CAMP') > 0
                            ))
        """,
    )
    suspend fun getMembersFromAssessmentHistoryWhoReceivedNCD(): List<Long>
}
