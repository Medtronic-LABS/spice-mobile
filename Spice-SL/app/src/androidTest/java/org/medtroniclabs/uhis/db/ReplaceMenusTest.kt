package org.medtroniclabs.uhis.db

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.medtroniclabs.uhis.db.dao.MetaDataDAO
import org.medtroniclabs.uhis.db.entity.MenuEntity

/** [MetaDataDAO.replaceMenus] must swap the menu atomically: a failed insert keeps the old menu. */
@RunWith(AndroidJUnit4::class)
class ReplaceMenusTest {
    private lateinit var db: SpiceDataBase
    private lateinit var dao: MetaDataDAO

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, SpiceDataBase::class.java).build()
        dao = db.metaDataDAO()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun menu(
        name: String,
        order: Int,
    ) = MenuEntity(
        id = 0,
        menuId = name,
        name = name,
        displayOrder = order,
    )

    @Test
    fun replaceMenus_swapsOldMenusForNew() {
        runBlocking {
            dao.replaceMenus(listOf(menu("A", 1), menu("B", 2)))
            dao.replaceMenus(listOf(menu("C", 1)))
            assertEquals(listOf("C"), dao.getMenus().map { it.name })
        }
    }

    @Test
    fun replaceMenus_rollsBackDeleteWhenInsertFails() {
        runBlocking {
            dao.replaceMenus(listOf(menu("A", 1), menu("B", 2)))
            // `name` is non-null in Kotlin; nulling it via reflection makes the insert throw mid-transaction.
            val nameField = MenuEntity::class.java.getDeclaredField("name")
            nameField.isAccessible = true
            val bad = menu("X", 1)
            nameField.set(bad, null)
            val threw = runCatching { dao.replaceMenus(listOf(menu("C", 1), bad)) }.isFailure
            assertTrue(threw)
            assertEquals(listOf("A", "B"), dao.getMenus().map { it.name })
        }
    }
}
