package org.medtroniclabs.uhis.db.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medtroniclabs.uhis.db.entity.MemberAssessmentHistoryEntity

class AssessmentHistoryResolverTest {
    private fun row(
        memberFhirId: String? = null,
        memberId: Long? = null,
        visitDate: String? = "2026-01-01T00:00:00+00:00",
        serviceProvided: String? = "ANC",
        encounterId: String? = null,
        id: Long = 0,
    ) = MemberAssessmentHistoryEntity(
        id = id,
        memberFhirId = memberFhirId,
        memberId = memberId,
        visitDate = visitDate,
        serviceProvided = serviceProvided,
        encounterId = encounterId,
        latestVisit = true,
        referralStatus = null,
        referralReason = null,
    )

    @Test
    fun resolve_stampsMemberId_fromFhirId() {
        val incoming = row(memberFhirId = "fhir-1")
        val result = AssessmentHistoryResolver.resolve(
            history = listOf(incoming),
            memberIdByFhirId = mapOf("fhir-1" to 42L),
            existingByEncounterId = emptyMap(),
            existingCandidatesForFallback = emptyList(),
        )
        assertEquals(42L, result.single().memberId)
        assertEquals(0L, result.single().id)
    }

    @Test
    fun resolve_encounterIdMatch_takesPrecedenceAndKeepsExistingRowId() {
        val incoming = row(memberFhirId = "fhir-1", encounterId = "enc-1")
        val existing = row(id = 99, encounterId = "enc-1")
        val result = AssessmentHistoryResolver.resolve(
            history = listOf(incoming),
            memberIdByFhirId = mapOf("fhir-1" to 42L),
            existingByEncounterId = mapOf("enc-1" to existing),
            // Deliberately non-empty and matching, to prove encounterId wins over the fallback.
            existingCandidatesForFallback = listOf(row(memberFhirId = "fhir-1", id = 7)),
        )
        assertEquals(99L, result.single().id)
        assertEquals(42L, result.single().memberId)
    }

    @Test
    fun resolve_fallbackMatch_byMemberFhirId_whenNoEncounterId() {
        val incoming = row(memberFhirId = "fhir-1", visitDate = "2026-02-01T00:00:00+00:00", serviceProvided = "ANC")
        val existing = row(memberFhirId = "fhir-1", visitDate = "2026-02-01T00:00:00+00:00", serviceProvided = "anc", id = 7)
        val result = AssessmentHistoryResolver.resolve(
            history = listOf(incoming),
            memberIdByFhirId = mapOf("fhir-1" to 42L),
            existingByEncounterId = emptyMap(),
            existingCandidatesForFallback = listOf(existing),
        )
        assertEquals(7L, result.single().id)
    }

    @Test
    fun resolve_fallbackMatch_byResolvedMemberId_whenCandidateHasNoFhirId() {
        // A locally-created row may carry memberId but no memberFhirId of its own.
        val incoming = row(memberFhirId = "fhir-1", visitDate = "2026-02-01T00:00:00+00:00", serviceProvided = "ANC")
        val existing = row(memberFhirId = null, memberId = 42L, visitDate = "2026-02-01T00:00:00+00:00", serviceProvided = "ANC", id = 7)
        val result = AssessmentHistoryResolver.resolve(
            history = listOf(incoming),
            memberIdByFhirId = mapOf("fhir-1" to 42L),
            existingByEncounterId = emptyMap(),
            existingCandidatesForFallback = listOf(existing),
        )
        assertEquals(7L, result.single().id)
    }

    @Test
    fun resolve_noMatch_treatedAsNewRow() {
        val incoming = row(memberFhirId = "fhir-1", visitDate = "2026-02-01T00:00:00+00:00", serviceProvided = "ANC")
        val unrelated = row(memberFhirId = "fhir-1", visitDate = "2026-03-01T00:00:00+00:00", serviceProvided = "ANC", id = 7)
        val result = AssessmentHistoryResolver.resolve(
            history = listOf(incoming),
            memberIdByFhirId = mapOf("fhir-1" to 42L),
            existingByEncounterId = emptyMap(),
            existingCandidatesForFallback = listOf(unrelated),
        )
        assertEquals(0L, result.single().id)
        assertEquals(42L, result.single().memberId)
    }

    @Test
    fun resolve_nullVisitDateOnIncomingRow_neverMatches_sameAsSqlNullEquality() {
        // SQL's `visitDate = :visitDate` is never true when the bound param is NULL, regardless
        // of what's in the column - Kotlin's `null == null` would otherwise say the opposite.
        val incoming = row(memberFhirId = "fhir-1", visitDate = null, serviceProvided = "ANC")
        val candidateAlsoNull = row(memberFhirId = "fhir-1", visitDate = null, serviceProvided = "ANC", id = 7)
        val result = AssessmentHistoryResolver.resolve(
            history = listOf(incoming),
            memberIdByFhirId = mapOf("fhir-1" to 42L),
            existingByEncounterId = emptyMap(),
            existingCandidatesForFallback = listOf(candidateAlsoNull),
        )
        assertEquals(0L, result.single().id)
    }

    @Test
    fun resolve_unresolvedMemberAndNoFhirId_neverMatches() {
        val incoming = row(memberFhirId = null, visitDate = "2026-02-01T00:00:00+00:00", serviceProvided = "ANC")
        val result = AssessmentHistoryResolver.resolve(
            history = listOf(incoming),
            memberIdByFhirId = emptyMap(),
            existingByEncounterId = emptyMap(),
            existingCandidatesForFallback = listOf(
                row(memberFhirId = "fhir-1", visitDate = "2026-02-01T00:00:00+00:00", serviceProvided = "ANC", id = 7),
            ),
        )
        assertEquals(0L, result.single().id)
        assertNull(result.single().memberId)
    }

    // visitDate compared as an instant.

    private fun resolveAgainst(
        incomingVisitDate: String,
        existingVisitDate: String,
    ) = AssessmentHistoryResolver
        .resolve(
            history = listOf(row(memberFhirId = "fhir-1", visitDate = incomingVisitDate, serviceProvided = "ANC")),
            memberIdByFhirId = mapOf("fhir-1" to 42L),
            existingByEncounterId = emptyMap(),
            existingCandidatesForFallback = listOf(
                row(memberFhirId = "fhir-1", visitDate = existingVisitDate, serviceProvided = "ANC", id = 7),
            ),
        ).single()

    @Test
    fun resolve_fallbackMatch_zuluAndZeroOffsetOfSameInstant_match() {
        assertEquals(7L, resolveAgainst("2026-02-01T10:15:30Z", "2026-02-01T10:15:30+00:00").id)
    }

    @Test
    fun resolve_fallbackMatch_sameInstantInAnotherOffset_matches() {
        assertEquals(7L, resolveAgainst("2026-02-01T16:15:30+06:00", "2026-02-01T10:15:30+00:00").id)
    }

    @Test
    fun resolve_fallbackMatch_fractionalSecondsOfSameSecond_match() {
        assertEquals(7L, resolveAgainst("2026-02-01T10:15:30.123+00:00", "2026-02-01T10:15:30+00:00").id)
    }

    @Test
    fun resolve_fallbackMatch_oneSecondApart_doesNotMatch() {
        assertEquals(0L, resolveAgainst("2026-02-01T10:15:31+00:00", "2026-02-01T10:15:30+00:00").id)
    }

    @Test
    fun resolve_fallbackMatch_unparseableVisitDate_stillMatchesByExactText() {
        assertEquals(7L, resolveAgainst("01-02-2026 10:15", "01-02-2026 10:15").id)
        assertEquals(0L, resolveAgainst("01-02-2026 10:15", "2026-02-01T10:15:00+00:00").id)
    }

    // needsFallbackCandidate - UHIS-2701 regression coverage.

    @Test
    fun needsFallbackCandidate_rowWithNoEncounterId_returnsTrue() {
        val row = row(encounterId = null)
        assertTrue(AssessmentHistoryResolver.needsFallbackCandidate(row, existingByEncounterId = emptyMap()))
    }

    @Test
    fun needsFallbackCandidate_rowWithBlankEncounterId_returnsTrue() {
        val row = row(encounterId = "")
        assertTrue(AssessmentHistoryResolver.needsFallbackCandidate(row, existingByEncounterId = emptyMap()))
    }

    @Test
    fun needsFallbackCandidate_encounterIdFoundLocally_returnsFalse() {
        val row = row(encounterId = "enc-1")
        val existingByEncounterId = mapOf("enc-1" to row(id = 5, encounterId = "enc-1"))
        assertFalse(AssessmentHistoryResolver.needsFallbackCandidate(row, existingByEncounterId))
    }

    @Test
    fun needsFallbackCandidate_encounterIdNotFoundLocally_returnsTrue() {
        // The exact UHIS-2701 regression shape: the incoming (server) row carries an encounterId,
        // but nothing locally has that encounterId yet - e.g. an offline-created placeholder row
        // that has no encounterId of its own. This row must still be included in the fallback
        // candidate fetch, or it can never be matched and ends up duplicated instead of updated.
        val row = row(encounterId = "enc-new")
        val existingByEncounterId = mapOf("enc-other" to row(id = 5, encounterId = "enc-other"))
        assertTrue(AssessmentHistoryResolver.needsFallbackCandidate(row, existingByEncounterId))
    }

    @Test
    fun offlinePlaceholderWithEncounterIdFromServer_updatesInPlace_insteadOfDuplicating() {
        // End-to-end reproduction of the UHIS-2701 bug: an assessment was created offline (local
        // placeholder row, no encounterId), then the server's sync response for that same
        // assessment now carries a real encounterId. Simulates exactly what saveAssessmentHistory
        // does: use needsFallbackCandidate to decide who needs fallback candidates, then resolve.
        val placeholder = row(memberFhirId = "fhir-1", visitDate = "2026-02-01T00:00:00+00:00", serviceProvided = "ANC", encounterId = null, id = 7)
        val incoming = row(memberFhirId = "fhir-1", visitDate = "2026-02-01T00:00:00+00:00", serviceProvided = "ANC", encounterId = "enc-new")

        // No local row has "enc-new" yet - only the placeholder, which has no encounterId at all.
        val existingByEncounterId = emptyMap<String, MemberAssessmentHistoryEntity>()

        val needsFallback = AssessmentHistoryResolver.needsFallbackCandidate(incoming, existingByEncounterId)
        assertTrue("incoming row must be included in the fallback candidate fetch", needsFallback)

        val existingCandidatesForFallback = if (needsFallback) listOf(placeholder) else emptyList()
        val result = AssessmentHistoryResolver.resolve(
            history = listOf(incoming),
            memberIdByFhirId = mapOf("fhir-1" to 42L),
            existingByEncounterId = existingByEncounterId,
            existingCandidatesForFallback = existingCandidatesForFallback,
        )

        // Must reuse the placeholder's id (update in place), not 0 (which would insert a duplicate).
        assertEquals(7L, result.single().id)
        assertEquals("enc-new", result.single().encounterId)
    }
}
