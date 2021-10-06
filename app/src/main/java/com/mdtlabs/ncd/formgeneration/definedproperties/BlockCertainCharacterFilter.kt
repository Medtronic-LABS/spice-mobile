package com.mdtlabs.ncd.formgeneration.definedproperties

import android.text.InputFilter
import android.text.Spanned

class BlockCertainCharacterFilter(val blockedCharacterSet: String) : InputFilter {
    override fun filter(
        source: CharSequence?,
        start: Int,
        end: Int,
        dest: Spanned?,
        dstart: Int,
        dend: Int
    ): CharSequence {

        if (source != null && blockedCharacterSet.contains(source)) {
            return ""
        }
        return source?:""
    }
}