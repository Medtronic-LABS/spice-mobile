package org.medtroniclabs.uhis.formgeneration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.medtroniclabs.uhis.formgeneration.config.ViewType

/**
 * UHIS-3235: the form generator renders only [ViewType.KNOWN]; anything else is skipped.
 */
class ViewTypeTest {
    @Test
    fun knownCoversEveryDeclaredConstant() {
        val declared =
            ViewType::class.java.declaredFields
                .filter { it.type == String::class.java && it.name.startsWith("VIEW_") }
                .map { it.apply { isAccessible = true }.get(null) as String }
                .toSet()
        assertEquals(declared, ViewType.KNOWN)
    }

    @Test
    fun anUnknownViewTypeIsNotKnown() {
        assertFalse("FancyNewWidget" in ViewType.KNOWN)
        assertFalse("CollapsibleView" in ViewType.KNOWN)
    }
}
