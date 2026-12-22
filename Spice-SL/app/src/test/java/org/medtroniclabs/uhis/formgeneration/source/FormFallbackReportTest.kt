package org.medtroniclabs.uhis.formgeneration.source

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.repo.AppliedConfigVersionReporter

class FormFallbackReportTest {
    @After
    fun tearDown() {
        FormFallbackReport.reset()
        AppliedConfigVersionReporter.reset()
    }

    @Test
    fun itReportsAFormAndReasonOnce() {
        assertTrue(FormFallbackReport.shouldSend("anc", "no server copy"))
        assertFalse(FormFallbackReport.shouldSend("anc", "no server copy"))
        assertTrue(FormFallbackReport.shouldSend("anc", "server copy has no fields"))
        assertTrue(FormFallbackReport.shouldSend("ncd", "no server copy"))
    }

    @Test
    fun itNamesTheFormTheReasonAndTheAppliedConfigVersion() {
        val params = formFallbackParams("anc", "no server copy", 42L)

        assertEquals("anc", params[AnalyticsDefinedParams.FORM_KEY])
        assertEquals("no server copy", params[AnalyticsDefinedParams.FORM_FALLBACK_REASON])
        assertEquals(42L, params[AnalyticsDefinedParams.APPLIED_CONFIG_VERSION])
    }

    @Test
    fun itLeavesTheConfigVersionEmptyWhenThePhoneHasNotAppliedOne() {
        val params = formFallbackParams("anc", "no server copy", null)

        assertNull(params[AnalyticsDefinedParams.APPLIED_CONFIG_VERSION])
    }

    @Test
    fun itReportsTheVersionAlreadyInUseOncePerProcess() {
        assertTrue(AppliedConfigVersionReporter.claimInUseReport())
        assertFalse(AppliedConfigVersionReporter.claimInUseReport())
    }
}
