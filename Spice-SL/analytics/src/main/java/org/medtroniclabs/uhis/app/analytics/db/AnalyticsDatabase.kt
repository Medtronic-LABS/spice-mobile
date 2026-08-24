package org.medtroniclabs.uhis.app.analytics.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import org.medtroniclabs.uhis.app.analytics.model.Analytics

@Database(entities = [Analytics::class], version = 2)
abstract class AnalyticsDatabase : RoomDatabase() {
    abstract fun analyticsDao(): AnalyticsDao

    companion object {
        private const val DB_NAME = "mdt_analytics_db"

        // No PII in this table, so we drop and recreate rather than preserve old rows -
        // tracking simply restarts clean after this update.
        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS userJourneyAnalytics")
                db.execSQL("DROP TABLE IF EXISTS analytics")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS analytics (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        eventId TEXT NOT NULL,
                        userId TEXT NOT NULL,
                        role TEXT NOT NULL,
                        eventType TEXT NOT NULL,
                        parameter TEXT NOT NULL,
                        sessionId TEXT,
                        lastSyncDate TEXT,
                        createdAt TEXT NOT NULL,
                        updateAt TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        @Volatile
        private var INSTANCE: AnalyticsDatabase? = null

        fun getInstance(context: Context): AnalyticsDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }

        private fun buildDatabase(context: Context): AnalyticsDatabase {
            val db = Room
                .databaseBuilder(
                    context,
                    AnalyticsDatabase::class.java,
                    DB_NAME,
                ).addMigrations(MIGRATION_1_2)

            return db.build()
        }
    }
}
