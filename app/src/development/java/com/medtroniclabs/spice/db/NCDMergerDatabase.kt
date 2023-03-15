package com.medtroniclabs.spice.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.medtroniclabs.spice.BuildConfig
import com.medtroniclabs.spice.data.model.UnitMetricEntity
import com.medtroniclabs.spice.db.dao.LanguageDAO
import com.medtroniclabs.spice.db.dao.MetaDataDAO
import com.medtroniclabs.spice.db.dao.RiskFactorDAO
import com.medtroniclabs.spice.db.dao.ScreeningDAO
import com.medtroniclabs.spice.db.tables.*
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.db.NCDMergerDatabase
import net.sqlcipher.database.SQLiteDatabase
import net.sqlcipher.database.SupportFactory


@Database(
    entities = [
        LanguageEntity::class,
        ScreeningEntity::class,
        RiskFactorEntity::class,
        FormEntity::class,
        ConsentEntity::class,
        SiteEntity::class,
        MenuEntity::class,
        CountyEntity::class,
        SubCountyEntity::class,
        CountryEntity::class,
        MentalHealthEntity::class,
        ProgramEntity::class,
        SymptomEntity::class,
        MedicalComplianceEntity::class,
        ComorbidityEntity::class,
        ComplicationEntity::class,
        ComplaintsEntity::class,
        PhysicalExaminationEntity::class,
        LifestyleEntity::class,
        CurrentMedicationEntity::class,
        FrequencyEntity::class,
        DiagnosisEntity::class,
        ShortageReasonEntity::class,
        UnitMetricEntity::class,
        TreatmentPlanEntity::class,
        NutritionLifeStyle::class,
        CulturesEntity::class
    ], version = 6
)
@TypeConverters(Converters::class)
abstract class NCDMergerDatabase : RoomDatabase() {

    abstract fun languageDao(): LanguageDAO
    abstract fun screeningDao(): ScreeningDAO
    abstract fun riskFactorDao(): RiskFactorDAO
    abstract fun metaDataDao(): MetaDataDAO

    companion object {

        private const val DATABASE_NAME = "NCDMergerDatabase"

        @Volatile
        private var INSTANCE: NCDMergerDatabase? = null

        fun getInstance(context: Context): NCDMergerDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }

        private fun buildDatabase(context: Context): NCDMergerDatabase {
            val db = Room.databaseBuilder(
                context.applicationContext,
                NCDMergerDatabase::class.java,
                DATABASE_NAME
            )
            db.addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_2_4,
                MIGRATION_4_5,
                MIGRATION_3_5,
                MIGRATION_2_5,
                MIGRATION_5_6
            )
            if (!BuildConfig.DEBUG) {
                db.openHelperFactory(addEncryption())
            }
            return db.build()
        }

        private fun addEncryption(): SupportFactory {
            val password = DefinedParams.DBKEY.toCharArray()
            val passphrase: ByteArray = SQLiteDatabase.getBytes(password)
            return SupportFactory(passphrase)
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS 'NutritionLifeStyle' ('_id' TEXT NOT NULL, 'name' TEXT, 'display_order' INTEGER,  PRIMARY KEY('_id'))")
                database.execSQL("ALTER TABLE 'Country' ADD COLUMN 'unit_measurement' TEXT DEFAULT 'metric' ")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS 'ProgramEntity_Backup' ('_id' TEXT NOT NULL, 'name' TEXT NOT NULL, 'sites' TEXT NOT NULL, 'tenant_id' TEXT NOT NULL, PRIMARY KEY('_id'))")
                database.execSQL("INSERT OR REPLACE INTO 'ProgramEntity_Backup' SELECT _id, name, site, tenant_id FROM 'ProgramEntity'")
                database.execSQL("DROP TABLE 'ProgramEntity'")
                database.execSQL("ALTER TABLE 'ProgramEntity_Backup' RENAME TO 'ProgramEntity'")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE 'comorbidity' ADD COLUMN 'culture_value' TEXT ")
                database.execSQL("ALTER TABLE 'complication' ADD COLUMN 'culture_value' TEXT ")
                database.execSQL("ALTER TABLE 'current_medication' ADD COLUMN 'culture_value' TEXT ")
                database.execSQL("ALTER TABLE 'physical_examination' ADD COLUMN 'culture_value' TEXT ")
                database.execSQL("ALTER TABLE 'lifestyle' ADD COLUMN 'culture_question_value' TEXT ")
                database.execSQL("ALTER TABLE 'complaints' ADD COLUMN 'culture_value' TEXT ")
                database.execSQL("ALTER TABLE 'NutritionLifeStyle' ADD COLUMN 'culture_value' TEXT ")
                database.execSQL("ALTER TABLE 'MedicalComplianceEntity' ADD COLUMN 'culture_value' TEXT ")
                database.execSQL("ALTER TABLE 'SymptomEntity' ADD COLUMN 'culture_value' TEXT ")
                database.execSQL("ALTER TABLE 'shortage_reason' ADD COLUMN 'culture_value' TEXT ")
                database.execSQL("ALTER TABLE 'SiteEntity' ADD COLUMN 'isQualipharmEnabledSite' INTEGER ")
            }
        }

        private val MIGRATION_2_4 = object :Migration(2,4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS 'ProgramEntity_Backup' ('_id' TEXT NOT NULL, 'name' TEXT NOT NULL, 'sites' TEXT NOT NULL, 'tenant_id' TEXT NOT NULL, PRIMARY KEY('_id'))")
                database.execSQL("INSERT OR REPLACE INTO 'ProgramEntity_Backup' SELECT _id, name, site, tenant_id FROM 'ProgramEntity'")
                database.execSQL("DROP TABLE 'ProgramEntity'")
                database.execSQL("ALTER TABLE 'ProgramEntity_Backup' RENAME TO 'ProgramEntity'")
                database.execSQL("ALTER TABLE 'comorbidity' ADD COLUMN 'culture_value' TEXT ")
                database.execSQL("ALTER TABLE 'complication' ADD COLUMN 'culture_value' TEXT ")
                database.execSQL("ALTER TABLE 'current_medication' ADD COLUMN 'culture_value' TEXT ")
                database.execSQL("ALTER TABLE 'physical_examination' ADD COLUMN 'culture_value' TEXT ")
                database.execSQL("ALTER TABLE 'lifestyle' ADD COLUMN 'culture_question_value' TEXT ")
                database.execSQL("ALTER TABLE 'complaints' ADD COLUMN 'culture_value' TEXT ")
                database.execSQL("ALTER TABLE 'NutritionLifeStyle' ADD COLUMN 'culture_value' TEXT ")
                database.execSQL("ALTER TABLE 'MedicalComplianceEntity' ADD COLUMN 'culture_value' TEXT ")
                database.execSQL("ALTER TABLE 'SymptomEntity' ADD COLUMN 'culture_value' TEXT ")
                database.execSQL("ALTER TABLE 'shortage_reason' ADD COLUMN 'culture_value' TEXT ")
                database.execSQL("ALTER TABLE 'SiteEntity' ADD COLUMN 'isQualipharmEnabledSite' INTEGER ")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE 'diagnosis' ADD COLUMN 'culture_value' TEXT ")
                database.execSQL("ALTER TABLE 'MenuEntity' ADD COLUMN 'culture_value' TEXT ")
                /*
                id - String to Long
                Added displayOrder Column in SymptomEntity
                Added displayOrder Column in DiagnosisEntity
                 */
            }
        }

        private val MIGRATION_3_5 = object : Migration(3, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                //MIGRATION_3_4 + MIGRATION_4_5
            }
        }

        private val MIGRATION_2_5 = object : Migration(2, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                //MIGRATION_2_3 + MIGRATION_3_4 + MIGRATION_4_5
            }
        }

        private val MIGRATION_5_6 = object : Migration(5,6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS 'Cultures' ('id' TEXT NOT NULL, 'name' TEXT NOT NULL, PRIMARY KEY('id'))")
            }
        }

    }

}