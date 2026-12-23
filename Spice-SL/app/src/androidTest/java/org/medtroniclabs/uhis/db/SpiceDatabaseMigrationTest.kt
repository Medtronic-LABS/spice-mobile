package org.medtroniclabs.uhis.db

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.medtroniclabs.uhis.db.entity.COLUMN_TXN_ID
import org.medtroniclabs.uhis.db.entity.EntitiesName.ASSESSMENT
import org.medtroniclabs.uhis.db.entity.EntitiesName.CHILD_VISIT_DETAIL
import org.medtroniclabs.uhis.db.entity.EntitiesName.CLINICAL_WORKFLOW_ENTITY
import org.medtroniclabs.uhis.db.entity.EntitiesName.COMMUNITY_PROFILE
import org.medtroniclabs.uhis.db.entity.EntitiesName.FOLLOW_UP
import org.medtroniclabs.uhis.db.entity.EntitiesName.FOLLOW_UP_CALL
import org.medtroniclabs.uhis.db.entity.EntitiesName.FORM_ENTITY
import org.medtroniclabs.uhis.db.entity.EntitiesName.HOUSEHOLD
import org.medtroniclabs.uhis.db.entity.EntitiesName.HOUSEHOLD_MEMBER
import org.medtroniclabs.uhis.db.entity.EntitiesName.MEMBER_ASSESSMENT_HISTORY_ENTITY
import org.medtroniclabs.uhis.db.entity.EntitiesName.PREGNANCY_DETAIL
import org.medtroniclabs.uhis.db.entity.EntitiesName.RX_BUDDY_DETAILS
import org.medtroniclabs.uhis.db.entity.EntitiesName.RX_BUDDY_FOLLOW_UP_ENTITY
import org.medtroniclabs.uhis.db.entity.INDEX_FOLLOW_UP_CALL_FOLLOW_UP_DATE
import org.medtroniclabs.uhis.db.entity.INDEX_MAH_MEMBER_SERVICE_VISIT
import org.medtroniclabs.uhis.db.entity.INDEX_MAH_MEMBER_VISIT
import org.medtroniclabs.uhis.db.entity.INDEX_MAH_PRACTITIONER_ID
import org.medtroniclabs.uhis.db.entity.MAH_COLUMN_LOCAL_ASSESSMENT_ID
import java.io.IOException

/**
 * Instrumented migration coverage for [SpiceDatabaseMigration].
 *
 * Covers the txnId column added in [SpiceDatabaseMigration.MIGRATION_9_10] (txnId rides 9→10),
 * dropping patientId from FollowUp in [SpiceDatabaseMigration.MIGRATION_10_11], dropping the
 * unused PregnancyDetail columns, splitting childhood-visit tracking into its own table, and adding
 * the shasthyaShebikaId column to MemberAssessmentHistoryEntity and AssessmentEntity in
 * [SpiceDatabaseMigration.MIGRATION_11_12], dropping the tables for entities with no remaining
 * DAO usage in [SpiceDatabaseMigration.MIGRATION_12_13], adding the ancBmi column to
 * PregnancyDetail in [SpiceDatabaseMigration.MIGRATION_13_14], and adding the localAssessmentId
 * column to MemberAssessmentHistoryEntity, the manifest columns to ClinicalWorkflowEntity and the
 * version columns to FormEntity and Assessment, and the FollowUpCall index in
 * [SpiceDatabaseMigration.MIGRATION_14_15].
 */
@RunWith(AndroidJUnit4::class)
class SpiceDatabaseMigrationTest {
    @get:Rule
    val helper: MigrationTestHelper =
        MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            SpiceDataBase::class.java,
            emptyList(),
            FrameworkSQLiteOpenHelperFactory(),
        )

    @Test
    @Throws(IOException::class)
    fun migrate9To10_addsTxnIdColumnsAndBackfillsExistingRows() {
        helper.createDatabase(TEST_DB, 9).apply {
            execSQL(
                """
                INSERT INTO $HOUSEHOLD (
                    id, name, village_id, no_of_people, latitude, longitude,
                    fhir_id, sync_status, created_by, updated_at, created_at
                ) VALUES (
                    1, 'Test HH', 10, 2, 0.0, 0.0,
                    NULL, 'NotSynced', 1, 1000, 1000
                )
                """.trimIndent(),
            )
            execSQL(
                """
                INSERT INTO $HOUSEHOLD_MEMBER (
                    id, name, date_of_birth, gender, isActive, latitude, longitude,
                    id_type, is_house_hold_head, household_id,
                    fhir_id, sync_status, created_by, updated_at, created_at
                ) VALUES (
                    1, 'Member', '2000-01-01', 'male', 1, 0.0, 0.0,
                    'national_id', 1, 1,
                    NULL, 'NotSynced', 1, 1000, 1000
                )
                """.trimIndent(),
            )
            execSQL(
                """
                INSERT INTO $ASSESSMENT (
                    id, householdMemberLocalId, memberId, householdId, patientId, villageId,
                    assessmentType, assessmentDetails, isReferred, referralStatus,
                    latitude, longitude, fhir_id, sync_status, created_by, updated_at, created_at
                ) VALUES (
                    1, 1, NULL, NULL, NULL, '1',
                    'ICCM', '{}', 0, 'Recovered',
                    0.0, 0.0, NULL, 'NotSynced', 1, 1000, 1000
                )
                """.trimIndent(),
            )
            execSQL(
                """
                INSERT INTO $FOLLOW_UP (
                    referenceId, id, householdId, memberId, patientId, encounterId,
                    patientStatus, attempts, successfulAttempts, unsuccessfulAttempts,
                    type, villageId, isCompleted, isWrongNumber, syncStatus, updatedAt
                ) VALUES (
                    1, 100, NULL, 'm1', 'p1', NULL,
                    'referred', 0, 0, 0,
                    'HH_VISIT', '1', 0, 0, 'NotSynced', 1000
                )
                """.trimIndent(),
            )
            execSQL(
                """
                INSERT INTO $COMMUNITY_PROFILE (
                    id, villageId, communityDescription, registeredDate, payload,
                    latitude, longitude, fhir_id, sync_status, created_by, updated_at, created_at
                ) VALUES (
                    1, 10, 'desc', '2024-01-01', '{}',
                    0.0, 0.0, NULL, 'NotSynced', 1, 1000, 1000
                )
                """.trimIndent(),
            )
            execSQL(
                """
                INSERT INTO $RX_BUDDY_DETAILS (
                    id, patientMemberId, relationship, isMonitorSheetProvider, nextVisitDate,
                    isActive, syncStatus, latitude, longitude, createdBy, updatedAt
                ) VALUES (
                    1, 'member-fhir', 'spouse', 1, '2024-01-01T00:00:00+00:00',
                    1, 'NotSynced', 0.0, 0.0, 1, 1000
                )
                """.trimIndent(),
            )
            execSQL(
                """
                INSERT INTO $RX_BUDDY_FOLLOW_UP_ENTITY (
                    id, rxBuddyLocalId, patientMemberId, followUp, nextVisitDate,
                    syncStatus, latitude, longitude, createdBy, updatedAt
                ) VALUES (
                    1, 1, 'member-fhir', '{}', '2024-01-01T00:00:00+00:00',
                    'NotSynced', 0.0, 0.0, 1, 1000
                )
                """.trimIndent(),
            )
            close()
        }

        val db =
            helper.runMigrationsAndValidate(
                TEST_DB,
                10,
                true,
                SpiceDatabaseMigration.MIGRATION_9_10,
            )

        TXN_ID_TABLES.forEach { table ->
            assertTrue("$table should have $COLUMN_TXN_ID", hasColumn(db, table, COLUMN_TXN_ID))
        }

        assertTxnIdBackfilled(db, HOUSEHOLD, "id", 1L)
        assertTxnIdBackfilled(db, HOUSEHOLD_MEMBER, "id", 1L)
        assertTxnIdBackfilled(db, ASSESSMENT, "id", 1L)
        assertTxnIdBackfilled(db, FOLLOW_UP, "referenceId", 1L)
        assertTxnIdBackfilled(db, COMMUNITY_PROFILE, "id", 1L)
        assertTxnIdBackfilled(db, RX_BUDDY_DETAILS, "id", 1L)
        assertTxnIdBackfilled(db, RX_BUDDY_FOLLOW_UP_ENTITY, "id", 1L)

        db.close()
    }

    private fun hasColumn(
        db: androidx.sqlite.db.SupportSQLiteDatabase,
        table: String,
        column: String,
    ): Boolean {
        db.query("PRAGMA table_info(`$table`)").use { cursor ->
            val nameIndex = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                if (cursor.getString(nameIndex) == column) return true
            }
        }
        return false
    }

    private fun tableExists(
        db: androidx.sqlite.db.SupportSQLiteDatabase,
        table: String,
    ): Boolean {
        db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = ?", arrayOf(table)).use { cursor ->
            return cursor.moveToFirst()
        }
    }

    private fun hasIndex(
        db: androidx.sqlite.db.SupportSQLiteDatabase,
        indexName: String,
    ): Boolean {
        db.query("SELECT name FROM sqlite_master WHERE type = 'index' AND name = ?", arrayOf(indexName)).use { cursor ->
            return cursor.moveToFirst()
        }
    }

    private fun assertTxnIdBackfilled(
        db: androidx.sqlite.db.SupportSQLiteDatabase,
        table: String,
        idColumn: String,
        id: Long,
    ) {
        db.query("SELECT $COLUMN_TXN_ID FROM $table WHERE $idColumn = ?", arrayOf(id)).use { cursor ->
            assertTrue("$table row $id should exist", cursor.moveToFirst())
            val txnId = cursor.getString(0)
            assertNotNull("$table.$COLUMN_TXN_ID should be backfilled", txnId)
            assertFalse("$table.$COLUMN_TXN_ID should be non-blank", txnId.isNullOrBlank())
            assertEquals(36, txnId.length)
        }
    }

    @Test
    @Throws(IOException::class)
    fun migrate10To11_dropsPatientIdColumn() {
        helper.createDatabase(TEST_DB, 10).apply {
            execSQL(
                """
                INSERT INTO $FOLLOW_UP (
                    referenceId, id, householdId, memberId, patientId, encounterId,
                    patientStatus, attempts, successfulAttempts, unsuccessfulAttempts,
                    type, villageId, isCompleted, isWrongNumber, syncStatus, updatedAt
                ) VALUES (
                    1, 100, NULL, 'm1', 'p1', NULL,
                    'referred', 0, 0, 0,
                    'HH_VISIT', '1', 0, 0, 'NotSynced', 1000
                )
                """.trimIndent(),
            )
            close()
        }

        val db =
            helper.runMigrationsAndValidate(
                TEST_DB,
                11,
                true,
                SpiceDatabaseMigration.MIGRATION_10_11,
            )

        assertFalse("$FOLLOW_UP should not have patientId", hasColumn(db, FOLLOW_UP, "patientId"))

        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate11To12_dropsUnusedPregnancyDetailColumnsAndSplitsChildVisitDetail() {
        helper.createDatabase(TEST_DB, 11).apply {
            execSQL(
                """
                INSERT INTO $PREGNANCY_DETAIL (
                    id, householdMemberLocalId, patientId, householdMemberId, pregnancyEpisodeId,
                    tbContactTraceStatus, lastMenstrualPeriod, estimatedDeliveryDate, pregnancyTest,
                    gravida, parity, numberOfLivingChildren, ageOfLastChild,
                    ancVisitNo, previousPregnancyComplications, pregnantWomanExistingIllness,
                    pregnantWomanOnTreatment, highRiskPregnantWoman, gapsInAnc, ancWeight, ancVisitDate,
                    pncVisitNo, pncIllness, highRiskMother, gapsInPnc,
                    dateOfDelivery, complicationsDuringDelivery, typeOfAbortion, noOfNeonates,
                    neonatePatientId, isDeliveryAtHome, neonateHouseholdMemberLocalId,
                    isNeonateDeathRecordedByPHU, childVisitNo, childCongenitalDefect, startAt, endAt
                ) VALUES (
                    1, 1, 'p1', 'hhm-1', 'episode-1',
                    0, '2024-01-01', '2024-10-08', 'Positive',
                    2, 1, 1, '2022-01-01',
                    1, 'None', '["HTN"]',
                    '["Yes"]', '{}', '[]', 55.0, '2024-02-01',
                    0, '{}', '{}', '[]',
                    NULL, NULL, NULL, 1,
                    'neonate-p1', 1, 2,
                    0, 0, 'No', 1000, 1000
                )
                """.trimIndent(),
            )
            close()
        }

        val db =
            helper.runMigrationsAndValidate(
                TEST_DB,
                12,
                true,
                SpiceDatabaseMigration.MIGRATION_11_12,
            )

        DROPPED_PREGNANCY_DETAIL_COLUMNS.forEach { column ->
            assertFalse(
                "$PREGNANCY_DETAIL should not have $column",
                hasColumn(db, PREGNANCY_DETAIL, column),
            )
        }

        db.query("SELECT householdMemberId, pregnancyEpisodeId, gravida, dateOfDelivery FROM $PREGNANCY_DETAIL WHERE id = 1").use { cursor ->
            assertTrue("$PREGNANCY_DETAIL row 1 should survive the migration", cursor.moveToFirst())
            assertEquals("hhm-1", cursor.getString(0))
            assertEquals("episode-1", cursor.getString(1))
            assertEquals(2, cursor.getInt(2))
            assertTrue("dateOfDelivery should remain NULL", cursor.isNull(3))
        }

        db
            .query(
                "SELECT householdMemberLocalId, episodeId, childVisitNo, childCongenitalDefect FROM $CHILD_VISIT_DETAIL WHERE householdMemberLocalId = 1",
            ).use { cursor ->
                assertTrue("$CHILD_VISIT_DETAIL should be backfilled from the dropped PregnancyDetail columns", cursor.moveToFirst())
                assertEquals(1L, cursor.getLong(0))
                assertEquals("episode-1", cursor.getString(1))
                assertEquals(0, cursor.getInt(2))
                assertEquals("No", cursor.getString(3))
            }

        assertTrue(
            "$MEMBER_ASSESSMENT_HISTORY_ENTITY should have shasthyaShebikaId",
            hasColumn(db, MEMBER_ASSESSMENT_HISTORY_ENTITY, "shasthyaShebikaId"),
        )

        assertTrue(
            "$ASSESSMENT should have shasthyaShebikaId",
            hasColumn(db, ASSESSMENT, "shasthyaShebikaId"),
        )

        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate12To13_dropsUnusedIndicesAndTablesForEntitiesWithNoRemainingDaoUsage() {
        helper.createDatabase(TEST_DB, 12).apply {
            // A representative sample of the dropped tables, populated so the test proves a real
            // DROP TABLE happened rather than merely asserting against an empty v12 schema.
            execSQL(
                """
                INSERT INTO FrequencyEntity (id, name, displayValue, displayOrder, frequency, description)
                VALUES (1, 'Once a day', 'Once a day', 1, 1, NULL)
                """.trimIndent(),
            )
            execSQL(
                """
                INSERT INTO AssessmentNCDEntity (id, assessmentDetails, uploadStatus, createdAt, userId)
                VALUES (1, '{}', 0, 1000, 1)
                """.trimIndent(),
            )
            // DiseaseCategoryItems's table - capitalized "DiagnosisEntity", distinct from the
            // unrelated DiagnosisEntity class's own table ("diagnosis", lowercase, below).
            execSQL(
                """
                INSERT INTO DiagnosisEntity (id, name, displayOrder, value, type, diseaseCondition, cultureValue)
                VALUES (1, 'Diabetes', 1, 'diabetes', NULL, '[]', NULL)
                """.trimIndent(),
            )
            // Survives the migration - must not be touched despite the name collision above.
            execSQL(
                """
                INSERT INTO diagnosis (_id, diagnosis, type, gender, culture_value, display_order, value)
                VALUES (1, 'Diabetes', NULL, NULL, NULL, 1, 'diabetes')
                """.trimIndent(),
            )
            close()
        }

        val db =
            helper.runMigrationsAndValidate(
                TEST_DB,
                13,
                true,
                SpiceDatabaseMigration.MIGRATION_12_13,
            )

        DROPPED_MEMBER_ASSESSMENT_HISTORY_INDICES.forEach { indexName ->
            assertFalse(
                "$MEMBER_ASSESSMENT_HISTORY_ENTITY should not have index $indexName",
                hasIndex(db, indexName),
            )
        }

        KEPT_MEMBER_ASSESSMENT_HISTORY_INDICES.forEach { indexName ->
            assertTrue(
                "$MEMBER_ASSESSMENT_HISTORY_ENTITY should still have index $indexName",
                hasIndex(db, indexName),
            )
        }

        DROPPED_TABLES_12_13.forEach { table ->
            assertFalse("$table should have been dropped", tableExists(db, table))
        }

        assertTrue("diagnosis should survive the migration", tableExists(db, "diagnosis"))
        db.query("SELECT diagnosis FROM diagnosis WHERE _id = 1").use { cursor ->
            assertTrue("diagnosis row 1 should survive the migration", cursor.moveToFirst())
            assertEquals("Diabetes", cursor.getString(0))
        }

        assertTrue(
            "$MENTAL_HEALTH_ENTITY should survive the migration (restored to the entity list)",
            tableExists(db, MENTAL_HEALTH_ENTITY),
        )

        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate13To14_addsAncBmiColumnAndKeepsExistingPregnancyDetailRows() {
        helper.createDatabase(TEST_DB, 13).apply {
            execSQL(
                """
                INSERT INTO $PREGNANCY_DETAIL (
                    id, householdMemberLocalId, householdMemberId, pregnancyEpisodeId,
                    lastMenstrualPeriod, estimatedDeliveryDate, gravida, parity,
                    numberOfLivingChildren, ageOfLastChild, ancVisitNo,
                    pregnantWomanExistingIllness, highRiskPregnantWoman, gapsInAnc,
                    ancWeight, ancVisitDate, pncVisitNo, pncIllness, highRiskMother, gapsInPnc,
                    dateOfDelivery, complicationsDuringDelivery, typeOfAbortion, startAt, endAt
                ) VALUES (
                    1, 1, 'hhm-1', 'episode-1',
                    '2024-01-01', '2024-10-08', 2, 1,
                    1, '2022-01-01', 3,
                    '["HTN"]', '{}', '[]',
                    55.0, '2024-02-01', 0, '{}', '{}', '[]',
                    NULL, NULL, NULL, '2024-01-10', '2024-02-01'
                )
                """.trimIndent(),
            )
            close()
        }

        val db =
            helper.runMigrationsAndValidate(
                TEST_DB,
                14,
                true,
                SpiceDatabaseMigration.MIGRATION_13_14,
            )

        assertTrue("$PREGNANCY_DETAIL should have ancBmi", hasColumn(db, PREGNANCY_DETAIL, "ancBmi"))

        db.query("SELECT pregnancyEpisodeId, ancWeight, ancVisitNo, ancBmi FROM $PREGNANCY_DETAIL WHERE id = 1").use { cursor ->
            assertTrue("$PREGNANCY_DETAIL row 1 should survive the migration", cursor.moveToFirst())
            assertEquals("episode-1", cursor.getString(0))
            assertEquals(55.0, cursor.getDouble(1), 0.0001)
            assertEquals(3, cursor.getInt(2))
            // Pre-existing rows start out NULL - PregnancyDetail is a materialized view over
            // assessment history, so ancBmi is filled in the next time that member is rebuilt.
            assertTrue("ancBmi should be NULL for rows that existed before the migration", cursor.isNull(3))
        }

        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate14To15_addsHistoryLinkAndVersionColumnsAndPreservesUnsyncedData() {
        helper.createDatabase(TEST_DB, 14).apply {
            execSQL(
                """
                INSERT INTO $HOUSEHOLD (
                    id, name, village_id, no_of_people, latitude, longitude, version, txnId,
                    sync_status, created_by, updated_at, created_at
                ) VALUES (1, 'QA household', 10, 2, 0, 0, 'record-v7', 'household-txn', 'NotSynced', 1, 1000, 1000)
                """.trimIndent(),
            )
            execSQL(
                """
                INSERT INTO $HOUSEHOLD_MEMBER (
                    id, name, date_of_birth, gender, isActive, latitude, longitude,
                    id_type, is_house_hold_head, household_id, version, txnId,
                    sync_status, created_by, updated_at, created_at
                ) VALUES (1, 'QA member', '2000-01-01', 'male', 1, 0, 0,
                    'national_id', 1, 1, 'record-v7', 'member-txn', 'NotSynced', 1, 1000, 1000)
                """.trimIndent(),
            )

            execSQL(
                """
                INSERT INTO $CLINICAL_WORKFLOW_ENTITY (id, name, moduleType, workflowName, countryId, displayOrder)
                VALUES (7, 'NCD', 'community', 'ncd', 1, 2)
                """.trimIndent(),
            )
            execSQL(
                """
                INSERT INTO $FORM_ENTITY (id, formInput, formType, workflowName, clinicalWorkflowId)
                VALUES (3, '{"formLayout":[]}', 'anc', 'RMNCH', 4)
                """.trimIndent(),
            )
            execSQL(
                """
                INSERT INTO Assessment (
                    id, householdMemberLocalId, villageId, assessmentType, assessmentDetails,
                    isReferred, referralStatus, latitude, longitude, txnId,
                    sync_status, created_by, updated_at, created_at
                ) VALUES (7, 2, '1', 'ANC', '{"anc":{"weight":55}}',
                    0, 'Recovered', 0, 0, 'original-txn', 'NotSynced', 1, 1000, 1000)
                """.trimIndent(),
            )
            execSQL(
                """
                INSERT INTO $MEMBER_ASSESSMENT_HISTORY_ENTITY (
                    id, memberFhirId, memberId, visitDate, serviceProvided, encounterId, latestVisit
                ) VALUES (
                    1, 'hhm-1', 1, '2026-02-01T10:15:30+00:00', 'ANC', '600000000401', 1
                )
                """.trimIndent(),
            )
            execSQL(
                """
                INSERT INTO $FOLLOW_UP_CALL (
                    id, followUpId, callDate, attempts, status, wrongNumber, isSynced, latitude, longitude,
                    calledByUserId, calledByUserFullName, calledByUserRole
                ) VALUES (1, 40, '2026-02-01T10:15:30+00:00', 1, 'SUCCESSFUL', 0, 1, 0, 0, '604', 'QA user', 'SHASTIYA_KORMI')
                """.trimIndent(),
            )
            close()
        }

        val db =
            helper.runMigrationsAndValidate(
                TEST_DB,
                15,
                true,
                SpiceDatabaseMigration.MIGRATION_14_15,
            )

        listOf(HOUSEHOLD to "household-txn", HOUSEHOLD_MEMBER to "member-txn").forEach { (table, txn) ->
            assertTrue(hasColumn(db, table, "formVersion"))
            db.query("SELECT version, formVersion, txnId, sync_status FROM $table WHERE id = 1").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("record-v7", cursor.getString(0))
                assertTrue(cursor.isNull(1))
                assertEquals(txn, cursor.getString(2))
                assertEquals("NotSynced", cursor.getString(3))
            }
        }

        assertTrue(hasColumn(db, CLINICAL_WORKFLOW_ENTITY, "manifest"))
        assertTrue(hasColumn(db, CLINICAL_WORKFLOW_ENTITY, "manifestVersion"))
        db.query("SELECT workflowName, manifest, manifestVersion FROM $CLINICAL_WORKFLOW_ENTITY WHERE id = 7").use { cursor ->
            assertTrue("workflow row should survive the migration", cursor.moveToFirst())
            assertEquals("ncd", cursor.getString(0))
            // Filled by the next config pull, which rewrites the table.
            assertTrue(cursor.isNull(1))
            assertTrue(cursor.isNull(2))
        }

        assertTrue(hasColumn(db, FORM_ENTITY, "version"))
        db.query("SELECT formType, formInput, version FROM $FORM_ENTITY WHERE id = 3").use { cursor ->
            assertTrue("form row should survive the migration", cursor.moveToFirst())
            assertEquals("anc", cursor.getString(0))
            assertEquals("{\"formLayout\":[]}", cursor.getString(1))
            // Filled by the next config pull, which rewrites the table.
            assertTrue(cursor.isNull(2))
        }

        assertTrue(hasColumn(db, ASSESSMENT, "version"))
        db.query("SELECT assessmentDetails, txnId, sync_status, version FROM Assessment WHERE id = 7").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("{\"anc\":{\"weight\":55}}", cursor.getString(0))
            assertEquals("original-txn", cursor.getString(1))
            assertEquals("NotSynced", cursor.getString(2))
            assertTrue(cursor.isNull(3))
        }
        assertTrue(
            "$MEMBER_ASSESSMENT_HISTORY_ENTITY should have $MAH_COLUMN_LOCAL_ASSESSMENT_ID",
            hasColumn(db, MEMBER_ASSESSMENT_HISTORY_ENTITY, MAH_COLUMN_LOCAL_ASSESSMENT_ID),
        )

        db.query("SELECT visitDate, encounterId, $MAH_COLUMN_LOCAL_ASSESSMENT_ID FROM $MEMBER_ASSESSMENT_HISTORY_ENTITY WHERE id = 1").use { cursor ->
            assertTrue("$MEMBER_ASSESSMENT_HISTORY_ENTITY row 1 should survive the migration", cursor.moveToFirst())
            assertEquals("2026-02-01T10:15:30+00:00", cursor.getString(0))
            assertEquals("600000000401", cursor.getString(1))
            // Rows that existed before the migration have no link and keep using the fallback match.
            assertTrue("$MAH_COLUMN_LOCAL_ASSESSMENT_ID should be NULL for existing rows", cursor.isNull(2))
        }

        db.query("SELECT status FROM $FOLLOW_UP_CALL WHERE followUpId = 40").use { cursor ->
            assertTrue("$FOLLOW_UP_CALL row should survive the migration", cursor.moveToFirst())
            assertEquals("SUCCESSFUL", cursor.getString(0))
        }
        db.query("SELECT 1 FROM sqlite_master WHERE type = 'index' AND name = '$INDEX_FOLLOW_UP_CALL_FOLLOW_UP_DATE'").use { cursor ->
            assertTrue("$FOLLOW_UP_CALL should have $INDEX_FOLLOW_UP_CALL_FOLLOW_UP_DATE", cursor.moveToFirst())
        }

        db.close()
    }

    companion object {
        private const val TEST_DB = "spice-migration-txnid-test"
        private const val MENTAL_HEALTH_ENTITY = "MentalHealthEntity"

        private val TXN_ID_TABLES =
            listOf(
                HOUSEHOLD,
                HOUSEHOLD_MEMBER,
                ASSESSMENT,
                FOLLOW_UP,
                COMMUNITY_PROFILE,
                RX_BUDDY_DETAILS,
                RX_BUDDY_FOLLOW_UP_ENTITY,
            )

        private val DROPPED_PREGNANCY_DETAIL_COLUMNS =
            listOf(
                "tbContactTraceStatus",
                "pregnancyTest",
                "previousPregnancyComplications",
                "pregnantWomanOnTreatment",
                "noOfNeonates",
                "isDeliveryAtHome",
                "isNeonateDeathRecordedByPHU",
                "patientId",
                "neonatePatientId",
                "neonateHouseholdMemberLocalId",
                "childVisitNo",
                "childCongenitalDefect",
            )

        private val DROPPED_MEMBER_ASSESSMENT_HISTORY_INDICES =
            listOf(
                "idx_member_assessment_history_member_id",
                "idx_member_assessment_history_visit_date",
                "idx_member_assessment_history_service_provided",
            )

        private val KEPT_MEMBER_ASSESSMENT_HISTORY_INDICES =
            listOf(
                INDEX_MAH_MEMBER_VISIT,
                "idx_member_assessment_history_member_fhir_id",
                INDEX_MAH_PRACTITIONER_ID,
                INDEX_MAH_MEMBER_SERVICE_VISIT,
                "idx_member_assessment_history_encounter_id",
            )

        private val DROPPED_TABLES_12_13 =
            listOf(
                "FrequencyEntity",
                "CallHistory",
                "ConsentEntity",
                "MedicalComplianceEntity",
                "ScreeningEntity",
                "LifestyleEntity",
                "NCDMedicalReviewMetaEntity",
                "NCDDiagnosisEntity",
                "TreatmentPlanEntity",
                "NCDFollowUp",
                "NCDCallDetails",
                "NCDPatientDetailsEntity",
                "CommunityProfile",
                "RxBuddyFollowUpEntity",
                "SiteEntity",
                "comorbidity",
                "complication",
                "current_medication",
                "physical_examination",
                "complaints",
                "LinkHouseholdMember",
                "RxBuddyDetails",
                "TreatmentDetailsEntity",
                "AssessmentNCDEntity",
                "MetaItemByTypeAndCategoryEntity",
                "ExaminationsEntity",
                "LabourDeliveryMetaEntity",
                "ProgramEntity",
                "DiagnosisEntity",
                "DosageDurationEntity",
            )
    }
}
