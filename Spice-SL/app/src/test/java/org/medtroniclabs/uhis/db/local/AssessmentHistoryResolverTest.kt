package org.medtroniclabs.uhis.db.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
}
