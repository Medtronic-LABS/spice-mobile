package org.medtroniclabs.uhis.db

import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.gson.Gson
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.medtroniclabs.uhis.app.analytics.db.AnalyticsRepository
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.data.UserSymptomsEntity
import org.medtroniclabs.uhis.data.offlinesync.model.Assessment
import org.medtroniclabs.uhis.db.dao.MetaDataDAO
import org.medtroniclabs.uhis.db.entity.FormEntity
import org.medtroniclabs.uhis.db.entity.MenuEntity
import org.medtroniclabs.uhis.db.entity.SignsAndSymptomsEntity
import org.medtroniclabs.uhis.db.entity.UnitMetricEntity
import org.medtroniclabs.uhis.db.local.RoomHelperImpl
import org.medtroniclabs.uhis.formgeneration.source.FormSourceLoader
import org.medtroniclabs.uhis.model.assessment.AssessmentMemberDetails
import org.medtroniclabs.uhis.network.ApiHelper
import org.medtroniclabs.uhis.repo.AssessmentRepository
import org.medtroniclabs.uhis.repo.MetaRepository
import org.medtroniclabs.uhis.repo.OfflineSyncRepository
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.FamilyPlanningMethods
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Proxy
import kotlin.coroutines.Continuation
import kotlin.coroutines.intrinsics.suspendCoroutineUninterceptedOrReturn

/**
 * A config pull writes every table inside one transaction (MetaRepository.getMetaDataInformation). If it
 * dies halfway, the menus, forms and symptoms from before the pull must all still be there, not a mix of
 * new menus with old forms.
 */
@RunWith(AndroidJUnit4::class)
class ConfigPullTransactionTest {
    private lateinit var db: SpiceDataBase
    private lateinit var dao: MetaDataDAO
    private lateinit var roomHelper: RoomHelperImpl
    private lateinit var repository: MetaRepository

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, SpiceDataBase::class.java).build()
        dao = db.metaDataDAO()
        val analyticsRepository = AnalyticsRepository(context)
        roomHelper = RoomHelperImpl(
            db.householdDAO(),
            db.memberDAO(),
            db.assessmentDAO(),
            dao,
            db.followUpDao(),
            db.followUpCallsDao(),
            db.pregnancyDetailDao(),
            db.consentFormDao(),
            db.riskFactorDao(),
            db.shortageReasonDao(),
            db.memberAssessmentHistoryDao(),
            db.childVisitDetailDao(),
            db,
            analyticsRepository,
        )
        val api = Proxy.newProxyInstance(ApiHelper::class.java.classLoader, arrayOf(ApiHelper::class.java)) { _, method, _ ->
            error("Unexpected network call: ${method.name}")
        } as ApiHelper
        repository = MetaRepository(context, api, roomHelper, analyticsRepository)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun menu(name: String) = MenuEntity(id = 0, menuId = name, name = name, displayOrder = 1)

    private fun form(type: String) = FormEntity(id = 0, formInput = "{}", formType = type)

    private fun unit(id: Long) =
        UnitMetricEntity(
            id = id,
            unit = "kg",
            type = "weight",
            displayOrder = 1,
            status = true,
            displayValue = "kg",
            isDefault = true,
            answerDependent = false,
            childExists = false,
        )

    /**
     * Exercises the repository's actual metadata save without exposing its private method in production.
     */
    private suspend fun saveFormMetadata(metadata: UserSymptomsEntity): Unit =
        suspendCoroutineUninterceptedOrReturn { continuation ->
            val method = MetaRepository::class.java.getDeclaredMethod(
                "saveFormMetadataInDb",
                UserSymptomsEntity::class.java,
                Continuation::class.java,
            )
            method.isAccessible = true
            try {
                method.invoke(repository, metadata, continuation)
            } catch (e: InvocationTargetException) {
                throw e.targetException
            }
        }

    @Test
    fun emptySymptoms_clearsOldSymptomsAndStillSavesOtherMetadata() =
        runBlocking {
            dao.insertSymptoms(listOf(SignsAndSymptomsEntity(_id = 1, symptom = "Old symptom", type = "ncd")))
            dao.insertUnitMetricList(listOf(unit(1)))
            val newUnit = unit(2)

            roomHelper.runInTransaction {
                saveFormMetadata(UserSymptomsEntity(symptoms = arrayListOf(), units = arrayListOf(newUnit)))
            }

            assertTrue(roomHelper.getSymptomListByType("ncd").isEmpty())
            assertEquals(listOf(newUnit), dao.getUnitList("weight"))
        }

    @Test
    fun nonEmptySymptoms_keepsSymptomsAndAllocatesFamilyPlanningHeadersAboveTheirIds() =
        runBlocking {
            val symptom = SignsAndSymptomsEntity(_id = 40, symptom = "Headache", type = "ncd")
            val method = SignsAndSymptomsEntity(_id = 7, symptom = "Pills", type = FamilyPlanningMethods, category = "Modern")

            roomHelper.runInTransaction {
                saveFormMetadata(UserSymptomsEntity(symptoms = arrayListOf(symptom, method)))
            }

            assertEquals(listOf(symptom), roomHelper.getSymptomListByType("ncd"))
            val familyPlanning = roomHelper.getSymptomListByType(FamilyPlanningMethods)
            assertEquals(setOf(7L, 41L), familyPlanning.map { it._id }.toSet())
            assertEquals("Modern", familyPlanning.single { it.isTitle }.symptom)
            assertEquals("Pills", familyPlanning.single { !it.isTitle }.symptom)
        }

    @Test
    fun interruptedPull_keepsEveryOldTable() {
        runBlocking {
            dao.replaceMenus(listOf(menu("OLD")))
            dao.replaceForms(listOf(form("OLD_FORM")))

            // New menus and forms are written, then the pull fails before it finishes.
            val threw =
                runCatching {
                    db.withTransaction {
                        dao.replaceMenus(listOf(menu("NEW")))
                        dao.replaceForms(listOf(form("NEW_FORM")))
                        error("process died mid-pull")
                    }
                }.isFailure

            assertTrue(threw)
            assertEquals(listOf("OLD"), dao.getMenus().map { it.name })
            assertEquals("{}", dao.getFormEntityOrNull("OLD_FORM")?.formInput)
            assertEquals(null, dao.getFormEntityOrNull("NEW_FORM")?.formInput)
        }
    }

    @Test
    fun completedPull_replacesEveryTable() {
        runBlocking {
            dao.replaceMenus(listOf(menu("OLD")))
            dao.replaceForms(listOf(form("OLD_FORM")))

            db.withTransaction {
                dao.replaceMenus(listOf(menu("NEW")))
                dao.replaceForms(listOf(form("NEW_FORM")))
            }

            assertEquals(listOf("NEW"), dao.getMenus().map { it.name })
            assertEquals(null, dao.getFormEntityOrNull("OLD_FORM")?.formInput)
            assertEquals("{}", dao.getFormEntityOrNull("NEW_FORM")?.formInput)
        }
    }

    @Test
    fun loaderReturnsTheCachedEntityOrAnUnversionedBundledEntity() =
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val input = CommonUtils.getStringFromAssets("family_planning_form.json", context.assets)
            val cached = FormEntity(
                id = 23,
                formInput = input,
                formType = "family_planning",
                workflowName = "Family Planning",
                clinicalWorkflowId = 100,
                version = 3,
            )
            dao.replaceForms(listOf(cached))

            val selected = FormSourceLoader.load("family_planning", "family_planning_form", context.assets, roomHelper)

            assertEquals(cached, selected)
            dao.replaceForms(listOf(cached.copy(formInput = """{"formLayout":[]}""", version = 4)))

            val fallback = FormSourceLoader.load("family_planning", "family_planning_form", context.assets, roomHelper)

            assertEquals(input, fallback.formInput)
            assertEquals("family_planning", fallback.formType)
            assertEquals(0L, fallback.id)
            assertNull(fallback.version)
            assertNull(fallback.workflowName)
            assertNull(fallback.clinicalWorkflowId)
            assertEquals(4L, dao.getFormEntityOrNull("family_planning")?.version)
        }

    @Test
    fun displayedFormVersionIsSavedAndUploadedAfterCacheRefresh() =
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val analytics = AnalyticsRepository(context)
            val assessments = AssessmentRepository(context, roomHelper, analytics)
            val input = context.assets
                .open("family_planning_form.json")
                .bufferedReader()
                .use { it.readText() }
            val initial = FormEntity(23, input, "family_planning", version = 1)
            dao.replaceForms(listOf(initial))
            val displayed = requireNotNull(assessments.getFormData("family_planning").data)
            assertEquals(1L, displayed.version)
            dao.replaceForms(listOf(initial.copy(version = 2)))
            // A new load gets the latest cache; the already displayed form still carries version 1.
            assertEquals(2L, requireNotNull(assessments.getFormData("family_planning").data).version)
            val saved = assessments.saveAssessment(
                resultData = "{\"familyPlanning\":{\"q1\":false}}",
                memberDetails = AssessmentMemberDetails(
                    name = "Version test",
                    gender = "female",
                    dateOfBirth = "1990-01-01",
                    villageId = "1",
                    subVillageId = "1",
                    householdLocalId = 0,
                    id = 2,
                ),
                menuId = "family_planning",
                referralResult = null,
                assessmentDaysMagnitude = 0,
                version = displayed.version,
            )
            assertTrue(saved.isSuccess())
            assessments.markAssessmentReadyToSync(requireNotNull(saved.data).id)
            val stored = roomHelper.getUnSyncedAssessmentByHHMId(2)
            assertEquals(1L, stored.single().version)
            db.openHelper.writableDatabase.execSQL(
                """
                INSERT INTO HouseholdMember (
                    id, name, date_of_birth, gender, isActive, latitude, longitude,
                    id_type, is_house_hold_head, fhir_id, sync_status, created_by, updated_at, created_at
                ) VALUES (2, 'Version test', '1990-01-01', 'female', 1, 0, 0,
                    'ID', 0, 'test-member', 'Synced', 1, 1000, 1000)
                """.trimIndent(),
            )
            val standalone = roomHelper.getOtherUnSyncedAssessments(listOf("-1")).single()
            assertEquals(stored.single().version, standalone.version)
            val api = Proxy.newProxyInstance(ApiHelper::class.java.classLoader, arrayOf(ApiHelper::class.java)) { _, method, _ ->
                error("Unexpected network call: ${method.name}")
            } as ApiHelper
            val sync = OfflineSyncRepository(api, roomHelper, analytics, repository)
            val upload: List<Assessment> = suspendCoroutineUninterceptedOrReturn { continuation ->
                val method = OfflineSyncRepository::class.java.getDeclaredMethod(
                    "convertEntityToRequest",
                    List::class.java,
                    Continuation::class.java,
                )
                method.isAccessible = true
                try {
                    method.invoke(sync, stored, continuation)
                } catch (e: InvocationTargetException) {
                    throw e.targetException
                }
            }
            val json = Gson().toJsonTree(upload.single()).asJsonObject
            assertEquals("FAMILY_PLANNING", json["assessmentType"].asString)
            assertEquals(1L, json["version"].asLong)
            assertEquals(false, json.has("formType"))
            assertEquals(false, json.has("answers"))
            assertEquals(false, json.has("definitionId"))
            assertEquals("{\"familyPlanning\":{\"q1\":false}}", json["assessmentDetails"].toString())
            assertEquals(2L, dao.getFormEntityOrNull("family_planning")?.version)
        }
}
