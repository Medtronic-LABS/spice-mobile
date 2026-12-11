package org.medtroniclabs.uhis.formgeneration.utility

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FormFieldValidatorTest {
    @Test
    fun `local and international numbers are callable`() {
        listOf(
            "01712458936",
            "8801712458936",
            "+8801712458936",
            "+880 1712-458936",
            "+1 (415) 555-0100",
            "07700 900123",
        ).forEach { assertTrue(it, FormFieldValidator.isCallableMobileNumber(it)) }
    }

    @Test
    fun `missing, zero and wrongly sized numbers are not callable`() {
        listOf(
            null,
            "",
            "   ",
            "0",
            "000000000",
            "+0000000",
            "12345",
            "+12345678901234567",
            "0171245893a",
            "++8801712458936",
        ).forEach { assertFalse("$it", FormFieldValidator.isCallableMobileNumber(it)) }
    }
}
