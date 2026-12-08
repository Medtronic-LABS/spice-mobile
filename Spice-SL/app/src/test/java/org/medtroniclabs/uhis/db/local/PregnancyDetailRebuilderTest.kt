package org.medtroniclabs.uhis.db.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medtroniclabs.uhis.db.entity.MemberAssessmentHistoryEntity
import org.medtroniclabs.uhis.db.entity.MemberAssessmentObservations
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH

class PregnancyDetailRebuilderTest {
    private fun history(
        serviceProvided: String,
        visitDate: String,
        id: Long,
        observations: MemberAssessmentObservations,
    ) = MemberAssessmentHistoryEntity(
        id = id,
        visitDate = visitDate,
        serviceProvided = serviceProvided,
        latestVisit = true,
        referralStatus = null,
        referralReason = null,
        observations = observations,
    )

    @Test
    fun rebuild_foldsOneEpisode_pwProfileThenAncThenOutcome() {
        val episodeId = "episode-1"
        val history = listOf(
            history(
                MenuConstants.PREGNANT_WOMEN_PROFILE,
                "2026-01-01T00:00:00+00:00",
                1,
                MemberAssessmentObservations(
                    pregnancyEpisodeId = episodeId,
                    lastMenstrualPeriod = "2025-12-01",
                    estimatedDeliveryDate = "2026-09-01",
                    gravida = "1",
                    parity = "0",
                    ageOfLastChild = null,
                ),
            ),
            history(
                RMNCH.ANC,
                "2026-02-01T00:00:00+00:00",
                2,
                MemberAssessmentObservations(
                    pregnancyEpisodeId = episodeId,
                    pregnantWomanExistingIllness = "[\"diabetes\"]",
                    gapsInAnc = "[]",
                ),
            ),
            history(
                RMNCH.ANC,
                "2026-03-01T00:00:00+00:00",
                3,
                MemberAssessmentObservations(
                    pregnancyEpisodeId = episodeId,
                    pregnantWomanExistingIllness = "[\"hypertension\"]",
                    gapsInAnc = "[\"lateBooking\"]",
                ),
            ),
            history(
                MenuConstants.PREGNANCY_OUTCOME,
                "2026-09-05T00:00:00+00:00",
                4,
                MemberAssessmentObservations(
                    pregnancyEpisodeId = episodeId,
                    dateOfDelivery = "2026-09-05",
                    complicationsDuringDelivery = "None",
                ),
            ),
        )

        val pregnancyDetails = PregnancyDetailRebuilder.rebuildMotherEpisodes(householdMemberLocalId = 10L, householdMemberId = "fhir-10", history = history)
        val childVisitDetails = PregnancyDetailRebuilder.rebuildChildEpisodes(householdMemberLocalId = 10L, history = history)

        assertEquals(1, pregnancyDetails.size)
        assertTrue(childVisitDetails.isEmpty())
        val detail = pregnancyDetails.single()
        assertEquals(episodeId, detail.pregnancyEpisodeId)
        assertEquals("2025-12-01", detail.lastMenstrualPeriod)
        assertEquals(1, detail.gravida)
        // Count of matching rows, not the latest row's own stamped visit number.
        assertEquals(2L, detail.ancVisitNo)
        // Latest ANC visit's illness/gaps win, not the first
        assertEquals("[\"hypertension\"]", detail.pregnantWomanExistingIllness)
        assertEquals("[\"lateBooking\"]", detail.gapsInAnc)
        assertEquals("2026-09-05", detail.dateOfDelivery)
        assertEquals("2026-01-01T00:00:00+00:00", detail.startAt)
        assertEquals("2026-09-05T00:00:00+00:00", detail.endAt)
    }

    @Test
    fun rebuild_parityAndLivingChildren_preferPwProfile_overPnc() {
        val episodeId = "episode-2"
        val history = listOf(
            history(
                MenuConstants.PREGNANT_WOMEN_PROFILE,
                "2026-01-01T00:00:00+00:00",
                1,
                MemberAssessmentObservations(pregnancyEpisodeId = episodeId, parity = "1", numberOfLivingChildren = "1"),
            ),
            history(
                RMNCH.PNC_MOTHER_MENU,
                "2026-04-01T00:00:00+00:00",
                2,
                MemberAssessmentObservations(
                    pregnancyEpisodeId = episodeId,
                    parity = "9",
                    numberOfLivingChildren = "9",
                ),
            ),
        )

        val detail = PregnancyDetailRebuilder.rebuildMotherEpisodes(20L, "fhir-20", history).single()

        assertEquals(1, detail.parity)
        assertEquals(1, detail.numberOfLivingChildren)
        assertEquals(1L, detail.pncVisitNo)
    }

    @Test
    fun rebuild_parityAndLivingChildren_fallBackToFirstPncCapture_whenNoPwProfileInEpisode() {
        val episodeId = "episode-3"
        val history = listOf(
            history(
                RMNCH.PNC_MOTHER_MENU,
                "2026-04-01T00:00:00+00:00",
                1,
                MemberAssessmentObservations(
                    pregnancyEpisodeId = episodeId,
                    parity = "2",
                    numberOfLivingChildren = "2",
                ),
            ),
            history(
                RMNCH.PNC_MOTHER_MENU,
                "2026-05-01T00:00:00+00:00",
                2,
                MemberAssessmentObservations(
                    pregnancyEpisodeId = episodeId,
                    parity = "5",
                    numberOfLivingChildren = "5",
                ),
            ),
        )

        val detail = PregnancyDetailRebuilder.rebuildMotherEpisodes(30L, "fhir-30", history).single()

        // No PW Profile in this episode - falls back to the first (not latest) PNC visit's capture.
        assertNull(detail.gravida)
        assertEquals(2, detail.parity)
        assertEquals(2, detail.numberOfLivingChildren)
        assertEquals(2L, detail.pncVisitNo)
    }

    @Test
    fun rebuild_keepsMultipleEpisodesAsSeparateRows() {
        val history = listOf(
            history(
                MenuConstants.PREGNANT_WOMEN_PROFILE,
                "2025-01-01T00:00:00+00:00",
                1,
                MemberAssessmentObservations(pregnancyEpisodeId = "episode-old", gravida = "1"),
            ),
            history(
                MenuConstants.PREGNANCY_OUTCOME,
                "2025-09-01T00:00:00+00:00",
                2,
                MemberAssessmentObservations(pregnancyEpisodeId = "episode-old", dateOfDelivery = "2025-09-01"),
            ),
            history(
                MenuConstants.PREGNANT_WOMEN_PROFILE,
                "2026-01-01T00:00:00+00:00",
                3,
                MemberAssessmentObservations(pregnancyEpisodeId = "episode-new", gravida = "2"),
            ),
        )

        val pregnancyDetails = PregnancyDetailRebuilder.rebuildMotherEpisodes(40L, "fhir-40", history)

        assertEquals(2, pregnancyDetails.size)
        val episodeIds = pregnancyDetails.map { it.pregnancyEpisodeId }.toSet()
        assertEquals(setOf("episode-old", "episode-new"), episodeIds)
    }

    @Test
    fun rebuild_childVisitFoldsIntoChildVisitDetail_independentOfMotherEpisodes() {
        val motherEpisodeId = "mother-episode"
        val childEpisodeId = "child-episode"
        val history = listOf(
            history(
                MenuConstants.PREGNANT_WOMEN_PROFILE,
                "2026-01-01T00:00:00+00:00",
                1,
                MemberAssessmentObservations(pregnancyEpisodeId = motherEpisodeId, gravida = "1"),
            ),
            history(
                RMNCH.CHILD_MENU,
                "2026-06-01T00:00:00+00:00",
                2,
                MemberAssessmentObservations(pregnancyEpisodeId = childEpisodeId, childCongenitalDefect = "No"),
            ),
            history(
                RMNCH.CHILD_MENU,
                "2026-07-01T00:00:00+00:00",
                3,
                MemberAssessmentObservations(pregnancyEpisodeId = childEpisodeId, childCongenitalDefect = "Yes"),
            ),
        )

        // Rebuilding the child's own member id: only Child Visit rows are relevant to it.
        val childHistory = history.filter { it.serviceProvided.equals(RMNCH.CHILD_MENU, ignoreCase = true) }
        val pregnancyDetails = PregnancyDetailRebuilder.rebuildMotherEpisodes(50L, "fhir-child-50", childHistory)
        val childVisitDetails = PregnancyDetailRebuilder.rebuildChildEpisodes(50L, childHistory)

        assertTrue(pregnancyDetails.isEmpty())
        assertEquals(1, childVisitDetails.size)
        val detail = childVisitDetails.single()
        assertEquals(childEpisodeId, detail.episodeId)
        // Count of matching rows, not the latest row's own stamped visit number.
        assertEquals(2L, detail.childVisitNo)
        // Latest Child Visit row wins
        assertEquals("Yes", detail.childCongenitalDefect)
    }

    @Test
    fun rebuild_ignoresRowsWithoutAnEpisodeId() {
        val history = listOf(
            history(
                RMNCH.ANC,
                "2026-02-01T00:00:00+00:00",
                1,
                MemberAssessmentObservations(pregnancyEpisodeId = null, pregnantWomanExistingIllness = "[]"),
            ),
        )

        assertTrue(PregnancyDetailRebuilder.rebuildMotherEpisodes(60L, "fhir-60", history).isEmpty())
        assertTrue(PregnancyDetailRebuilder.rebuildChildEpisodes(60L, history).isEmpty())
    }

    @Test
    fun rebuild_ancWeightAndBmi_comeFromLatestAncVisit() {
        val episodeId = "episode-bmi-1"
        val history = listOf(
            history(
                RMNCH.ANC,
                "2026-02-01T00:00:00+00:00",
                1,
                MemberAssessmentObservations(pregnancyEpisodeId = episodeId, weight = "55.0", bmi = "21.5"),
            ),
            history(
                RMNCH.ANC,
                "2026-03-01T00:00:00+00:00",
                2,
                MemberAssessmentObservations(pregnancyEpisodeId = episodeId, weight = "58.4", bmi = "22.8"),
            ),
        )

        val detail = PregnancyDetailRebuilder.rebuildMotherEpisodes(80L, "fhir-80", history).single()

        assertEquals(58.4, detail.ancWeight!!, 0.0001)
        assertEquals(22.8, detail.ancBmi!!, 0.0001)
    }

    @Test
    fun rebuild_ancBmi_carriesForwardLastRecordedValue_whenLatestAncVisitHasNone() {
        val episodeId = "episode-bmi-2"
        val history = listOf(
            history(
                RMNCH.ANC,
                "2026-02-01T00:00:00+00:00",
                1,
                MemberAssessmentObservations(pregnancyEpisodeId = episodeId, weight = "55.0", bmi = "21.5"),
            ),
            // BMI needs both height and weight, so a later visit can legitimately record none.
            history(
                RMNCH.ANC,
                "2026-03-01T00:00:00+00:00",
                2,
                MemberAssessmentObservations(pregnancyEpisodeId = episodeId, weight = "58.4", bmi = null),
            ),
        )

        val detail = PregnancyDetailRebuilder.rebuildMotherEpisodes(90L, "fhir-90", history).single()

        // Weight still tracks the latest visit; BMI keeps the most recent visit that recorded one.
        assertEquals(58.4, detail.ancWeight!!, 0.0001)
        assertEquals(21.5, detail.ancBmi!!, 0.0001)
    }

    @Test
    fun rebuild_ancBmi_isNull_whenNoAncVisitEverRecordedOne() {
        val episodeId = "episode-bmi-3"
        val history = listOf(
            history(
                RMNCH.ANC,
                "2026-02-01T00:00:00+00:00",
                1,
                MemberAssessmentObservations(pregnancyEpisodeId = episodeId, weight = "55.0", bmi = null),
            ),
        )

        val detail = PregnancyDetailRebuilder.rebuildMotherEpisodes(100L, "fhir-100", history).single()

        assertNull(detail.ancBmi)
    }

    @Test
    fun rebuild_returnsEmptyResult_whenNoPregnancyRelatedHistory() {
        assertTrue(PregnancyDetailRebuilder.rebuildMotherEpisodes(70L, "fhir-70", emptyList()).isEmpty())
        assertTrue(PregnancyDetailRebuilder.rebuildChildEpisodes(70L, emptyList()).isEmpty())
    }

    @Test
    fun `anc and outcome keep the episode they were saved with when a newer pregnancy exists`() {
        assertEquals("episode-A", PregnancyDetailRebuilder.resolveUploadEpisodeId(RMNCH.ANC, storedEpisodeId = "episode-A"))
        assertEquals(
            "episode-A",
            PregnancyDetailRebuilder.resolveUploadEpisodeId(MenuConstants.PREGNANCY_OUTCOME, storedEpisodeId = "episode-A"),
        )
        assertEquals(
            "episode-A",
            PregnancyDetailRebuilder.resolveUploadEpisodeId(RMNCH.PNC_MOTHER_MENU, storedEpisodeId = "episode-A"),
        )
    }

    @Test
    fun `new pw profile uploads with its own episode`() {
        assertEquals(
            "episode-B",
            PregnancyDetailRebuilder.resolveUploadEpisodeId(MenuConstants.PREGNANT_WOMEN_PROFILE, storedEpisodeId = "episode-B"),
        )
    }

    @Test
    fun `child visit uploads with the episode it belongs to`() {
        assertEquals(
            "child-episode-A",
            PregnancyDetailRebuilder.resolveUploadEpisodeId(RMNCH.CHILD_MENU, storedEpisodeId = "child-episode-A"),
        )
        assertEquals("child-episode-A", PregnancyDetailRebuilder.resolveUploadEpisodeId("CHILDHOOD_VISIT", storedEpisodeId = "child-episode-A"))
    }

    @Test
    fun `missing or blank history episodes upload as null for every episode service`() {
        listOf(
            MenuConstants.PREGNANT_WOMEN_PROFILE,
            RMNCH.ANC,
            MenuConstants.PREGNANCY_OUTCOME,
            RMNCH.PNC_MOTHER_MENU,
            RMNCH.CHILD_MENU,
        ).forEach { type ->
            assertNull(PregnancyDetailRebuilder.resolveUploadEpisodeId(type, storedEpisodeId = null))
            assertNull(PregnancyDetailRebuilder.resolveUploadEpisodeId(type, storedEpisodeId = "   "))
        }
    }

    @Test
    fun `a member with one episode uploads that episode`() {
        assertEquals("episode-A", PregnancyDetailRebuilder.resolveUploadEpisodeId("PWPROFILE", storedEpisodeId = "episode-A"))
        assertNull(PregnancyDetailRebuilder.resolveUploadEpisodeId("PWPROFILE", storedEpisodeId = null))
    }

    @Test
    fun `assessment types unrelated to pregnancy or child visits send no episode id`() {
        listOf(
            MenuConstants.NCD_MENU_ID,
            MenuConstants.FP_MENU_ID,
            MenuConstants.CATARACT_MENU_ID,
            MenuConstants.OTHER_SERVICES,
            MenuConstants.EYE_CARE_MENU_ID,
        ).forEach { type ->
            assertNull(PregnancyDetailRebuilder.resolveUploadEpisodeId(type, storedEpisodeId = "episode-A"))
        }
    }

    @Test
    fun `stored episode id is trimmed and type matching ignores case`() {
        assertEquals("episode-A", PregnancyDetailRebuilder.resolveUploadEpisodeId("  anc  ".trim(), storedEpisodeId = "  episode-A  "))
        assertEquals("episode-A", PregnancyDetailRebuilder.resolveUploadEpisodeId("pregnancyOutcome", storedEpisodeId = "episode-A"))
        assertEquals("episode-A", PregnancyDetailRebuilder.resolveUploadEpisodeId("pnc_mother", storedEpisodeId = "episode-A"))
        assertNull(PregnancyDetailRebuilder.resolveUploadEpisodeId("ANC", storedEpisodeId = null))
    }
}
