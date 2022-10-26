package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class InitialEncounterRequest(
    var diagnosis: InitialDiagnosis? = null,
    var comorbidities: ArrayList<InitialComorbidities>? = null,
    var complications: ArrayList<InitialComplications>? = null,
    @SerializedName("is_pregnant")
    var isPregnant: Boolean? = null,
    var lifestyle: ArrayList<InitialLifeStyle>? = null,
    @SerializedName("current_medication_details")
    var currentMedicationDetails: InitialCurrentMedicationDetails? = null
)

data class InitialDiagnosis(
    @SerializedName("is_diabetes_diagnosis")
    var isDiabetesDiagnosis: Boolean? = null,
    @SerializedName("diabetes_patient_type")
    var diabetesPatientType: String? = null,
    @SerializedName("diabetes_year_of_diagnosis")
    var diabetesYearOfDiagnosis: String? = null,
    @SerializedName("is_htn_diagnosis")
    var isHtnDiagnosis: Boolean? = null,
    @SerializedName("htn_year_of_diagnosis")
    var htnYearOfDiagnosis: String? = null,
    @SerializedName("htn_patient_type")
    var htnPatientType: String? = null,
    @SerializedName("diabetes_diag_controlled_type")
    var diabetesDiagControlledType: String? = null,
    @SerializedName("diabetes_diagnosis")
    var diabetesDiagnosis: String? = null
)

data class InitialComorbidities(
    @SerializedName("comorbidity_id")
    var comorbidityId: String,
    @SerializedName("other_comorbidity")
    var otherComorbidity: String? = null,
    var name: String
)

data class InitialComplications(
    @SerializedName("complication_id")
    var complicationId: String,
    @SerializedName("other_complication")
    var otherComplication: String? = null,
    var name: String
)

data class InitialLifeStyle(
    @SerializedName("lifestyle_answer")
    var lifestyleAnswer: String? = null,
    @SerializedName("lifestyle_id")
    var lifestyleId: String? = null,
    var comments: String? = null,
    @SerializedName("is_answer_dependent")
    var isAnswerDependent: Boolean = false
)

data class InitialCurrentMedicationDetails(
    @SerializedName("is_adhering_current_med")
    var isAdheringCurrentMed: Boolean? = null,
    @SerializedName("adhering_med_comment")
    var adheringMedComment: String? = null,
    @SerializedName("is_drug_allergies")
    var isDrugAllergies: Boolean? = null,
    @SerializedName("allergies_comment")
    var allergiesComment: String? = null,
    var medications: ArrayList<CurrentMedicationRequest>? = null
)

data class CurrentMedicationRequest(
    @SerializedName("currentmedication_id")
    val currentmedicationId: String,
    @SerializedName("other_complication")
    var otherComplication: String? = null,
    var name: String,
    var type: String
)