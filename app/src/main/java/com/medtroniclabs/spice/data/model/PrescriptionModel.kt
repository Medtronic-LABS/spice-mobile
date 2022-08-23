package com.medtroniclabs.spice.data.model

import android.os.Parcelable
import kotlinx.android.parcel.Parcelize
import java.util.*

@Parcelize
data class PrescriptionModel(
    var _id: String? = null,
    var is_deleted: Boolean? = null,
    var medication: String? = null,
    var dosage_form: String? = null,
    var dosage_unit: String? = null,
    var dosage_frequency: String? = null,
    var prescribed_days: Int? = null,
    var prescription_remaning_days: Int? = null,
    var prescribed_since: String? = null,
    var end_date: String? = null,
    var medication_name: String? = null,
    var dosage_name: String? = null,
    var classification: String? = null,
    var classification_name: String? = null,
    var brand_name: String? = null,
    var dosage_unit_value: String? = null,
    var dosage_unit_name: String? = null,
    var dosage_frequency_name: String? = null,
    var instruction_note: String? = null,
    var discontinued_on: String? = null,
    var dosage_form_name: String? = null,
) : Parcelable {
    var datetime :Long ?= null
    init {
        datetime = Calendar.getInstance().timeInMillis
    }
    var filledPrescriptionDays: Int? = null
    var isEdit: Boolean = false
    var isEdited: Boolean = false
    var isInstructionUpdated = false
    var enteredDosageUnitValue: String? = null
    var dosage_form_name_entered: String? = null
    var dosage_unit_selected: String? = null
    var dosage_unit_name_entered: String? = null
    var dosage_frequency_name_entered: String? = null
    var dosage_frequency_entered: String? = null
    var instruction_entered: String? = null
}