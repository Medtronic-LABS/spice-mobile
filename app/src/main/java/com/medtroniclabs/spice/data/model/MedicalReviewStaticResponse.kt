package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName
import com.medtroniclabs.spice.db.tables.*

data class MedicalReviewStaticResponse(
    val comorbidity: ArrayList<ComorbidityEntity>,
    val complication: ArrayList<ComplicationEntity>,
    @SerializedName("current_medication")
    val currentMedication: ArrayList<CurrentMedicationEntity>,
    @SerializedName("physical_examination")
    val physicalExamination: ArrayList<PhysicalExaminationEntity>,
    val lifestyle: ArrayList<LifestyleEntity>,
    val complaints: ArrayList<ComplaintsEntity>,
    @SerializedName("treatment_plan_form_data")
    val treatmentPlanFormData: TreatmentPlanModel? = null
)
