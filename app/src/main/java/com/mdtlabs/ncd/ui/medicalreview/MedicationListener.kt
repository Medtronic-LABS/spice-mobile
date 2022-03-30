package com.mdtlabs.ncd.ui.medicalreview

interface MedicationListener {
    fun openMedicalHistory(prescriptionId: String)
    fun updateView(isEmpty: Boolean)
    fun deleteMedication(pos: Int, prescriptionId: String?)
}