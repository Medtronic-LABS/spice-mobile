package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName
import com.medtroniclabs.spice.data.account.workflow.AccountWorkflow
import com.medtroniclabs.spice.db.tables.*

data class MetaDataResponse(
    val sites: ArrayList<SiteResponse>,
    val screening: FormResponse,
    val enrollment: FormResponse,
    val assessment: FormResponse,
    @SerializedName("operating_sites")
    val operatingSites: ArrayList<SiteResponse>,
    val menus: ArrayList<ActivityObject>,
    @SerializedName("cvd_risk_algorithm")
    val cvdRiskAlgorithm: RiskFactorResponse,
    @SerializedName("default_site")
    val defaultSite: SiteResponse,
    var countries: ArrayList<CountryEntity>,
    var counties: ArrayList<CountyEntity>,
    @SerializedName("sub_counties")
    var subCounties: ArrayList<SubCountyEntity>,
    @SerializedName("mental_health")
    var mentalHealth: ArrayList<MentalHealthModel>,
    var programs: ArrayList<ProgramEntity>,
    var symptoms: ArrayList<SymptomEntity>,
    @SerializedName("medical_compliances")
    var medicalCompliances: ArrayList<MedicalComplianceEntity>,
    val diagnosis: ArrayList<DiagnosisEntity>,
    @SerializedName("clinical_workflow")
    val clinicalWorkflow: WorkflowModel,
    @SerializedName("dosage_frequency")
    var dosageFrequency: ArrayList<FrequencyEntity>,
    var reason: ArrayList<ShortageReasonEntity>,
    var units: ArrayList<UnitMetricEntity>,
    @SerializedName("operating_unit")
    var operatingUnit: String,
    var account: String,
    @SerializedName("nutrition_lifestyle")
    val nutritionLifestyle: ArrayList<NutritionLifeStyle>? = null,
    @SerializedName("customized_workflows")
    val customizedWorkflows: ArrayList<AccountWorkflow>? = null
)