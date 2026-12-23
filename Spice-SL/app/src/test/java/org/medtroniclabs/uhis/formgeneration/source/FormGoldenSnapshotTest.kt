package org.medtroniclabs.uhis.formgeneration.source

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medtroniclabs.uhis.db.entity.FormEntity
import org.medtroniclabs.uhis.formgeneration.model.FormResponse
import java.io.File

/**
 * Golden snapshot harness (UHIS-3404). For each of the 17 forms, the copy the server will hold (the baseline built
 * by `scripts/form-baseline` in user-service, copied to `src/test/resources/formBaseline`) must give the same form as the
 * bundled asset: the same fields, in the same order, that the app reads exactly the same way. A form is switched
 * to the server only after its test here passes, and stays green as long as the copy does not drift.
 *
 * The server copy differs from the bundled one in two keys only (`fieldName`, `isNeededDefault`), which the
 * app ignores.
 */
class FormGoldenSnapshotTest {
    private val assets = File("src/main/assets")
    private val gson = Gson()
    private val ignoredKeys = setOf("fieldName", "isNeededDefault")

    private fun golden(asset: String): String {
        val stream = checkNotNull(javaClass.classLoader.getResourceAsStream("formBaseline/$asset.json")) {
            "no golden copy of $asset; run scripts/form-baseline/generate_baseline.py and copy it here"
        }
        return stream.bufferedReader().use { it.readText() }
    }

    private fun bundled(asset: String): String = File(assets, "$asset.json").readText()

    private fun fieldsOf(json: String) =
        JsonParser
            .parseString(json)
            .asJsonObject
            .getAsJsonArray("formLayout")
            .map { it.asJsonObject }

    private fun withoutIgnored(field: JsonObject): JsonObject {
        val copy = field.deepCopy()
        ignoredKeys.forEach { copy.remove(it) }
        return copy
    }

    @Test
    fun everyFormHasAGoldenCopy() {
        val expected = FormSourcePolicy.bundledAssetOf.values.toSet()
        val found = checkNotNull(javaClass.classLoader.getResource("formBaseline"))
            .let { File(it.toURI()) }
            .listFiles { file -> file.extension == "json" }!!
            .map { it.nameWithoutExtension }
            .toSet()
        assertEquals(expected, found)
    }

    @Test
    fun theServerCopyHasTheSameFieldsInTheSameOrderAsTheBundledForm() {
        FormSourcePolicy.bundledAssetOf.forEach { (key, asset) ->
            val bundledFields = fieldsOf(bundled(asset))
            val goldenFields = fieldsOf(golden(asset))
            assertEquals("$key field count", bundledFields.size, goldenFields.size)
            assertEquals(
                "$key field ids and order",
                bundledFields.map { it.get("id").asString },
                goldenFields.map { it.get("id").asString },
            )
        }
    }

    @Test
    fun everyFieldIsIdenticalExceptForTheTwoBaselineKeys() {
        FormSourcePolicy.bundledAssetOf.forEach { (key, asset) ->
            val bundledFields = fieldsOf(bundled(asset))
            val goldenFields = fieldsOf(golden(asset))
            bundledFields.zip(goldenFields).forEach { (b, g) ->
                assertEquals("$key / ${b.get("id").asString}", withoutIgnored(b), withoutIgnored(g))
            }
        }
    }

    @Test
    fun theAppReadsTheServerCopyExactlyAsItReadsTheBundledForm() {
        FormSourcePolicy.bundledAssetOf.forEach { (key, asset) ->
            val fromBundled = gson.fromJson(bundled(asset), FormResponse::class.java)
            val fromGolden = gson.fromJson(golden(asset), FormResponse::class.java)
            assertEquals("$key", fromBundled.formLayout, fromGolden.formLayout)
        }
    }

    @Test
    fun theResolverAcceptsEveryGoldenCopyAsASafeReplacement() {
        FormSourcePolicy.bundledAssetOf.forEach { (key, asset) ->
            assertNull("$key", FormSourceResolver.problemWith(golden(asset), bundled(asset)))
        }
    }

    @Test
    fun everyFormSwitchedToTheServerIsRenderedFromItsGoldenCopy() {
        // the real policy with the real golden copy standing in for the server: no form may fall back
        FormSourcePolicy.serverFormKeys().forEach { key ->
            val asset = checkNotNull(FormSourcePolicy.bundledAssetOf[key])
            val resolved = kotlinx.coroutines.runBlocking {
                FormSourceResolver.resolve(
                    formType = key,
                    sourceOf = FormSourcePolicy::sourceOf,
                    bundled = { bundled(asset) },
                    server = { FormEntity(1, golden(asset), key, version = 3) },
                )
            }
            assertEquals(key, FormSource.SERVER, resolved.source)
            assertNull(key, resolved.fallbackReason)
            assertEquals(key, golden(asset), resolved.form.formInput)
            assertEquals(key, 3L, resolved.form.version)
        }
    }

    @Test
    fun theBaselineKeysAreOnlyAddedAndNothingElseIsLost() {
        FormSourcePolicy.bundledAssetOf.forEach { (key, asset) ->
            fieldsOf(bundled(asset)).zip(fieldsOf(golden(asset))).forEach { (b, g) ->
                assertTrue("$key / ${b.get("id").asString}", g.keySet().containsAll(b.keySet()))
            }
        }
    }
}
