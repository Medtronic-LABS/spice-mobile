package org.medtroniclabs.uhis.app.analytics.db

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AnalyticsDatabaseMigrationTest {
    private val dbName = "analytics-migration-test"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AnalyticsDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory(),
    )

    @Test
    fun migrate1To2_dropsUserJourneyAnalyticsTable_andRecreatesAnalyticsTableEmpty() {
        helper.createDatabase(dbName, 1).apply {
            execSQL(
                "INSERT INTO analytics (userId, role, eventType, parameter, referenceId, createdAt, updateAt) " +
                    "VALUES ('user-1', 'nurse', 'sessionTracking', '{}', 'session-1', 'now', 'now')",
            )
            execSQL(
                "INSERT INTO userJourneyAnalytics (userId, sessionId, userJourney) " +
                    "VALUES ('user-1', 'session-1', 'Home Screen')",
            )
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(dbName, 2, true, AnalyticsDatabase.MIGRATION_1_2)

        val userJourneyTableExists = migratedDb
            .query("SELECT name FROM sqlite_master WHERE type='table' AND name='userJourneyAnalytics'")
            .use { it.count > 0 }
        assertFalse(userJourneyTableExists)

        // We drop and recreate rather than preserve old rows -
        // tracking simply restarts clean after this update.
        migratedDb.query("SELECT * FROM analytics").use { cursor ->
            assertEquals(0, cursor.count)
        }

        val columnNames = migratedDb.query("PRAGMA table_info(analytics)").use { cursor ->
            val nameIndex = cursor.getColumnIndex("name")
            generateSequence { if (cursor.moveToNext()) cursor.getString(nameIndex) else null }.toSet()
        }
        assertEquals(
            setOf(
                "id",
                "eventId",
                "userId",
                "role",
                "eventType",
                "parameter",
                "sessionId",
                "lastSyncDate",
                "createdAt",
                "updateAt",
            ),
            columnNames,
        )

        migratedDb.execSQL(
            "INSERT INTO analytics (id, eventId, userId, role, eventType, parameter, sessionId, createdAt, updateAt) " +
                "VALUES (1, 'event-1', 'user-1', 'nurse', 'sessionTracking', '{}', 'session-1', 'now', 'now')",
        )
        migratedDb.query("SELECT eventId, sessionId FROM analytics").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("event-1", cursor.getString(0))
            assertEquals("session-1", cursor.getString(1))
        }
    }
}
