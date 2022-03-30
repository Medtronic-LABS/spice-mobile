package com.mdtlabs.ncd.ui.medicalreview

import android.graphics.Bitmap

interface SignatureListener {
    fun applySignature(signature: Bitmap)
}