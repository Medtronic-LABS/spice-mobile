package org.medtroniclabs.uhis.formgeneration.source

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.medtroniclabs.uhis.data.offlinesync.model.Assessment
import org.medtroniclabs.uhis.data.offlinesync.model.HouseHold
import org.medtroniclabs.uhis.data.offlinesync.model.HouseHoldMember
import org.medtroniclabs.uhis.db.entity.FormEntity

class FormVersionTest {
    private val gson = Gson()

    @Test
    fun registrationPayloadKeepsFormVersionSeparateFromTheFhirRecordVersion() {
        val household = gson.fromJson(
            """{"referenceId":"1","version":"record-v7","formVersion":3,
                "householdMembers":[{"referenceId":"2","version":"record-v9","formVersion":4}]}""",
            HouseHold::class.java,
        )
        val json = gson.toJsonTree(household).asJsonObject
        assertEquals("record-v7", json["version"].asString)
        assertEquals(3L, json["formVersion"].asLong)
        val member = json["householdMembers"].asJsonArray[0].asJsonObject
        assertEquals("record-v9", member["version"].asString)
        assertEquals(4L, member["formVersion"].asLong)
    }

    @Test
    fun externalMemberHasItsOwnTopLevelFormVersion() {
        val external = gson.fromJson(
            """{"referenceId":"3","householdReferenceId":null,"version":"record-v2","formVersion":8}""",
            HouseHoldMember::class.java,
        )
        val json = gson.toJsonTree(external).asJsonObject
        assertEquals(8L, json["formVersion"].asLong)
        assertEquals("record-v2", json["version"].asString)
        assertFalse(json.has("encounter"))
    }

    @Test
    fun legacyRegistrationDoesNotInventAFormVersion() {
        val household = gson.fromJson("""{"referenceId":"1","version":"record-v7"}""", HouseHold::class.java)
        val member = gson.fromJson("""{"referenceId":"2","version":"record-v9"}""", HouseHoldMember::class.java)
        assertNull(household.formVersion)
        assertNull(member.formVersion)
        assertFalse(gson.toJsonTree(household).asJsonObject.has("formVersion"))
        assertFalse(gson.toJsonTree(member).asJsonObject.has("formVersion"))
    }

    @Test
    fun outboundAssessmentCarriesOnlyTheVersionNextToItsAssessmentType() {
        val record = gson.fromJson(
            """{"assessmentType":"ANC","version":3,"assessmentDetails":{"anc":{"weight":55}}}""",
            Assessment::class.java,
        )
        val json = gson.toJsonTree(record).asJsonObject
        assertEquals("ANC", json["assessmentType"].asString)
        assertEquals(3L, json["version"].asLong)
        assertFalse(json.has("formType"))
        assertFalse(json.has("answers"))
        assertFalse(json.has("definitionId"))
    }

    @Test
    fun onlyTheCachedFormRowCanSupplyTheVersion() {
        val json = """{"version":999,"formLayout":[]}"""
        val cached = FormEntity(1, json, "anc", version = 3)
        val server = cached.toFormResponse()
        assertEquals(3L, server.version)
        assertEquals(json, cached.formInput)
        val legacy = cached.copy(version = null).toFormResponse()
        assertNull(legacy.version)
    }

    @Test
    fun aJsonVersionWithTheWrongTypeDoesNotAffectTheRowVersionOrParsing() {
        val json = """{"version":{"unexpected":true},"formLayout":[]}"""
        val form = FormEntity(1, json, "anc", version = 3)
        assertEquals(3L, form.toFormResponse().version)
        assertNull(form.copy(version = null).toFormResponse().version)
    }

    @Test
    fun serverVersionIsPreservedWithoutClockBasedFormatDetection() {
        val json = """{"formLayout":[]}"""
        val cached = FormEntity(1, json, "pncMother", version = 1796890151543L)
        val rendered = cached.toFormResponse()
        assertEquals(1796890151543L, rendered.version)
    }
}
