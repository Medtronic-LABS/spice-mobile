package com.medtroniclabs.spice.data.model

import com.medtroniclabs.spice.db.tables.*

data class MedicalReviewStaticResponse(
    val comorbidity: ArrayList<ComorbidityEntity>,
    val complication: ArrayList<ComplicationEntity>,
    val current_medication: ArrayList<CurrentMedicationEntity>,
    val physical_examination: ArrayList<PhysicalExaminationEntity>,
    val lifestyle: ArrayList<LifestyleEntity>,
    val complaints: ArrayList<ComplaintsEntity>,
    val treatment_plan_form_data: TreatmentPlanModel? = null,
    val nutrition_lifestyle: ArrayList<NutritionLifeStyle>? = null
)
