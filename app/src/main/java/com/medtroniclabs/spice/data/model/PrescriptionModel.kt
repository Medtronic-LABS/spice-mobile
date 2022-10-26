package com.medtroniclabs.spice.data.model

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.android.parcel.Parcelize
import java.util.*

@Parcelize
data class PrescriptionModel(
    var _id: String? = null,
    @SerializedName("is_deleted")
    var isDeleted: Boolean? = null,
    var medication: String? = null,
    @SerializedName("dosage_form")
    var dosageForm: String? = null,
    @SerializedName("dosage_unit")
    var dosageUnit: String? = null,
    @SerializedName("dosage_frequency")
    var dosageFrequency: String? = null,
    @SerializedName("prescribed_days")
    var prescribedDays: Int? = null,
    @SerializedName("prescription_remaning_days")
    var prescriptionRemaningDays: Int? = null,
    @SerializedName("prescribed_since")
    var prescribedSince: String? = null,
    @SerializedName("end_date")
    var endDate: String? = null,
    @SerializedName("medication_name")
    var medicationName: String? = null,
    @SerializedName("dosage_name")
    var dosageName: String? = null,
    var classification: String? = null,
    @SerializedName("classification_name")
    var classificationName: String? = null,
    @SerializedName("brand_name")
    var brandName: String? = null,
    @SerializedName("dosage_unit_value")
    var dosageUnitValue: String? = null,
    @SerializedName("dosage_unit_name")
    var dosageUnitName: String? = null,
    @SerializedName("dosage_frequency_name")
    var dosageFrequencyName: String? = null,
    @SerializedName("instruction_note")
    var instructionNote: String? = null,
    @SerializedName("discontinued_on")
    var discontinuedOn: String? = null,
    @SerializedName("dosage_form_name")
    var dosageFormName: String? = null,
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