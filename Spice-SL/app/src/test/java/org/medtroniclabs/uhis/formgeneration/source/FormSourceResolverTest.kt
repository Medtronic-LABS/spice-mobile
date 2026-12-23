package org.medtroniclabs.uhis.formgeneration.source

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.medtroniclabs.uhis.db.entity.FormEntity

/**
 * UHIS-3404: the server copy of a form is used only when the form is switched to the server and the copy is safe;
 * in every other case the bundled copy is rendered.
 */
class FormSourceResolverTest {
    private val bundled = """{"formLayout":[
        {"id":"general","viewType":"CardView","title":"General"},
        {"id":"weight","viewType":"EditText","family":"general","title":"Weight"},
        {"id":"height","viewType":"EditText","family":"general","title":"Height"}]}"""

    private val serverSame = """{"time":9,"formLayout":[
        {"id":"general","viewType":"CardView","title":"General"},
        {"id":"weight","viewType":"EditText","family":"general","title":"Body weight","titleCulture":"ওজন"},
        {"id":"height","viewType":"EditText","family":"general","title":"Height"}]}"""

    private var bundledReads = 0
    private var serverReads = 0
    private val fallbacks = mutableListOf<Pair<String, String>>()

    private fun resolve(
        source: FormSource,
        server: suspend () -> String?,
    ): ResolvedForm =
        runBlocking {
            FormSourceResolver.resolve(
                formType = "anc",
                sourceOf = { source },
                bundled = {
                    bundledReads++
                    bundled
                },
                server = {
                    serverReads++
                    server()?.let { FormEntity(23, it, "anc", workflowName = "RMNCH", clinicalWorkflowId = 4, version = 3) }
                },
                onFallback = { key, reason -> fallbacks += key to reason },
            )
        }

    @Test
    fun aBundledFormIsReturnedAsIsAndTheServerIsNeverRead() {
        val resolved = resolve(FormSource.BUNDLED) { serverSame }

        assertEquals(bundled, resolved.form.formInput)
        assertEquals("anc", resolved.form.formType)
        assertEquals(0L, resolved.form.id)
        assertNull(resolved.form.version)
        assertEquals(FormSource.BUNDLED, resolved.source)
        assertNull(resolved.fallbackReason)
        assertEquals(0, serverReads)
        assertTrue(fallbacks.isEmpty())
    }

    @Test
    fun aSafeServerCopyIsUsedEvenWhenAdminChangedTextInsideFields() {
        val resolved = resolve(FormSource.SERVER) { serverSame }

        assertEquals(serverSame, resolved.form.formInput)
        assertEquals(23L, resolved.form.id)
        assertEquals("RMNCH", resolved.form.workflowName)
        assertEquals(4L, resolved.form.clinicalWorkflowId)
        assertEquals(3L, resolved.form.version)
        assertEquals(FormSource.SERVER, resolved.source)
        assertNull(resolved.fallbackReason)
        assertTrue(fallbacks.isEmpty())
    }

    @Test
    fun aServerCopyWithExtraFieldsIsStillUsed() {
        val extra = serverSame.replace("]}", """,{"id":"bmi","viewType":"EditText"}]}""")
        assertEquals(FormSource.SERVER, resolve(FormSource.SERVER) { extra }.source)
    }

    @Test
    fun noServerCopyFallsBackToTheBundledCopy() {
        for (missing in listOf(null, "", "   ")) {
            val resolved = resolve(FormSource.SERVER) { missing }
            assertEquals(bundled, resolved.form.formInput)
            assertNull(resolved.form.version)
            assertEquals(FormSource.BUNDLED, resolved.source)
            assertEquals("no server copy", resolved.fallbackReason)
        }
        assertEquals(3, fallbacks.size)
        assertEquals("anc", fallbacks.first().first)
    }

    @Test
    fun aDamagedOrEmptyServerCopyFallsBack() {
        val damaged = mapOf(
            "{not json" to "not a form",
            "[1,2]" to "not a form",
            """{"time":1}""" to "not a form",
            """{"formLayout":"x"}""" to "not a form",
            """{"formLayout":[]}""" to "no fields",
        )
        damaged.forEach { (json, reason) ->
            val resolved = resolve(FormSource.SERVER) { json }
            assertEquals(json, FormSource.BUNDLED, resolved.source)
            assertEquals(bundled, resolved.form.formInput)
            assertNull(resolved.form.version)
            assertTrue(json, resolved.fallbackReason!!.contains(reason))
        }
    }

    @Test
    fun aServerCopyThatLostAFieldFallsBackAndNamesIt() {
        val lost = serverSame.replace(
            """,
        {"id":"height","viewType":"EditText","family":"general","title":"Height"}""",
            "",
        )
        val resolved = resolve(FormSource.SERVER) { lost }

        assertEquals(FormSource.BUNDLED, resolved.source)
        assertTrue(resolved.fallbackReason!!.contains("missing fields"))
        assertTrue(resolved.fallbackReason!!.contains("height"))
    }

    @Test
    fun aServerCopyThatChangesAViewTypeFallsBack() {
        val retyped = serverSame.replace(""""id":"weight","viewType":"EditText"""", """"id":"weight","viewType":"Spinner"""")
        val resolved = resolve(FormSource.SERVER) { retyped }

        assertEquals(FormSource.BUNDLED, resolved.source)
        assertTrue(resolved.fallbackReason!!.contains("weight"))
    }

    @Test
    fun aFailingServerReadFallsBack() {
        val resolved = resolve(FormSource.SERVER) { error("database closed") }

        assertEquals(bundled, resolved.form.formInput)
        assertNull(resolved.form.version)
        assertEquals(FormSource.BUNDLED, resolved.source)
        assertTrue(resolved.fallbackReason!!.contains("IllegalStateException"))
    }

    @Test
    fun cancellationIsNotSwallowed() {
        try {
            resolve(FormSource.SERVER) { throw CancellationException("cancelled") }
            fail("expected the cancellation to propagate")
        } catch (e: CancellationException) {
            assertFalse(fallbacks.isNotEmpty())
        }
    }

    @Test
    fun theBundledCopyIsAlwaysRead() {
        resolve(FormSource.SERVER) { serverSame }
        assertEquals(1, bundledReads)
    }
}
