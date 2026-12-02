package org.medtroniclabs.uhis.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.medtroniclabs.uhis.BuildConfig
import org.medtroniclabs.uhis.db.converters.OfflineStatusTypeConverter
import org.medtroniclabs.uhis.db.dao.AssessmentDAO
import org.medtroniclabs.uhis.db.dao.ChildVisitDetailDao
import org.medtroniclabs.uhis.db.dao.ConsentFormDao
import org.medtroniclabs.uhis.db.dao.FollowUpCallsDao
import org.medtroniclabs.uhis.db.dao.FollowUpDao
import org.medtroniclabs.uhis.db.dao.HouseholdDAO
import org.medtroniclabs.uhis.db.dao.MemberAssessmentHistoryDao
import org.medtroniclabs.uhis.db.dao.MemberDAO
import org.medtroniclabs.uhis.db.dao.MetaDataDAO
import org.medtroniclabs.uhis.db.dao.PregnancyDetailDao
import org.medtroniclabs.uhis.db.dao.RiskFactorDAO
import org.medtroniclabs.uhis.db.dao.ShortageReasonDao
import org.medtroniclabs.uhis.db.entity.AssessmentEntity
import org.medtroniclabs.uhis.db.entity.ChiefDomEntity
import org.medtroniclabs.uhis.db.entity.ChildVisitDetail
import org.medtroniclabs.uhis.db.entity.ClinicalWorkflowConditionEntity
import org.medtroniclabs.uhis.db.entity.ClinicalWorkflowEntity
import org.medtroniclabs.uhis.db.entity.ConsentForm
import org.medtroniclabs.uhis.db.entity.CulturesEntity
import org.medtroniclabs.uhis.db.entity.DiagnosisEntity
import org.medtroniclabs.uhis.db.entity.DistrictEntity
import org.medtroniclabs.uhis.db.entity.DivisionEntity
import org.medtroniclabs.uhis.db.entity.DosageFrequency
import org.medtroniclabs.uhis.db.entity.FollowUp
import org.medtroniclabs.uhis.db.entity.FollowUpCall
import org.medtroniclabs.uhis.db.entity.FormEntity
import org.medtroniclabs.uhis.db.entity.HealthFacilityEntity
import org.medtroniclabs.uhis.db.entity.HouseholdEntity
import org.medtroniclabs.uhis.db.entity.HouseholdMemberEntity
import org.medtroniclabs.uhis.db.entity.LinkedVillageEntity
import org.medtroniclabs.uhis.db.entity.MemberAssessmentHistoryEntity
import org.medtroniclabs.uhis.db.entity.MentalHealthEntity
import org.medtroniclabs.uhis.db.entity.MenuEntity
import org.medtroniclabs.uhis.db.entity.PregnancyDetail
import org.medtroniclabs.uhis.db.entity.RiskFactorEntity
import org.medtroniclabs.uhis.db.entity.ShasthyaKormiEntity
import org.medtroniclabs.uhis.db.entity.ShasthyaKormiLinkedVillageEntity
import org.medtroniclabs.uhis.db.entity.ShasthyaShebikaEntity
import org.medtroniclabs.uhis.db.entity.ShasthyaShebikaLinkedVillageEntity
import org.medtroniclabs.uhis.db.entity.ShortageReasonEntity
import org.medtroniclabs.uhis.db.entity.SignsAndSymptomsEntity
import org.medtroniclabs.uhis.db.entity.SubVillageEntity
import org.medtroniclabs.uhis.db.entity.SymptomEntity
import org.medtroniclabs.uhis.db.entity.UnitMetricEntity
import org.medtroniclabs.uhis.db.entity.UserProfileEntity
import org.medtroniclabs.uhis.db.entity.VillageEntity

/**
 * See `docs/database_design.md` for the full schema design reference - entity catalog by
 * domain, DAO responsibilities, type converters, and the version-by-version migration history.
 */
@Database(
    entities = [
        HouseholdEntity::class, HouseholdMemberEntity::class, SignsAndSymptomsEntity::class, AssessmentEntity::class, MenuEntity::class,
        UserProfileEntity::class, VillageEntity::class, HealthFacilityEntity::class, ClinicalWorkflowEntity::class, FormEntity::class,
        ClinicalWorkflowConditionEntity::class,
        FollowUp::class, FollowUpCall::class, PregnancyDetail::class, ConsentForm::class,
        CulturesEntity::class,
        ChiefDomEntity::class, DistrictEntity::class,
        RiskFactorEntity::class, UnitMetricEntity::class,
        DosageFrequency::class,
        ShortageReasonEntity::class,
        LinkedVillageEntity::class,
        SubVillageEntity::class, ShasthyaShebikaEntity::class, ShasthyaShebikaLinkedVillageEntity::class,
        MemberAssessmentHistoryEntity::class, DiagnosisEntity::class,
        SymptomEntity::class, ShasthyaKormiEntity::class, ShasthyaKormiLinkedVillageEntity::class, DivisionEntity::class,
        ChildVisitDetail::class, MentalHealthEntity::class,
    ],
    version = 15,
    autoMigrations = [
        AutoMigration(1, 2),
        AutoMigration(2, 3),
        AutoMigration(4, 5),
        AutoMigration(6, 7),
    ],
)
@TypeConverters(OfflineStatusTypeConverter::class)
abstract class SpiceDataBase : RoomDatabase() {
    abstract fun householdDAO(): HouseholdDAO

    abstract fun memberDAO(): MemberDAO

    abstract fun assessmentDAO(): AssessmentDAO

    abstract fun metaDataDAO(): MetaDataDAO

    abstract fun followUpDao(): FollowUpDao

    abstract fun followUpCallsDao(): FollowUpCallsDao

    abstract fun pregnancyDetailDao(): PregnancyDetailDao

    abstract fun childVisitDetailDao(): ChildVisitDetailDao

    abstract fun consentFormDao(): ConsentFormDao

    abstract fun riskFactorDao(): RiskFactorDAO

    abstract fun shortageReasonDao(): ShortageReasonDao

    abstract fun memberAssessmentHistoryDao(): MemberAssessmentHistoryDao

    companion object {
        private const val DATABASE_NAME = "SpiceDataBase"

        @Volatile
        private var instance: SpiceDataBase? = null

        fun getInstance(context: Context): SpiceDataBase =
            instance ?: synchronized(this) {
                instance ?: buildDatabase(context).also { instance = it }
            }

        private fun buildDatabase(context: Context): SpiceDataBase {
            SqlCipherLibraryLoader.requireLoaded()
            val factory = SupportOpenHelperFactory(BuildConfig.ROOM_DB_ENCRYPTION_KEY.toByteArray(Charsets.UTF_8))
            val db = Room
                .databaseBuilder(
                    context.applicationContext,
                    SpiceDataBase::class.java,
                    DATABASE_NAME,
                ).addMigrations(SpiceDatabaseMigration.MIGRATION_3_4)
                .addMigrations(SpiceDatabaseMigration.MIGRATION_5_6)
                .addMigrations(SpiceDatabaseMigration.MIGRATION_7_8)
                .addMigrations(SpiceDatabaseMigration.MIGRATION_8_9)
                .addMigrations(SpiceDatabaseMigration.MIGRATION_9_10)
                .addMigrations(SpiceDatabaseMigration.MIGRATION_10_11)
                .addMigrations(SpiceDatabaseMigration.MIGRATION_11_12)
                .addMigrations(SpiceDatabaseMigration.MIGRATION_12_13)
                .addMigrations(SpiceDatabaseMigration.MIGRATION_13_14)
                .addMigrations(SpiceDatabaseMigration.MIGRATION_14_15)
            if (!BuildConfig.DEBUG) {
                db.openHelperFactory(factory)
            }

            return db.build()
        }
    }
}
