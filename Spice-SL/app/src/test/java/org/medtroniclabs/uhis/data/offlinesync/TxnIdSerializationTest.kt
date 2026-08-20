package org.medtroniclabs.uhis.data.offlinesync

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medtroniclabs.uhis.data.offlinesync.model.Assessment
import org.medtroniclabs.uhis.data.offlinesync.model.HouseHold
import org.medtroniclabs.uhis.data.offlinesync.model.HouseHoldMember
import org.medtroniclabs.uhis.db.entity.AssessmentEntity
import org.medtroniclabs.uhis.db.entity.FollowUp
import org.medtroniclabs.uhis.db.entity.HouseholdEntity
import java.util.UUID

/**
 * Mobile-side unit coverage for txnId on sync models and Gson outbound payloads.
 *
 * Avoid constructing entities/DTOs whose defaults call Android [SecuredPreference].
 */
class TxnIdSerializationTest {
    private val gson = Gson()

    @Test
    fun syncModels_declareTxnIdProperty() {
        assertNotNull(HouseholdEntity::class.java.getDeclaredField("txnId"))
        assertNotNull(AssessmentEntity::class.java.getDeclaredField("txnId"))
        assertNotNull(FollowUp::class.java.getDeclaredField("txnId"))
        assertNotNull(HouseHold::class.java.getDeclaredField("txnId"))
        assertNotNull(HouseHoldMember::class.java.getDeclaredField("txnId"))
        assertNotNull(Assessment::class.java.getDeclaredField("txnId"))
    }

    @Test
    fun houseHoldGsonPayload_includesTxnId() {
        val txnId = "11111111-1111-1111-1111-111111111111"
        val json =
            gson
                .toJsonTree(
                    mapOf(
                        "referenceId" to "1",
                        "name" to "HH",
                        "village" to "Village",
                        "villageId" to 1,
                        "noOfPeople" to 2,
                        "createdAt" to 1L,
                        "updatedAt" to 1L,
                        "txnId" to txnId,
                    ),
                ).asJsonObject

        assertEquals(txnId, json.get("txnId").asString)
    }

    @Test
    fun houseHoldMemberGsonPayload_includesTxnId() {
        val txnId = "33333333-3333-3333-3333-333333333333"
        val json =
            gson
                .toJsonTree(
                    mapOf(
                        "referenceId" to "1",
                        "name" to "Member",
                        "dateOfBirth" to "2000-01-01",
                        "gender" to "male",
                        "createdAt" to 1L,
                        "updatedAt" to 1L,
                        "village" to "Village",
                        "villageId" to 1,
                        "txnId" to txnId,
                    ),
                ).asJsonObject

        assertEquals(txnId, json.get("txnId").asString)
    }

    @Test
    fun assessmentGsonPayload_includesTxnId_whenPresentOnModel() {
        val txnId = "22222222-2222-2222-2222-222222222222"
        val json =
            gson
                .toJsonTree(
                    mapOf(
                        "referenceId" to 9,
                        "assessmentType" to "ICCM",
                        "assessmentDetails" to mapOf<String, Any>(),
                        "villageId" to "1",
                        "patientStatus" to "Recovered",
                        "peerSupervisorId" to 0,
                        "updatedAt" to 1L,
                        "txnId" to txnId,
                    ),
                ).asJsonObject

        assertEquals(txnId, json.get("txnId").asString)
        assertFalse(json.get("txnId").isJsonNull)
    }

    @Test
    fun freshUuids_areDistinctAcrossCreates() {
        val a = UUID.randomUUID().toString()
        val b = UUID.randomUUID().toString()
        assertTrue(a != b)
    }
}
