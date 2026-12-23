package org.medtroniclabs.uhis.workflow

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.medtroniclabs.uhis.common.DateUtils
import org.medtroniclabs.uhis.db.dao.ServiceFilterConditions
import org.medtroniclabs.uhis.ui.assessment.rmnch.PregnancyCohortRules
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH
import org.medtroniclabs.uhis.ui.assessment.statuslogic.AssessmentStatus
import org.medtroniclabs.uhis.ui.assessment.utils.AssessmentUtil
import java.util.Date

/**
 * UHIS-3410: visit gaps and care windows come from the manifest `rules` block, and every default equals the value the
 * app had before they were configurable.
 */
class VisitRulesTest {
    @After
    fun reset() = WorkflowRegistry.clear()

    private fun manifest(
        slug: String,
        rules: String?,
    ) = """{"slug":"$slug","roles":{"tile":["SK"],"dashboard":[],"listFilters":[]},"dashboard":{"cardIds":[]},"listFilters":[]""" +
        (rules?.let { ""","rules":$it""" } ?: "") + "}"

    private fun load(
        slug: String,
        rules: String?,
    ) = WorkflowRegistry.refresh(listOf(slug to manifest(slug, rules)))

    /** The schedule the app had hard-coded before UHIS-3410, copied as it was (first match wins). */
    private fun legacyNextMonth(age: Int): Int? =
        when (age) {
            in 0..4 -> 5
            in 4..5 -> 9
            in 6..9 -> 12
            in 10..12 -> 15
            else -> null
        }

    @Test
    fun withoutAManifestEveryRuleIsTheOldConstant() {
        assertEquals(15L, VisitRules.ancRevisitDays(highRisk = false))
        assertEquals(1L, VisitRules.ancRevisitDays(highRisk = true))
        assertEquals(42L, VisitRules.postnatalWindowDays)
        assertEquals(45L, VisitRules.overdueGraceDays)
        assertEquals(42, VisitRules.lmpThresholdDays)
        assertEquals(VisitRules.DEFAULT_CHILD_VISIT_SCHEDULE, VisitRules.childVisitSchedule())
    }

    @Test
    fun aManifestWithoutRulesChangesNothing() {
        load("rmnch", null)

        assertEquals(15L, VisitRules.ancRevisitDays(highRisk = false))
        assertEquals(42L, VisitRules.postnatalWindowDays)
        assertEquals(VisitRules.DEFAULT_CHILD_VISIT_SCHEDULE, VisitRules.childVisitSchedule())
    }

    @Test
    fun defaultChildScheduleGivesTheSameNextVisitAsTheOldCodeForEveryAge() {
        val birth = Date(0L)
        for (age in -3..30) {
            val expectedMonth = legacyNextMonth(age)
            val actual = RMNCH.calculateNextChildHoodVisitDate(age, birth)
            if (expectedMonth == null) {
                assertNull("age $age", actual)
            } else {
                assertEquals("age $age", DateUtils.addMonthsToDate(birth, expectedMonth), actual)
            }
        }
    }

    @Test
    fun savedRulesReplaceTheDefaults() {
        WorkflowRegistry.refresh(
            listOf(
                "rmnch" to manifest(
                    "rmnch",
                    """{"ancRevisitDays":{"normal":10,"highRisk":2},"postnatalWindowDays":28,"overdueGraceDays":30,
                       "childVisitSchedule":[{"fromMonth":0,"toMonth":6,"nextAtMonth":7}]}""",
                ),
                "pwProfile" to manifest("pwProfile", """{"lmpThresholdDays":35}"""),
            ),
        )

        assertEquals(10L, VisitRules.ancRevisitDays(highRisk = false))
        assertEquals(2L, VisitRules.ancRevisitDays(highRisk = true))
        assertEquals(28L, PregnancyCohortRules.POSTNATAL_WINDOW_DAYS)
        assertEquals(30L, PregnancyCohortRules.OVERDUE_GRACE_DAYS)
        assertEquals(35, VisitRules.lmpThresholdDays)
        assertNotNull(RMNCH.calculateNextChildHoodVisitDate(6, Date(0L)))
        assertEquals(DateUtils.addMonthsToDate(Date(0L), 7), RMNCH.calculateNextChildHoodVisitDate(6, Date(0L)))
        assertNull(RMNCH.calculateNextChildHoodVisitDate(7, Date(0L)))
    }

    @Test
    fun theAncWaitFollowsTheHighRiskStatusOfTheLastVisit() {
        load("rmnch", """{"ancRevisitDays":{"normal":10,"highRisk":2}}""")

        assertEquals(2L, AssessmentUtil.getAncMenuRevisitDays(arrayListOf(AssessmentStatus.HIGH_RISK_PW.name)))
        assertEquals(10L, AssessmentUtil.getAncMenuRevisitDays(arrayListOf()))
        assertEquals(10L, AssessmentUtil.getAncMenuRevisitDays(null))
    }

    @Test
    fun invalidValuesFallBackToTheDefaultOneByOne() {
        load(
            "rmnch",
            """{"ancRevisitDays":{"normal":3,"highRisk":9},"postnatalWindowDays":"30","overdueGraceDays":-1,
               "childVisitSchedule":[{"fromMonth":0,"toMonth":4,"nextAtMonth":5},{"fromMonth":4,"toMonth":6,"nextAtMonth":9}]}""",
        )

        assertEquals(15L, VisitRules.ancRevisitDays(highRisk = false)) // high-risk wait longer than normal: both ignored
        assertEquals(1L, VisitRules.ancRevisitDays(highRisk = true))
        assertEquals(42L, VisitRules.postnatalWindowDays) // text, not a number
        assertEquals(45L, VisitRules.overdueGraceDays) // out of range
        assertEquals(VisitRules.DEFAULT_CHILD_VISIT_SCHEDULE, VisitRules.childVisitSchedule()) // overlapping bands
    }

    @Test
    fun anUnrelatedValidRuleSurvivesAnInvalidOne() {
        load("rmnch", """{"postnatalWindowDays":3,"overdueGraceDays":20}""")

        assertEquals(42L, VisitRules.postnatalWindowDays)
        assertEquals(20L, VisitRules.overdueGraceDays)
    }

    @Test
    fun theSqlWindowsAreTheOldLiteralsByDefaultAndFollowTheRules() {
        assertEquals(true, ServiceFilterConditions.ACTIVE_PREGNANCY.contains("date('now', '-45 days')"))
        assertEquals(true, ServiceFilterConditions.PENDING_DELIVERY.contains("date('now', '-45 days')"))
        assertEquals(true, ServiceFilterConditions.POSTNATAL.contains("date('now', '-42 days')"))

        load("rmnch", """{"postnatalWindowDays":28,"overdueGraceDays":30}""")

        assertEquals(true, ServiceFilterConditions.ACTIVE_PREGNANCY.contains("date('now', '-30 days')"))
        assertEquals(true, ServiceFilterConditions.HIGH_RISK_PREGNANT.contains("date('now', '-30 days')"))
        assertEquals(true, ServiceFilterConditions.FAMILY_PLANNING_ELIGIBLE.contains("date('now', '-30 days')"))
        assertEquals(true, ServiceFilterConditions.PENDING_DELIVERY.contains("date('now', '-30 days')"))
        assertEquals(true, ServiceFilterConditions.POSTNATAL.contains("date('now', '-28 days')"))
    }
}
