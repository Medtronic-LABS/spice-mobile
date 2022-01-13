package com.mdtlabs.ncd.common

import android.text.InputFilter
import java.util.regex.Pattern

class CustomInputFilter {

    val filter = arrayListOf<InputFilter>()

    fun addDecimalPlaceInputFilter(digitsBeforeZero: Int, digitsAfterZero: Int) {
        filter += InputFilter { source, _, _, dest, dstart, dend ->
            val value = if (source.isEmpty()) {
                dest.removeRange(dstart, dend)
            } else {
                StringBuilder(dest).insert(dstart, source)
            }
            val matcher =
                Pattern.compile("[0-9]{0,$digitsBeforeZero}+((\\.[0-9]{0,$digitsAfterZero})?)||(\\.)?")
                    .matcher(value)
            if (!matcher.matches()) "" else null
        }
    }

    fun addRestrictCharSetInputFilter(blockedCharacterSet: String) {
        filter += InputFilter { source, _, _, dest, dstart, dend ->
            when {
                source != null && source.contains(blockedCharacterSet) -> {
                    ""
                }
                else ->
                    source ?: ""
            }
        }
    }

}