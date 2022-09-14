package com.medtroniclabs.spice.data.model

import com.medtroniclabs.spice.data.account.workflow.AccountWorkflow
import com.medtroniclabs.spice.db.tables.*

data class MetaDataResponse(
    val sites: ArrayList<SiteResponse>,
    val screening: FormResponse,
    val enrollment: FormResponse,
    val assessment: FormResponse,
    val operating_sites: ArrayList<SiteResponse>,
    val menus: ArrayList<ActivityObject>,
    val cvd_risk_algorithm: RiskFactorResponse,
    val default_site: SiteResponse,
    var countries: ArrayList<CountryEntity>,
    var counties: ArrayList<CountyEntity>,
    var sub_counties: ArrayList<SubCountyEntity>,
    var mental_health: ArrayList<MentalHealthModel>,
    var programs: ArrayList<ProgramEntity>,
    var symptoms: ArrayList<SymptomEntity>,
    var medical_compliances: ArrayList<MedicalComplianceEntity>,
    val diagnosis: ArrayList<DiagnosisEntity>,
    val clinical_workflow: WorkflowModel,
    var dosage_frequency: ArrayList<FrequencyEntity>,
    var reason: ArrayList<ShortageReasonEntity>,
    var units: ArrayList<UnitMetricEntity>,
    var operating_unit: String,
    var account: String,
    val nutrition_lifestyle: ArrayList<NutritionLifeStyle>? = null,
    val customized_workflows: ArrayList<AccountWorkflow>? = null
)