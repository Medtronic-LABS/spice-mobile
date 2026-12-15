package org.medtroniclabs.uhis.repo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medtroniclabs.uhis.data.model.FilterModel
import org.medtroniclabs.uhis.data.model.PatientListResModel
import org.medtroniclabs.uhis.data.offlinesync.model.FollowUpCallStatus
import org.medtroniclabs.uhis.ui.followup.FollowUpDefinedParams

class TeleSupportCallRulesTest {
    private fun card(
        id: Long,
        retryAttempts: Int? = 0,
        encounterId: String? = "enc-$id",
    ) = PatientListResModel(
        id = id,
        initialReview = false,
        firstName = "Rahima",
        lastName = "Begum",
        retryAttempts = retryAttempts,
        encounterId = encounterId,
    )

    private fun call(
        id: Long,
        total: Int,
        status: FollowUpCallStatus? = FollowUpCallStatus.UNSUCCESSFUL,
        deceased: Boolean = false,
        wrongNumber: Boolean = false,
        encounterId: String? = "enc-$id",
    ) = TeleSupportCallState(id.toString(), encounterId, total, status, deceased, wrongNumber)

    @Test
    fun `server total is used as is, otherwise today's stored total plus this call`() {
        assertEquals(2, totalAttemptsAfterCall(serverTotalAttempts = 2, storedTotalToday = null))
        assertEquals(2, totalAttemptsAfterCall(serverTotalAttempts = 2, storedTotalToday = 5))
        assertEquals(3, totalAttemptsAfterCall(serverTotalAttempts = null, storedTotalToday = 2))
        assertEquals(1, totalAttemptsAfterCall(serverTotalAttempts = null, storedTotalToday = null))
    }

    @Test
    fun `remaining attempts never go below zero`() {
        assertEquals(2, remainingAttempts(totalAttempts = 1, maxAttempts = 3))
        assertEquals(0, remainingAttempts(totalAttempts = 3, maxAttempts = 3))
        assertEquals(0, remainingAttempts(totalAttempts = 5, maxAttempts = 3))
    }

    @Test
    fun `call status maps to the filter values`() {
        assertEquals("SUCCESSFUL", callStatusFilterValue(callStatusOf("SUCCESSFUL")))
        assertEquals("UN_SUCCESSFUL", callStatusFilterValue(callStatusOf("UNSUCCESSFUL")))
        assertEquals("UN_SUCCESSFUL", callStatusFilterValue(callStatusOf("WRONG_NUMBER")))
        assertEquals(FollowUpCallStatus.UNSUCCESSFUL, callStatusOf(null))
    }

    @Test
    fun `only the Died reason marks a member deceased`() {
        assertTrue(isDeceasedReason("Died"))
        assertFalse(isDeceasedReason("Long Distance"))
        assertFalse(isDeceasedReason(null))
    }

    @Test
    fun `days since last call of a member called today only matches less than 10`() {
        val lessThan10 = FilterModel(daysSinceLastCall = FollowUpDefinedParams.DAYS_SINCE_LAST_CALL_LT_10)
        val equal10 = FilterModel(daysSinceLastCall = FollowUpDefinedParams.DAYS_SINCE_LAST_CALL_EQ_10)
        val greater10 = FilterModel(daysSinceLastCall = FollowUpDefinedParams.DAYS_SINCE_LAST_CALL_GT_10)
        assertTrue(matchesCallFilters(2, FollowUpCallStatus.UNSUCCESSFUL, lessThan10))
        assertFalse(matchesCallFilters(2, FollowUpCallStatus.UNSUCCESSFUL, equal10))
        assertFalse(matchesCallFilters(2, FollowUpCallStatus.UNSUCCESSFUL, greater10))
    }

    @Test
    fun `remaining attempts and call status filters use today's call`() {
        val threeLeft = FilterModel(remainingAttempts = listOf(3))
        val successful = FilterModel(callStatus = "SUCCESSFUL")
        assertFalse(matchesCallFilters(2, FollowUpCallStatus.UNSUCCESSFUL, threeLeft))
        assertTrue(matchesCallFilters(3, FollowUpCallStatus.UNSUCCESSFUL, threeLeft))
        assertFalse(matchesCallFilters(2, FollowUpCallStatus.UNSUCCESSFUL, successful))
        assertTrue(matchesCallFilters(2, FollowUpCallStatus.SUCCESSFUL, successful))
        assertTrue(matchesCallFilters(2, FollowUpCallStatus.UNSUCCESSFUL, null))
    }

    @Test
    fun `called member gets remaining attempts after today's calls`() {
        val result = applyTeleSupportCalls(
            page = listOf(card(1, retryAttempts = 3), card(2, retryAttempts = 0)),
            calls = listOf(call(1, total = 1, status = FollowUpCallStatus.SUCCESSFUL)),
            filter = null,
            maxAttempts = 3,
        )
        assertEquals(0, result.removedCount)
        val called = result.items.first { it.id == 1L }
        assertEquals(2, called.retryAttempts)
        assertEquals(card(2), result.items.first { it.id == 2L })
    }

    @Test
    fun `called member's call button is enabled even if the server still shows a call open`() {
        val result = applyTeleSupportCalls(
            page = listOf(card(1).copy(callInitiated = true), card(2).copy(callInitiated = true)),
            calls = listOf(call(1, total = 1, status = FollowUpCallStatus.SUCCESSFUL)),
            filter = null,
            maxAttempts = 3,
        )
        assertFalse(result.items.first { it.id == 1L }.callInitiated)
        assertTrue(result.items.first { it.id == 2L }.callInitiated)
    }

    @Test
    fun `exhausted, deceased and filtered-out members are dropped`() {
        val result = applyTeleSupportCalls(
            page = listOf(card(1), card(2), card(3), card(4)),
            calls = listOf(
                call(1, total = 3),
                call(2, total = 1, deceased = true),
                call(3, total = 1),
            ),
            filter = FilterModel(remainingAttempts = listOf(3)),
            maxAttempts = 3,
        )
        assertEquals(3, result.removedCount)
        assertEquals(listOf(4L), result.items.map { it.id })
    }

    @Test
    fun `wrong number members are dropped even with attempts left`() {
        val result = applyTeleSupportCalls(
            page = listOf(card(1), card(2)),
            calls = listOf(call(1, total = 1, wrongNumber = true)),
            filter = null,
            maxAttempts = 3,
        )
        assertEquals(1, result.removedCount)
        assertEquals(listOf(2L), result.items.map { it.id })
    }

    @Test
    fun `members not in the page are never added`() {
        val result = applyTeleSupportCalls(
            page = listOf(card(1)),
            calls = listOf(call(9, total = 1)),
            filter = null,
            maxAttempts = 3,
        )
        assertEquals(listOf(1L), result.items.map { it.id })
        assertEquals(0, result.removedCount)
    }

    @Test
    fun `a call applies only to the card of its encounter`() {
        val result = applyTeleSupportCalls(
            page = listOf(card(1, retryAttempts = 3, encounterId = "enc-new")),
            calls = listOf(call(1, total = 3, encounterId = "enc-old")),
            filter = null,
            maxAttempts = 3,
        )
        assertEquals(0, result.removedCount)
        assertEquals(card(1, retryAttempts = 3, encounterId = "enc-new"), result.items.single())
    }

    @Test
    fun `only remaining attempts, call status and days since last call count as call filters`() {
        assertFalse(hasCallFilter(null))
        assertFalse(hasCallFilter(FilterModel(remainingAttempts = emptyList(), callStatus = "", daysSinceLastCall = "")))
        assertFalse(hasCallFilter(FilterModel(patientType = "uncontrolled", upazilaIds = listOf(1L))))
        assertTrue(hasCallFilter(FilterModel(remainingAttempts = listOf(2))))
        assertTrue(hasCallFilter(FilterModel(callStatus = "SUCCESSFUL")))
        assertTrue(hasCallFilter(FilterModel(daysSinceLastCall = FollowUpDefinedParams.DAYS_SINCE_LAST_CALL_LT_10)))
    }

    @Test
    fun `called ids sent are the members who match the call filters on the device`() {
        val calls = listOf(
            call(900004269197, total = 1),
            call(2, total = 2),
            call(3, total = 3),
            call(4, total = 1, deceased = true),
            call(5, total = 1, wrongNumber = true),
            call(900004269197, total = 1, encounterId = "enc-other"),
        )
        assertEquals(
            listOf(900004269197L),
            todayCalledIdsMatching(calls, FilterModel(remainingAttempts = listOf(2)), maxAttempts = 3),
        )
        assertEquals(
            listOf(900004269197L, 2L),
            todayCalledIdsMatching(calls, FilterModel(callStatus = "UN_SUCCESSFUL"), maxAttempts = 3),
        )
        assertEquals(
            emptyList<Long>(),
            todayCalledIdsMatching(calls, FilterModel(daysSinceLastCall = FollowUpDefinedParams.DAYS_SINCE_LAST_CALL_EQ_10), maxAttempts = 3),
        )
    }
}
