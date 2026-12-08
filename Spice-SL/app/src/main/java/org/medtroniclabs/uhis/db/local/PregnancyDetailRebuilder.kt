package org.medtroniclabs.uhis.db.local

import org.medtroniclabs.uhis.db.entity.ChildVisitDetail
import org.medtroniclabs.uhis.db.entity.MemberAssessmentHistoryEntity
import org.medtroniclabs.uhis.db.entity.PregnancyDetail
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH

/**
 * Folds a member's pregnancy-related [MemberAssessmentHistoryEntity] rows into the [PregnancyDetail]
 * and [ChildVisitDetail] row(s) that should exist for that member. Pure Kotlin, no Room/Android
 * dependency - [RoomHelperImpl] queries the history, calls [rebuildMotherEpisodes]/
 * [rebuildChildEpisodes], then upserts each result by its episode id.
 *
 * Both tables are locally-owned materialized views over history, not server-synced tables - see
 * `docs/pregnancyinfo-local-rebuild-approach.md`.
 */
object PregnancyDetailRebuilder {
    /**
     * The service types that share one mother-side pregnancy episode - also used by
     * [org.medtroniclabs.uhis.ui.assessment.viewmodel.AssessmentViewModel] to resolve which episode
     * id a new ANC/PNC/Pregnancy Outcome visit continues.
     */
    val MOTHER_SERVICE_TYPES = setOf(
        MenuConstants.PREGNANT_WOMEN_PROFILE,
        RMNCH.ANC,
        RMNCH.PNC_MOTHER_MENU,
        MenuConstants.PREGNANCY_OUTCOME,
    )

    /**
     * The service types folded by [rebuildChildEpisodes] - a child's own Child Visit history.
     */
    val CHILD_SERVICE_TYPES = setOf(RMNCH.CHILD_MENU)

    /**
     * Episode to include in an assessment upload, taken only from that assessment's history.
     * Missing or blank history episodes and unrelated services resolve to null.
     */
    fun resolveUploadEpisodeId(
        assessmentType: String,
        storedEpisodeId: String?,
    ): String? {
        if (!assessmentType.isType(MOTHER_SERVICE_TYPES) && !assessmentType.isType(CHILD_SERVICE_TYPES)) return null
        return storedEpisodeId?.trim()?.takeIf { it.isNotEmpty() }
    }

    /**
     * Builds every [PregnancyDetail] row that should exist for one member from their mother-side
     * pregnancy history (any order - sorted internally by `visitDate`, then `id`).
     *
     * PW Profile/ANC/PNC/Pregnancy Outcome rows are grouped by `observations.pregnancyEpisodeId`
     * into one [PregnancyDetail] row per episode ever seen.
     */
    fun rebuildMotherEpisodes(
        householdMemberLocalId: Long,
        householdMemberId: String?,
        history: List<MemberAssessmentHistoryEntity>,
    ): List<PregnancyDetail> {
        val motherRows = history.filter { it.serviceProvided.isType(MOTHER_SERVICE_TYPES) }
        return groupByEpisode(motherRows)
            .map { (episodeId, rows) -> foldMotherEpisode(householdMemberLocalId, householdMemberId, episodeId, rows) }
    }

    /**
     * Builds every [ChildVisitDetail] row that should exist for one member from their own Child
     * Visit history (any order - sorted internally by `visitDate`, then `id`).
     *
     * Child Visit rows carry their own independent episode id (no pregnancy-episode semantics of
     * their own - unrelated to any mother's episode) and are grouped by
     * `observations.pregnancyEpisodeId` the same way.
     */
    fun rebuildChildEpisodes(
        householdMemberLocalId: Long,
        history: List<MemberAssessmentHistoryEntity>,
    ): List<ChildVisitDetail> {
        val childRows = history.filter { it.serviceProvided.isType(CHILD_SERVICE_TYPES) }
        return groupByEpisode(childRows)
            .map { (episodeId, rows) -> foldChildEpisode(householdMemberLocalId, episodeId, rows) }
    }

    private fun groupByEpisode(rows: List<MemberAssessmentHistoryEntity>): Map<String, List<MemberAssessmentHistoryEntity>> =
        rows
            .filter { !it.observations?.pregnancyEpisodeId.isNullOrBlank() }
            .groupBy { it.observations!!.pregnancyEpisodeId!! }

    private fun String?.isType(types: Set<String>): Boolean = types.any { this.equals(it, ignoreCase = true) }

    private fun sortedByVisit(rows: List<MemberAssessmentHistoryEntity>): List<MemberAssessmentHistoryEntity> =
        rows.sortedWith(compareBy({ it.visitDate }, { it.id }))

    private fun foldMotherEpisode(
        householdMemberLocalId: Long,
        householdMemberId: String?,
        episodeId: String,
        rows: List<MemberAssessmentHistoryEntity>,
    ): PregnancyDetail {
        val sorted = sortedByVisit(rows)
        val pwProfileRow = sorted.firstOrNull { it.serviceProvided.isType(setOf(MenuConstants.PREGNANT_WOMEN_PROFILE)) }
        val ancRows = sorted.filter { it.serviceProvided.isType(setOf(RMNCH.ANC)) }
        val pncRows = sorted.filter { it.serviceProvided.isType(setOf(RMNCH.PNC_MOTHER_MENU)) }
        val outcomeRow = sorted.lastOrNull { it.serviceProvided.isType(setOf(MenuConstants.PREGNANCY_OUTCOME)) }

        val pwObservations = pwProfileRow?.observations
        val firstPncObservations = pncRows.firstOrNull()?.observations
        val latestAncObservations = ancRows.lastOrNull()?.observations
        val latestAncRow = ancRows.lastOrNull()
        val latestPncObservations = pncRows.lastOrNull()?.observations
        val outcomeObservations = outcomeRow?.observations

        return PregnancyDetail(
            householdMemberLocalId = householdMemberLocalId,
            householdMemberId = householdMemberId,
            pregnancyEpisodeId = episodeId,
            lastMenstrualPeriod = pwObservations?.lastMenstrualPeriod,
            estimatedDeliveryDate = pwObservations?.estimatedDeliveryDate,
            gravida = pwObservations?.gravida?.toIntOrNull(),
            // Prefer PW Profile's capture; when the episode has no PW Profile row (e.g. the woman
            // was already pregnant when she first registered), fall back to the episode's first
            // PNC visit's own capture instead of leaving these null.
            parity = pwObservations?.parity?.toIntOrNull() ?: firstPncObservations?.parity?.toIntOrNull(),
            numberOfLivingChildren = pwObservations?.numberOfLivingChildren?.toIntOrNull()
                ?: firstPncObservations?.numberOfLivingChildren?.toIntOrNull(),
            ageOfLastChild = pwObservations?.ageOfLastChild,
            // Count of matching rows, not the latest row's own stamped visit number - a count
            // self-corrects against dedup/backdating, a stamped number doesn't (see
            // docs/pregnancy-detail-rebuild-implementation-plan.md).
            ancVisitNo = ancRows.size.toLong().takeIf { it > 0 },
            pregnantWomanExistingIllness = latestAncObservations?.pregnantWomanExistingIllness,
            highRiskPregnantWoman = latestAncObservations?.highRiskPregnantWoman,
            gapsInAnc = latestAncObservations?.gapsInAnc,
            ancWeight = latestAncObservations?.weight?.toDoubleOrNull(),
            // BMI is only derivable when that visit captured both height and weight, so the latest
            // ANC visit can legitimately have none. Carry the most recent ANC visit that did record
            // one forward instead of blanking the episode's BMI.
            ancBmi = ancRows.asReversed().firstNotNullOfOrNull { it.observations?.bmi?.toDoubleOrNull() },
            ancVisitDate = latestAncRow?.visitDate,
            pncVisitNo = pncRows.size.toLong().takeIf { it > 0 },
            pncIllness = latestPncObservations?.pncIllness,
            highRiskMother = latestPncObservations?.highRiskMother,
            gapsInPnc = latestPncObservations?.gapsInPnc,
            dateOfDelivery = outcomeObservations?.dateOfDelivery,
            complicationsDuringDelivery = outcomeObservations?.complicationsDuringDelivery,
            typeOfAbortion = outcomeObservations?.typeOfAbortion,
            startAt = sorted.first().visitDate,
            endAt = sorted.last().visitDate,
        )
    }

    private fun foldChildEpisode(
        householdMemberLocalId: Long,
        episodeId: String,
        rows: List<MemberAssessmentHistoryEntity>,
    ): ChildVisitDetail {
        val sorted = sortedByVisit(rows)
        val latestObservations = sorted.lastOrNull()?.observations

        return ChildVisitDetail(
            householdMemberLocalId = householdMemberLocalId,
            episodeId = episodeId,
            // Count of matching rows, not the latest row's own stamped visit number - see the
            // ancVisitNo/pncVisitNo comment in foldMotherEpisode.
            childVisitNo = sorted.size.toLong().takeIf { it > 0 },
            childCongenitalDefect = latestObservations?.childCongenitalDefect,
            startAt = sorted.first().visitDate,
            endAt = sorted.last().visitDate,
        )
    }
}
