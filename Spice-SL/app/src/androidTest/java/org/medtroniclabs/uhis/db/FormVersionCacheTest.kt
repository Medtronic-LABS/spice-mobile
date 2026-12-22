package org.medtroniclabs.uhis.db

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.medtroniclabs.uhis.db.entity.FormEntity

@RunWith(AndroidJUnit4::class)
class FormVersionCacheTest {
    private lateinit var db: SpiceDataBase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, SpiceDataBase::class.java).build()
    }

    @After
    fun tearDown() = db.close()

    private fun form(
        version: Long,
        input: String = "version-$version",
    ) = FormEntity(
        id = 23,
        formInput = input,
        formType = "anc",
        version = version,
    )

    @Test
    fun syncReplacesTheCurrentFormAndVersion() =
        runBlocking {
            val dao = db.metaDataDAO()
            dao.replaceForms(listOf(form(1)))
            dao.replaceForms(listOf(form(2)))
            assertEquals(2L, dao.getFormEntityOrNull("anc")?.version)
            assertEquals("version-2", dao.getFormData("anc").formInput)
        }

    @Test
    fun serverResponseReplacesTheCacheWithoutLocalPublicationHistoryValidation() =
        runBlocking {
            val dao = db.metaDataDAO()
            dao.replaceForms(listOf(form(1)))
            dao.replaceForms(listOf(form(1, "changed")))
            assertEquals("changed", dao.getFormData("anc").formInput)
            assertEquals(1L, dao.getFormEntityOrNull("anc")?.version)
        }

    @Test
    fun aBatchIsSavedAsReceivedWithoutSelectingARevision() =
        runBlocking {
            val dao = db.metaDataDAO()
            dao.replaceForms(listOf(form(2).copy(id = 0), form(1).copy(id = 0)))
            assertEquals(setOf("version-2", "version-1"), dao.getNCDForm("anc", "unused").toSet())
        }

    @Test
    fun blankFormTypesAndNonpositiveVersionsDoNotRejectTheCacheRefresh() =
        runBlocking {
            val dao = db.metaDataDAO()
            dao.replaceForms(listOf(form(1)))
            dao.replaceForms(listOf(form(0).copy(id = 0, formType = ""), form(-1).copy(id = 0)))
            assertEquals(0L, dao.getFormEntityOrNull("")?.version)
            assertEquals(-1L, dao.getFormEntityOrNull("anc")?.version)
            assertEquals("version--1", dao.getFormData("anc").formInput)
        }

    @Test
    fun numberedServerVersionsCanReplaceLegacyTimestamps() =
        runBlocking {
            val dao = db.metaDataDAO()
            dao.replaceForms(listOf(form(1796890151543L)))
            dao.replaceForms(listOf(form(1)))
            assertEquals(1L, dao.getFormEntityOrNull("anc")?.version)
            assertEquals("version-1", dao.getFormData("anc").formInput)
        }

    @Test
    fun formTypesWithTheSameVersionRemainIndependent() =
        runBlocking {
            val dao = db.metaDataDAO()
            dao.replaceForms(listOf(form(1), form(1).copy(id = 24, formType = "pncMother", formInput = "mother")))
            assertEquals("version-1", dao.getFormData("anc").formInput)
            assertEquals("mother", dao.getFormData("pncMother").formInput)
        }

    @Test
    fun missingVersionKeepsLegacyFormsUsable() =
        runBlocking {
            val dao = db.metaDataDAO()
            dao.replaceForms(listOf(form(1).copy(version = null)))
            assertEquals("version-1", dao.getFormData("anc").formInput)
            assertEquals(null, dao.getFormEntityOrNull("anc")?.version)
        }
}
