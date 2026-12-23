package org.medtroniclabs.uhis.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.db.entity.ASSESSMENT_COLUMN_SHASTHYA_SHEBIKA_ID
import org.medtroniclabs.uhis.db.entity.COLUMN_TXN_ID
import org.medtroniclabs.uhis.db.entity.EntitiesName.ASSESSMENT
import org.medtroniclabs.uhis.db.entity.EntitiesName.CHILD_VISIT_DETAIL
import org.medtroniclabs.uhis.db.entity.EntitiesName.CLINICAL_WORKFLOW_ENTITY
import org.medtroniclabs.uhis.db.entity.EntitiesName.FOLLOW_UP
import org.medtroniclabs.uhis.db.entity.EntitiesName.FOLLOW_UP_CALL
import org.medtroniclabs.uhis.db.entity.EntitiesName.FORM_ENTITY
import org.medtroniclabs.uhis.db.entity.EntitiesName.HOUSEHOLD
import org.medtroniclabs.uhis.db.entity.EntitiesName.HOUSEHOLD_MEMBER
import org.medtroniclabs.uhis.db.entity.EntitiesName.MEMBER_ASSESSMENT_HISTORY_ENTITY
import org.medtroniclabs.uhis.db.entity.EntitiesName.PREGNANCY_DETAIL
import org.medtroniclabs.uhis.db.entity.FU_COLUMN_REFERRAL_FACILITY_TYPE
import org.medtroniclabs.uhis.db.entity.HH_COLUMN_MONTHLY_INCOME_RANGE
import org.medtroniclabs.uhis.db.entity.INDEX_FOLLOW_UP_CALL_FOLLOW_UP_DATE
import org.medtroniclabs.uhis.db.entity.INDEX_MAH_MEMBER_SERVICE_VISIT
import org.medtroniclabs.uhis.db.entity.INDEX_MAH_MEMBER_VISIT
import org.medtroniclabs.uhis.db.entity.INDEX_MAH_PRACTITIONER_ID
import org.medtroniclabs.uhis.db.entity.MAH_COLUMN_LOCAL_ASSESSMENT_ID
import org.medtroniclabs.uhis.db.entity.MAH_COLUMN_PRACTITIONER_ID
import org.medtroniclabs.uhis.db.entity.MAH_COLUMN_REFERRAL_FACILITY_TYPE
import org.medtroniclabs.uhis.db.entity.MAH_COLUMN_SHASTHYA_SHEBIKA_ID
import java.util.UUID

object SpiceDatabaseMigration {
    /**
     * We had added a fix for created at and updated at timestamp update
     * which requires users to fetch all the records from server.
     * To achieve that, we are a adding dummy migration for clearing last sync time
     */
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            SecuredPreference.remove(SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED)
        }
    }

    /**
     * Database migration from version 5 to 6.
     *
     * Clears [SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED] so assessment history is
     * refetched from the server with the new schema.
     *
     * [FOLLOW_UP_CALL]:
     * - Drop patientStatus, reason, and duration (duration is re-added as REAL).
     * - Add callType, isWillingToVisitUHC, visitRejectReason, otherVisitRejectReason,
     *   unSuccessfulCallReason.
     * - Add wrongNumber, calledByUserId, calledByUserFullName, calledByUserRole.
     *
     * [MEMBER_ASSESSMENT_HISTORY_ENTITY]:
     * - Add [MAH_COLUMN_PRACTITIONER_ID], serviceProvidedByName, serviceProvidedByRole,
     *   observations, [MAH_COLUMN_REFERRAL_FACILITY_TYPE].
     * - Add indexes on practitionerId, memberFhirId, (memberId, visitDate), and
     *   (memberId, serviceProvided, visitDate).
     *
     * [FOLLOW_UP]: add [FU_COLUMN_REFERRAL_FACILITY_TYPE].
     *
     * [HOUSEHOLD_MEMBER]: add created_by_role_name — tracks which role registered the member;
     * used to scope SK external-member lists.
     *
     * [HOUSEHOLD]: add [HH_COLUMN_MONTHLY_INCOME_RANGE].
     *
     * [PREGNANCY_DETAIL]: add index on (householdMemberLocalId, endAt).
     */
    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Clear last synced time, so that the assessment history will get refetched with latest data
            SecuredPreference.remove(SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED)

            db.execSQL("ALTER TABLE $FOLLOW_UP_CALL DROP COLUMN patientStatus;")
            db.execSQL("ALTER TABLE $FOLLOW_UP_CALL DROP COLUMN reason;")
            db.execSQL("ALTER TABLE $FOLLOW_UP_CALL DROP COLUMN duration;")

            db.execSQL("ALTER TABLE $FOLLOW_UP_CALL ADD COLUMN duration REAL;")
            db.execSQL("ALTER TABLE $FOLLOW_UP_CALL ADD COLUMN callType TEXT;")
            db.execSQL("ALTER TABLE $FOLLOW_UP_CALL ADD COLUMN isWillingToVisitUHC INTEGER;")
            db.execSQL("ALTER TABLE $FOLLOW_UP_CALL ADD COLUMN visitRejectReason TEXT;")
            db.execSQL("ALTER TABLE $FOLLOW_UP_CALL ADD COLUMN otherVisitRejectReason TEXT;")
            db.execSQL("ALTER TABLE $FOLLOW_UP_CALL ADD COLUMN unSuccessfulCallReason TEXT;")

            db.execSQL("ALTER TABLE $FOLLOW_UP_CALL ADD COLUMN wrongNumber INTEGER NOT NULL;")
            db.execSQL("ALTER TABLE $FOLLOW_UP_CALL ADD COLUMN calledByUserId TEXT NOT NULL;")
            db.execSQL("ALTER TABLE $FOLLOW_UP_CALL ADD COLUMN calledByUserFullName TEXT NOT NULL;")
            db.execSQL("ALTER TABLE $FOLLOW_UP_CALL ADD COLUMN calledByUserRole TEXT NOT NULL;")

            db.execSQL("ALTER TABLE $MEMBER_ASSESSMENT_HISTORY_ENTITY ADD COLUMN $MAH_COLUMN_PRACTITIONER_ID TEXT;")
            db.execSQL("CREATE INDEX IF NOT EXISTS $INDEX_MAH_PRACTITIONER_ID ON $MEMBER_ASSESSMENT_HISTORY_ENTITY($MAH_COLUMN_PRACTITIONER_ID)")

            db.execSQL("ALTER TABLE $FOLLOW_UP ADD COLUMN $FU_COLUMN_REFERRAL_FACILITY_TYPE TEXT;")

            db.execSQL("ALTER TABLE $MEMBER_ASSESSMENT_HISTORY_ENTITY ADD COLUMN serviceProvidedByName TEXT;")
            db.execSQL("ALTER TABLE $MEMBER_ASSESSMENT_HISTORY_ENTITY ADD COLUMN serviceProvidedByRole TEXT;")
            db.execSQL("ALTER TABLE $MEMBER_ASSESSMENT_HISTORY_ENTITY ADD COLUMN observations TEXT;")
            db.execSQL("ALTER TABLE $HOUSEHOLD_MEMBER ADD COLUMN created_by_role_name TEXT;")

            db.execSQL("CREATE INDEX IF NOT EXISTS idx_pregnancy_detail_member_local_id ON $PREGNANCY_DETAIL(householdMemberLocalId, endAt)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_member_assessment_history_member_fhir_id ON $MEMBER_ASSESSMENT_HISTORY_ENTITY(memberFhirId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS $INDEX_MAH_MEMBER_VISIT ON $MEMBER_ASSESSMENT_HISTORY_ENTITY(memberId, visitDate)")

            db.execSQL("ALTER TABLE $MEMBER_ASSESSMENT_HISTORY_ENTITY ADD COLUMN $MAH_COLUMN_REFERRAL_FACILITY_TYPE TEXT;")

            db.execSQL("CREATE INDEX IF NOT EXISTS $INDEX_MAH_MEMBER_SERVICE_VISIT ON $MEMBER_ASSESSMENT_HISTORY_ENTITY(memberId, serviceProvided, visitDate)")

            db.execSQL("ALTER TABLE $HOUSEHOLD ADD COLUMN $HH_COLUMN_MONTHLY_INCOME_RANGE TEXT;")
        }
    }

    /**
     * Database migration from version 7 to 8.
     *
     * [FOLLOW_UP_CALL]: merge visitRejectReason and unSuccessfulCallReason into reason;
     * rename otherVisitRejectReason to otherReason.
     *
     * [HealthFacilityEntity]: add type and linkedVillageIds.
     */
    val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE $FOLLOW_UP_CALL ADD COLUMN reason TEXT;")
            db.execSQL("ALTER TABLE $FOLLOW_UP_CALL ADD COLUMN otherReason TEXT;")
            db.execSQL("ALTER TABLE $FOLLOW_UP_CALL DROP COLUMN visitRejectReason;")
            db.execSQL("ALTER TABLE $FOLLOW_UP_CALL DROP COLUMN unSuccessfulCallReason;")
            db.execSQL("ALTER TABLE $FOLLOW_UP_CALL DROP COLUMN otherVisitRejectReason;")

            db.execSQL("ALTER TABLE HealthFacilityEntity ADD COLUMN type TEXT;")
            db.execSQL("ALTER TABLE HealthFacilityEntity ADD COLUMN linkedVillageIds TEXT;")
        }
    }

    /**
     * Database migration from version 8 to 9.
     *
     * [DistrictEntity]: add nullable divisionId.
     * DivisionEntity: add the divisions table.
     */
    val MIGRATION_8_9 = object : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE DistrictEntity ADD COLUMN divisionId INTEGER;")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS DivisionEntity (" +
                    "id INTEGER NOT NULL, " +
                    "name TEXT NOT NULL, " +
                    "code TEXT, " +
                    "countryId INTEGER NOT NULL, " +
                    "PRIMARY KEY(id))",
            )
        }
    }

    /**
     * Database migration from version 10 to 11.
     *
     * Adds [COLUMN_TXN_ID] to syncable entities so retries after a network interrupt can be
     * deduplicated on the server by stable client transaction id. Existing rows are backfilled
     * with UUIDs so in-flight unsynced records are covered immediately after upgrade.
     */
    val MIGRATION_9_10 = object : Migration(9, 10) {
        override fun migrate(db: SupportSQLiteDatabase) {
            val tablesWithId = listOf(
                HOUSEHOLD,
                HOUSEHOLD_MEMBER,
                ASSESSMENT,
                "CommunityProfile",
                "RxBuddyDetails",
                "RxBuddyFollowUpEntity",
            )
            tablesWithId.forEach { table ->
                db.execSQL("ALTER TABLE $table ADD COLUMN $COLUMN_TXN_ID TEXT;")
                backfillTxnIds(db, table, "id")
            }

            db.execSQL("ALTER TABLE $FOLLOW_UP ADD COLUMN $COLUMN_TXN_ID TEXT;")
            backfillTxnIds(db, FOLLOW_UP, "referenceId")
        }

        private fun backfillTxnIds(
            db: SupportSQLiteDatabase,
            table: String,
            idColumn: String,
        ) {
            db.query("SELECT $idColumn FROM $table").use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(0)
                    db.execSQL(
                        "UPDATE $table SET $COLUMN_TXN_ID = ? WHERE $idColumn = ?",
                        arrayOf<Any?>(UUID.randomUUID().toString(), id),
                    )
                }
            }
        }
    }

    /**
     * Database migration from version 10 to 11.
     *
     * [FOLLOW_UP]: drop patientId — no longer used by follow-up records.
     */
    val MIGRATION_10_11 = object : Migration(10, 11) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE $FOLLOW_UP DROP COLUMN patientId;")
        }
    }

    /**
     * Database migration from version 11 to 12.
     *
     * [PREGNANCY_DETAIL]: drop tbContactTraceStatus, pregnancyTest, previousPregnancyComplications,
     * pregnantWomanOnTreatment, noOfNeonates, isDeliveryAtHome, isNeonateDeathRecordedByPHU,
     * patientId, neonatePatientId, and neonateHouseholdMemberLocalId — all unread by the app
     * (never surfaced to the UI or referral logic).
     *
     * Also splits childhood-visit tracking (`childVisitNo`/`childCongenitalDefect`) out of
     * [PREGNANCY_DETAIL] into its own [CHILD_VISIT_DETAIL] table - a childhood visit has no
     * pregnancy-episode semantics of its own (no LMP/gravida, and the backend does not send or
     * receive these two fields at all); it only shared that table because it happened to already
     * exist. Existing rows are backfilled by copying any row that has one of those two fields set.
     *
     * [MEMBER_ASSESSMENT_HISTORY_ENTITY]: add [MAH_COLUMN_SHASTHYA_SHEBIKA_ID].
     *
     * [ASSESSMENT]: add [ASSESSMENT_COLUMN_SHASTHYA_SHEBIKA_ID].
     */
    val MIGRATION_11_12 = object : Migration(11, 12) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE $PREGNANCY_DETAIL DROP COLUMN tbContactTraceStatus;")
            db.execSQL("ALTER TABLE $PREGNANCY_DETAIL DROP COLUMN pregnancyTest;")
            db.execSQL("ALTER TABLE $PREGNANCY_DETAIL DROP COLUMN previousPregnancyComplications;")
            db.execSQL("ALTER TABLE $PREGNANCY_DETAIL DROP COLUMN pregnantWomanOnTreatment;")
            db.execSQL("ALTER TABLE $PREGNANCY_DETAIL DROP COLUMN noOfNeonates;")
            db.execSQL("ALTER TABLE $PREGNANCY_DETAIL DROP COLUMN isDeliveryAtHome;")
            db.execSQL("ALTER TABLE $PREGNANCY_DETAIL DROP COLUMN isNeonateDeathRecordedByPHU;")
            db.execSQL("ALTER TABLE $PREGNANCY_DETAIL DROP COLUMN patientId;")
            db.execSQL("ALTER TABLE $PREGNANCY_DETAIL DROP COLUMN neonatePatientId;")
            db.execSQL("ALTER TABLE $PREGNANCY_DETAIL DROP COLUMN neonateHouseholdMemberLocalId;")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `$CHILD_VISIT_DETAIL` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `householdMemberLocalId` INTEGER NOT NULL,
                    `episodeId` TEXT,
                    `childVisitNo` INTEGER,
                    `childCongenitalDefect` TEXT,
                    `startAt` TEXT,
                    `endAt` TEXT
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_${CHILD_VISIT_DETAIL}_episodeId` ON `$CHILD_VISIT_DETAIL` (`episodeId`);")
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `idx_child_visit_detail_member_local_id` ON `$CHILD_VISIT_DETAIL` (`householdMemberLocalId`, `endAt`);",
            )
            db.execSQL(
                """
                INSERT INTO $CHILD_VISIT_DETAIL (householdMemberLocalId, episodeId, childVisitNo, childCongenitalDefect, startAt, endAt)
                SELECT householdMemberLocalId, pregnancyEpisodeId, childVisitNo, childCongenitalDefect, startAt, endAt
                FROM $PREGNANCY_DETAIL
                WHERE childVisitNo IS NOT NULL OR childCongenitalDefect IS NOT NULL
                """.trimIndent(),
            )

            db.execSQL("ALTER TABLE $PREGNANCY_DETAIL DROP COLUMN childVisitNo;")
            db.execSQL("ALTER TABLE $PREGNANCY_DETAIL DROP COLUMN childCongenitalDefect;")

            db.execSQL("ALTER TABLE $MEMBER_ASSESSMENT_HISTORY_ENTITY ADD COLUMN $MAH_COLUMN_SHASTHYA_SHEBIKA_ID TEXT;")

            db.execSQL("ALTER TABLE $ASSESSMENT ADD COLUMN $ASSESSMENT_COLUMN_SHASTHYA_SHEBIKA_ID TEXT;")

            // Index on encounterId (UHIS-2676). Every sync - first and incremental - resolves
            // incoming rows by encounterId; without an index that lookup is a full scan of the
            // whole local table rather than just the incoming batch, so it gets slower every month
            // as a real user's history grows, independent of any query-batching fix. Folded into
            // this migration rather than a new 12->13 step since version 12 has not yet reached
            // the field.
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `idx_member_assessment_history_encounter_id` " +
                    "ON `$MEMBER_ASSESSMENT_HISTORY_ENTITY` (`encounterId`);",
            )
        }
    }

    /**
     * Database migration from version 12 to 13.
     *
     * Drops the tables for entities with no remaining DAO usage - no `@Insert`/`SELECT`/`JOIN`
     * reference anywhere under `db/dao/`, confirmed by a full scan of that package. Most back
     * features whose DAOs were already removed in an earlier cleanup (see git history for
     * `RxBuddyDetailsDAO`, `TreatmentDetailsDAO`, `LinkHouseholdMemberDao`, `FrequencyDAO`,
     * `CallHistoryDao`, `ScreeningDAO`, `NCDFollowUpDao`, `NcdMedicalReviewDao`,
     * `RxBuddyFollowUpDAO`, `CommunityDetailsDAO`, `ExaminationsComplaintsDAO`, `ExaminationsDAO`,
     * `HivMetaDataDAO`, `LabourDeliveryDAO`, `MemberClinicalDAO`, `AboveFiveYearsDAO`,
     * `DiagnosisDAO`).
     *
     * `DiagnosisEntity` here is the table backing `DiseaseCategoryItems` - a different table from
     * the unrelated `DiagnosisEntity` class's own table (`diagnosis`, lowercase), which is not
     * touched by this migration.
     *
     * `DosageDurationEntity` is dropped too: its only DAO methods (`insertDosageDurations`,
     * `getDosageDurationsList`, `deleteDosageDurations` in `MetaDataDAO`) were never wired into
     * `RoomHelper`/`RoomHelperImpl` and had no caller anywhere in the app.
     *
     * [MEMBER_ASSESSMENT_HISTORY_ENTITY]: drop three indices found unused by a codebase-wide audit
     * (UHIS-2678) of every query touching this table, including the dashboard aggregate queries:
     * - `idx_member_assessment_history_member_id` (memberId alone) - a strict leftmost prefix of
     *   `idx_mah_member_visit`/`idx_mah_member_service_visit` below, so every memberId-only lookup
     *   is already served by one of those.
     * - `idx_member_assessment_history_visit_date` (visitDate alone) - every real visitDate filter
     *   wraps the column in `date(datetime(visitDate, 'localtime'))`, which a plain B-tree index on
     *   the raw column cannot be seeked through.
     * - `idx_member_assessment_history_service_provided` (serviceProvided alone) - every real
     *   filter wraps the column in `LOWER(serviceProvided)`, same reasoning.
     *
     * Each of the three costs one B-tree write per row on every insert into this table for no
     * query benefit; dropping them cuts that from 9 B-tree writes per row down to 6.
     */
    val MIGRATION_12_13 = object : Migration(12, 13) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("DROP TABLE IF EXISTS FrequencyEntity;")
            db.execSQL("DROP TABLE IF EXISTS CallHistory;")
            db.execSQL("DROP TABLE IF EXISTS ConsentEntity;")
            db.execSQL("DROP TABLE IF EXISTS MedicalComplianceEntity;")
            db.execSQL("DROP TABLE IF EXISTS ScreeningEntity;")
            db.execSQL("DROP TABLE IF EXISTS LifestyleEntity;")
            db.execSQL("DROP TABLE IF EXISTS NCDMedicalReviewMetaEntity;")
            db.execSQL("DROP TABLE IF EXISTS NCDDiagnosisEntity;")
            db.execSQL("DROP TABLE IF EXISTS TreatmentPlanEntity;")
            db.execSQL("DROP TABLE IF EXISTS NCDFollowUp;")
            db.execSQL("DROP TABLE IF EXISTS NCDCallDetails;")
            db.execSQL("DROP TABLE IF EXISTS NCDPatientDetailsEntity;")
            db.execSQL("DROP TABLE IF EXISTS CommunityProfile;")
            db.execSQL("DROP TABLE IF EXISTS RxBuddyFollowUpEntity;")
            db.execSQL("DROP TABLE IF EXISTS SiteEntity;")
            db.execSQL("DROP TABLE IF EXISTS comorbidity;")
            db.execSQL("DROP TABLE IF EXISTS complication;")
            db.execSQL("DROP TABLE IF EXISTS current_medication;")
            db.execSQL("DROP TABLE IF EXISTS physical_examination;")
            db.execSQL("DROP TABLE IF EXISTS complaints;")
            db.execSQL("DROP TABLE IF EXISTS LinkHouseholdMember;")
            db.execSQL("DROP TABLE IF EXISTS RxBuddyDetails;")
            db.execSQL("DROP TABLE IF EXISTS TreatmentDetailsEntity;")
            db.execSQL("DROP TABLE IF EXISTS AssessmentNCDEntity;")
            db.execSQL("DROP TABLE IF EXISTS MetaItemByTypeAndCategoryEntity;")
            db.execSQL("DROP TABLE IF EXISTS ExaminationsEntity;")
            db.execSQL("DROP TABLE IF EXISTS LabourDeliveryMetaEntity;")
            db.execSQL("DROP TABLE IF EXISTS ProgramEntity;")
            db.execSQL("DROP TABLE IF EXISTS DiagnosisEntity;")
            db.execSQL("DROP TABLE IF EXISTS DosageDurationEntity;")
            db.execSQL("DROP INDEX IF EXISTS `idx_member_assessment_history_member_id`;")
            db.execSQL("DROP INDEX IF EXISTS `idx_member_assessment_history_visit_date`;")
            db.execSQL("DROP INDEX IF EXISTS `idx_member_assessment_history_service_provided`;")
        }
    }

    /**
     * Database migration from version 13 to 14.
     *
     * Adds `ancBmi` to [PREGNANCY_DETAIL], carrying the BMI recorded on an ANC visit
     * alongside the existing `ancWeight`. Existing rows start out NULL and are backfilled the next
     * time the member's episodes are rebuilt from assessment history, since this table is a
     * locally-owned materialized view over that history rather than a synced table.
     */
    val MIGRATION_13_14 = object : Migration(13, 14) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE $PREGNANCY_DETAIL ADD COLUMN ancBmi REAL;")
        }
    }

    /**
     * Database migration from version 14 to 15.
     *
     * Adds `localAssessmentId` to [MEMBER_ASSESSMENT_HISTORY_ENTITY], linking a history row created
     * at submit time to its local assessment so the backend encounter id can be stamped on it once
     * the upload is confirmed. Existing rows start out NULL and keep relying on the
     * visitDate/serviceProvided fallback match, as before.
     *
     * Also adds the workflow manifest (JSON text and its version) to [CLINICAL_WORKFLOW_ENTITY], the
     * server form version to [FORM_ENTITY], and the captured form version to [ASSESSMENT]. Config
     * columns start NULL and are filled by the next config pull. Existing assessments keep a NULL
     * version because their original form version is unknown. Household/member formVersion is separate
     * from their existing FHIR record version and likewise remains NULL for existing records.
     *
     * Also indexes [FOLLOW_UP_CALL] by follow-up and call date, so finding a follow-up's latest call
     * stays fast now that the calls of completed follow-ups are kept.
     */
    val MIGRATION_14_15 = object : Migration(14, 15) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE $MEMBER_ASSESSMENT_HISTORY_ENTITY ADD COLUMN $MAH_COLUMN_LOCAL_ASSESSMENT_ID INTEGER;")
            db.execSQL("ALTER TABLE $CLINICAL_WORKFLOW_ENTITY ADD COLUMN manifest TEXT;")
            db.execSQL("ALTER TABLE $CLINICAL_WORKFLOW_ENTITY ADD COLUMN manifestVersion INTEGER;")
            db.execSQL("ALTER TABLE $FORM_ENTITY ADD COLUMN version INTEGER;")
            db.execSQL("ALTER TABLE $ASSESSMENT ADD COLUMN version INTEGER;")
            db.execSQL("ALTER TABLE $HOUSEHOLD ADD COLUMN formVersion INTEGER;")
            db.execSQL("ALTER TABLE $HOUSEHOLD_MEMBER ADD COLUMN formVersion INTEGER;")
            db.execSQL("CREATE INDEX IF NOT EXISTS `$INDEX_FOLLOW_UP_CALL_FOLLOW_UP_DATE` ON `$FOLLOW_UP_CALL` (`followUpId`, `callDate`);")
        }
    }
}
