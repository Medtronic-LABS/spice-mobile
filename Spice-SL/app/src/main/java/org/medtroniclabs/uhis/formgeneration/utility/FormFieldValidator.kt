package org.medtroniclabs.uhis.formgeneration.utility

import android.util.Patterns
import java.util.regex.Pattern

object FormFieldValidator {
    /**
     * Regex that detects 5 consecutive identical digits in a phone number.
     *
     * Pattern: ([0-9])\1{4}
     *
     * Explanation:
     * - ([0-9])  → Captures any single digit (0–9)
     * - \1{4}    → Matches the same captured digit repeated 4 additional times
     *
     * This means it matches sequences like:
     * 00000, 11111, 77777, 99999
     *
     * Used to reject phone numbers containing unrealistic repeated digits
     * (e.g., 9999912345 or 1111100000).
     */
    private const val PHONE_NUMBER_REGEX = "([0-9])\\1{4}"

    /**
     * Separators allowed in a stored phone number: spaces, dashes, dots and brackets.
     */
    private val PHONE_SEPARATORS = Regex("[\\s\\-().]")

    /**
     * Optional leading +, then 7 to 15 digits (15 is the E.164 maximum).
     */
    private val CALLABLE_NUMBER = Regex("^\\+?\\d{7,15}$")

    /**
     * Whether [phoneNumber] looks like a callable number in any country: an optional leading +,
     * then 7 to 15 digits, not all zeros. Separators are ignored. This checks the shape only,
     * not whether the number is valid for its country.
     */
    fun isCallableMobileNumber(phoneNumber: String?): Boolean {
        val number = phoneNumber?.replace(PHONE_SEPARATORS, "") ?: return false
        return CALLABLE_NUMBER.matches(number) && number.trimStart('+').any { it != '0' }
    }

    fun isValidMobileNumber(mobileNumber: String): Boolean = Patterns.PHONE.matcher(mobileNumber).matches() && validatePhoneNumber(mobileNumber)

    private fun validatePhoneNumber(phoneNumber: String): Boolean {
        val pattern = Pattern.compile(PHONE_NUMBER_REGEX)
        val matcher = pattern.matcher(phoneNumber)
        if (matcher.find()) {
            return false
        }
        return true
    }
}
