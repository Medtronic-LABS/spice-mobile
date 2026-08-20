package org.medtroniclabs.uhis.data.offlinesync

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.medtroniclabs.uhis.data.offlinesync.model.HouseHoldMember

/**
 * Download/login must accept server members with null dateOfBirth without Gson/NPE issues.
 * Blank-age create/submit is intentionally not covered here.
 *
 * Avoid calling [HouseHoldMember.toHouseholdMemberEntity] here — BaseEntity needs Android prefs.
 */
class MemberDownloadNullDobTest {
    private val gson = Gson()

    @Test
    fun gsonMember_withNullDateOfBirth_deserializesWithoutCrash() {
        val json =
            """
            {
              "referenceId": "70ebfa3d-9e97-4e41-8a04-5a3c027d2970",
              "id": "838893",
              "name": "hp member",
              "dateOfBirth": null,
              "gender": "female",
              "village": "KAKINA",
              "villageId": 23,
              "createdAt": 1785412868053,
              "updatedAt": 1785412868053,
              "householdId": "838897",
              "isActive": true
            }
            """.trimIndent()

        val member = gson.fromJson(json, HouseHoldMember::class.java)

        assertNull(member.dateOfBirth)
        assertEquals("hp member", member.name)
        assertEquals("female", member.gender)
        assertEquals(23L, member.villageId)
    }
}
