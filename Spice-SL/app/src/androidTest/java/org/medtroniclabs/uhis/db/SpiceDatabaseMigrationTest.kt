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
import org.medtroniclabs.uhis.db.entity.EntitiesName.COMMUNITY_PROFILE
import org.medtroniclabs.uhis.db.entity.EntitiesName.FOLLOW_UP
import org.medtroniclabs.uhis.db.entity.EntitiesName.HOUSEHOLD
import org.medtroniclabs.uhis.db.entity.EntitiesName.HOUSEHOLD_MEMBER
import org.medtroniclabs.uhis.db.entity.EntitiesName.RX_BUDDY_DETAILS
import org.medtroniclabs.uhis.db.entity.EntitiesName.RX_BUDDY_FOLLOW_UP_ENTITY
import java.io.IOException

/**
 * Instrumented migration coverage for the txnId column added in [SpiceDatabaseMigration.MIGRATION_9_10].
 * txnId rides 9→10.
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

    companion object {
        private const val TEST_DB = "spice-migration-txnid-test"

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
    }
}
