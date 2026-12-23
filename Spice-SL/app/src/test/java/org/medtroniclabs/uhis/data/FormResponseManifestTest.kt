package org.medtroniclabs.uhis.data

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** UHIS-3216: the form-data response carries workflow manifests; an older server simply omits them. */
class FormResponseManifestTest {
    private val gson = Gson()

    @Test
    fun manifestsAreParsedAndUnknownKeysDoNotFail() {
        val json =
            """
            {"id":1,"workflowManifests":[
              {"clinicalWorkflowId":7,"manifestVersion":1,"extra":"ignored",
               "manifest":{"slug":"ncd","roles":{"tile":["SK"]},"futureKey":{"a":1}}}
            ]}
            """.trimIndent()

        val manifest = gson.fromJson(json, FormResponse::class.java).workflowManifests!!.single()

        assertEquals(7L, manifest.clinicalWorkflowId)
        assertEquals(1, manifest.manifestVersion)
        assertEquals("ncd", manifest.manifest!!.get("slug").asString)
        // Stored as JSON text in Room, and must round-trip.
        assertEquals(manifest.manifest, gson.fromJson(manifest.manifest.toString(), com.google.gson.JsonObject::class.java))
    }

    @Test
    fun responseWithoutManifestsStillParses() {
        assertNull(gson.fromJson("""{"id":1}""", FormResponse::class.java).workflowManifests)
    }
}
