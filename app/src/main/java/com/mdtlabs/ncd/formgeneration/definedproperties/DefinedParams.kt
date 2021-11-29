package com.mdtlabs.ncd.formgeneration.definedproperties

import com.mdtlabs.ncd.data.ui.BpModel

object DefinedParams {

    // visibility related values
    const val VISIBLE = "visible"
    const val INVISIBLE = "invisible"
    const val GONE = "gone"

    // radio group option field
    const val NAME = "name"
    const val SSP16 = 16
    const val SSP14 = 14

    const val ACTION_FORM_SUBMISSION = "formSubmission"

    // age view type related
    const val DateOfBirth = "dob"
    const val AgeInYears = "age"

    // BP view type related
    const val Systolic = "systolic"
    const val Diastolic = "diastolic"
    const val Pulse = "pulse"

    const val ID = "id"

    const val Screening = "screening"
    const val Enrolment = "enrolment"

    // Risk Calculation factors
    const val Height = "height"
    const val Weight = "weight"
    const val Gender = "gender"
    const val Smoker = "smoker"
    const val Age = "age"
    const val Yes = "yes"
    const val Hour = "hour"
    const val Minute = "minute"
    const val AM_PM = "am/pm"

    fun getEmptyBpReading(size: Int): ArrayList<BpModel> {
        val list = ArrayList<BpModel>()
        for (i in 1..size) {
            list.add(BpModel(isEnabled = i==1))
        }
        return list
    }

    const val Category = "Category"
    const val Type = "Type"

    const val Ward = "Ward"
    const val Diagnosis = "Diagnosis"
    const val nationalId = "nationalId"
    const val isMandatory = "isMandatory"
    const val id = "id"
}