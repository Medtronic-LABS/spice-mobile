package org.medtroniclabs.uhis.db.local

import org.medtroniclabs.uhis.db.entity.MemberAssessmentHistoryEntity
import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit

/**
 * Resolves each incoming [MemberAssessmentHistoryEntity] row against already-known local data -
 * the member's local id (by fhirId) and, for rows that don't already carry one, any existing local
 * row for the same member/visit/service - so a batch insert-or-update can replace the per-row
 * lookups that once made this the dominant cost of a first-time sync on real hardware (UHIS-2496
 * investigation: ~53s of a 62s sync for ~4000 rows, collapsing to ~3s once resolution ran over
 * pre-fetched maps instead of one Room query per row).
 *
 * Pure Kotlin, no Room/Android dependency - the two lookups this needs (fhirId to local member id,
 * and any existing history row for a member) are fetched once, in bulk, by the caller and handed
 * in here. See [org.medtroniclabs.uhis.db.dao.MemberAssessmentHistoryDao.getAssessmentHistoriesByEncounterIds]
 * and [org.medtroniclabs.uhis.db.dao.MemberAssessmentHistoryDao.getAssessmentHistoriesByMemberFhirIdsOrMemberIds].
 */
object AssessmentHistoryResolver {
    /**
     * Whether [row] needs to be in the batched fallback-candidate fetch (see [resolve]'s
     * `existingCandidatesForFallback` param) - true unless its own `encounterId` already has a
     * confirmed direct hit in [existingByEncounterId]. Having an `encounterId` at all is not
     * enough: a locally-created placeholder row (no `encounterId` of its own, made while offline)
     * can only ever be matched via the fallback, even when the incoming server row - the one being
     * checked here - does carry one (UHIS-2676 regression, fixed in UHIS-2701: the original filter
     * excluded any row with an `encounterId` from the fallback fetch, which silently produced a
     * duplicate row instead of updating the placeholder whenever that encounterId didn't match
     * anything existing locally).
     */
    fun needsFallbackCandidate(
        row: MemberAssessmentHistoryEntity,
        existingByEncounterId: Map<String, MemberAssessmentHistoryEntity>,
    ): Boolean = row.encounterId?.takeIf { it.isNotBlank() }?.let(existingByEncounterId::containsKey) != true

    /**
     * @param history the incoming rows, one call's worth of a sync/download batch.
     * @param memberIdByFhirId every incoming row's `memberFhirId` resolved to its local member id,
     *   fetched once via a single `IN (...)` query.
     * @param existingByEncounterId existing local rows for every non-blank `encounterId` among
     *   [history], keyed by that `encounterId`.
     * @param existingCandidatesForFallback every existing local row that could match a row in
     *   [history] with no `encounterId` of its own, fetched once by member fhirId/local id;
     *   narrowed here to the visitDate + serviceProvided match, same precedence as the original
     *   per-row query (an encounterId match wins when available, otherwise the first candidate
     *   matching by member/visitDate/serviceProvided). visitDate is compared as a point in time,
     *   not as text - see [findFallbackMatch].
     * @return [history], each row stamped with its resolved local `memberId` and, where a matching
     *   local row already exists, that row's `id` so the subsequent insert replaces it instead of
     *   creating a duplicate.
     */
    fun resolve(
        history: List<MemberAssessmentHistoryEntity>,
        memberIdByFhirId: Map<String, Long>,
        existingByEncounterId: Map<String, MemberAssessmentHistoryEntity>,
        existingCandidatesForFallback: List<MemberAssessmentHistoryEntity>,
    ): List<MemberAssessmentHistoryEntity> {
        // Matches the original per-row SQL's OR semantics: a candidate can be reached by either
        // its memberFhirId or its memberId. A candidate with a null value on one side simply
        // never appears in that side's map, exactly as `column = NULL` never satisfies `=` in SQL.
        val candidatesByFhirId = existingCandidatesForFallback
            .filter { !it.memberFhirId.isNullOrBlank() }
            .groupBy { it.memberFhirId!! }
        val candidatesByMemberId = existingCandidatesForFallback
            .filter { it.memberId != null }
            .groupBy { it.memberId!! }
        val visitInstants = HashMap<String, Instant?>()

        return history.map { row ->
            val memberId = row.memberFhirId?.let { memberIdByFhirId[it] }
            val existing = row.encounterId
                ?.takeIf { it.isNotBlank() }
                ?.let { existingByEncounterId[it] }
                ?: findFallbackMatch(row, memberId, candidatesByFhirId, candidatesByMemberId, visitInstants)
            if (existing != null) {
                row.copy(id = existing.id, memberId = memberId)
            } else {
                row.copy(memberId = memberId)
            }
        }
    }

    /**
     * Reproduces `WHERE (memberFhirId = :memberFhirId OR memberId = :memberId) AND visitDate =
     * :visitDate AND LOWER(serviceProvided) = LOWER(:serviceProvided)` - including SQL's rule that
     * a NULL on either side of `=` never matches, which Kotlin's own `==`/`equals` would not give
     * for free (`null == null` is `true` in Kotlin, `NULL = NULL` is unknown/false in SQL).
     *
     * One deliberate difference from that SQL: visitDate also matches when both sides parse to the
     * same instant at second precision, even though the text differs. The local row's visitDate is
     * written by the device and the server's copy is the upload's modifiedDate re-serialized by the
     * backend, so the same moment can arrive as `...Z` vs `...+00:00`, with or without fractional
     * seconds, or in another offset; an exact text comparison let such a row in as a duplicate.
     * Parsed instants are memoized in [visitInstants] by their text, since the same candidate is
     * checked against many incoming rows.
     */
    private fun findFallbackMatch(
        row: MemberAssessmentHistoryEntity,
        memberId: Long?,
        candidatesByFhirId: Map<String, List<MemberAssessmentHistoryEntity>>,
        candidatesByMemberId: Map<Long, List<MemberAssessmentHistoryEntity>>,
        visitInstants: MutableMap<String, Instant?>,
    ): MemberAssessmentHistoryEntity? {
        val rowVisitDate = row.visitDate ?: return null
        val rowServiceProvided = row.serviceProvided ?: return null
        val candidates = row.memberFhirId?.let { candidatesByFhirId[it] }.orEmpty() +
            memberId?.let { candidatesByMemberId[it] }.orEmpty()
        if (candidates.isEmpty()) return null
        val rowInstant = visitInstants.getOrPut(rowVisitDate) { parseVisitInstant(rowVisitDate) }
        return candidates.firstOrNull { candidate ->
            val candidateVisitDate = candidate.visitDate ?: return@firstOrNull false
            val sameVisit = candidateVisitDate == rowVisitDate ||
                (rowInstant != null && visitInstants.getOrPut(candidateVisitDate) { parseVisitInstant(candidateVisitDate) } == rowInstant)
            sameVisit && candidate.serviceProvided?.equals(rowServiceProvided, ignoreCase = true) == true
        }
    }

    /**
     * [visitDate] as an instant truncated to whole seconds, or null when it is not an ISO-8601
     * date-time with an offset (such a value then only matches by exact text).
     */
    private fun parseVisitInstant(visitDate: String): Instant? =
        try {
            OffsetDateTime.parse(visitDate).toInstant().truncatedTo(ChronoUnit.SECONDS)
        } catch (_: DateTimeParseException) {
            null
        }
}
