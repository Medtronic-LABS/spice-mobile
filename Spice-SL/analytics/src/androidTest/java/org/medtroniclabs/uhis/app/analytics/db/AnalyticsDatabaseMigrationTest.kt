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
    fun migrate1To2_dropsUserJourneyAnalyticsTable_keepsExistingAnalyticsRows() {
        helper.createDatabase(dbName, 1).apply {
            execSQL(
                "INSERT INTO analytics (userId, role, eventType, parameter, createdAt, updateAt) " +
                    "VALUES ('user-1', 'nurse', 'sessionTracking', '{}', 'now', 'now')",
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

        migratedDb.query("SELECT userId FROM analytics").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("user-1", cursor.getString(0))
            assertFalse(cursor.moveToNext())
        }
    }
}
