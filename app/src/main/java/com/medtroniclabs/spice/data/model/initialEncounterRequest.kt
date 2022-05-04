package com.medtroniclabs.spice.data.model

data class initialEncounterRequest(
    var diagnosis: InitialDiagnosis? = null,
    var patient_track_id: String? = null,
    var comorbidities: ArrayList<InitialComorbidities>? = null,
    var complications: ArrayList<InitialComplications>? = null,
    var is_pregnant: Boolean? = null,
    var lifestyle: ArrayList<InitialLifeStyle>? = null,
    var current_medication_details: InitialCurrentMedicationDetails? = null
)

data class InitialDiagnosis(
    var is_diabetes_diagnosis: Boolean? = null,
    var diabetes_patient_type: String? = null,
    var diabetes_year_of_diagnosis: String? = null,
    var is_htn_diagnosis: Boolean? = null,
    var htn_year_of_diagnosis: String? = null,
    var htn_patient_type: String? = null,
    var diabetes_diag_controlled_type: String? = null,
    var diabetes_diagnosis: String? = null
)

data class InitialComorbidities(
    var comorbidity_id: String,
    var other_comorbidity: String? = null,
    var name: String
)

data class InitialComplications(
    var complication_id: String,
    var other_complication: String? = null,
    var name: String
)

data class InitialLifeStyle(
    var lifestyle_answer: String? = null,
    var lifestyle_id: String? = null,
    var comments: String? = null,
    var is_answer_dependent: Boolean = false
)

data class InitialCurrentMedicationDetails(
    var is_adhering_current_med: Boolean? = null,
    var adhering_med_comment: String? = null,
    var is_drug_allergies: Boolean? = null,
    var allergies_comment: String? = null,
    var medications: ArrayList<CurrentMedicationRequest>? = null
)

data class CurrentMedicationRequest(
    val currentmedication_id: String,
    var other_complication: String? = null,
    var name: String
)