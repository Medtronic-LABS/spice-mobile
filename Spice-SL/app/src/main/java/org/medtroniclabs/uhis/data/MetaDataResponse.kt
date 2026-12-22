package org.medtroniclabs.uhis.data

import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.data.model.ShasthyaKormi
import org.medtroniclabs.uhis.data.model.ShasthyaShebika
import org.medtroniclabs.uhis.data.model.SubVillage
import org.medtroniclabs.uhis.db.entity.ChiefDomEntity
import org.medtroniclabs.uhis.db.entity.CulturesEntity
import org.medtroniclabs.uhis.db.entity.DiagnosisEntity
import org.medtroniclabs.uhis.db.entity.DistrictEntity
import org.medtroniclabs.uhis.db.entity.DivisionEntity
import org.medtroniclabs.uhis.db.entity.DosageFrequency
import org.medtroniclabs.uhis.db.entity.RiskClassificationModel
import org.medtroniclabs.uhis.db.entity.ShortageReasonEntity
import org.medtroniclabs.uhis.db.entity.SignsAndSymptomsEntity
import org.medtroniclabs.uhis.db.entity.UnitMetricEntity
import org.medtroniclabs.uhis.db.entity.VillageEntity

data class MetaDataResponse(
    val nearestHealthFacilities: List<HealthFacility>?,
    val defaultHealthFacility: HealthFacility?,
    val menu: Menu,
    val userProfile: UserProfile,
    val workflowIds: ArrayList<Long>?,
    val userHealthFacilities: List<HealthFacility>? = null,
    val identityTypes: ArrayList<IdentityType>? = null,
    val divisions: ArrayList<DivisionEntity>? = null,
    val districts: ArrayList<DistrictEntity>? = null,
    // Upazila
    val chiefdoms: ArrayList<ChiefDomEntity>? = null,
    // Unions
    val villages: List<VillageEntity>? = null,
    // Village
    val subVillages: List<SubVillage>? = null,
    val cultures: ArrayList<CulturesEntity>? = null,
    val appTypes: ArrayList<String>? = null,
    val remainingAttemptsCount: Int? = null,
    val consentForm: ConsentFormResponse? = null,
    val medicationInstructions: List<String>? = null,
    val shasthyaShebikas: List<ShasthyaShebika>? = null,
    val shasthyaKormis: List<ShasthyaKormi>? = null,
    val features: List<FeatureFlag?>? = null,
    val remainingAttemptsCountByType: RemainingAttemptsCountByType? = null,
    // Omitted by the server while its config-version flag is off.
    val configVersion: Long? = null,
)

/**
 * Maximum Tele Support call attempts per follow-up tab, from user-data. A missing or
 * non-positive value falls back to [MetaDataResponse.remainingAttemptsCount], then to the default
 * ([org.medtroniclabs.uhis.ui.followup.FollowUpDefinedParams.DEFAULT_MAX_CALL_ATTEMPTS]).
 *
 * The JSON keys are the tab types the app sends to the follow-up list API, so they must change
 * together with them.
 */
data class RemainingAttemptsCountByType(
    @SerializedName(DefinedParams.SCREENED) val screened: Int? = null,
    @SerializedName(DefinedParams.OVERDUE) val overdue: Int? = null,
    @SerializedName(DefinedParams.MISSEDVISIT) val missedVisit: Int? = null,
    @SerializedName(DefinedParams.LTF) val ltf: Int? = null,
) {
    /**
     * The value for [followUpType] (a tab type, e.g. `SCREENED`), or null when it isn't one.
     */
    fun forType(followUpType: String): Int? =
        when (followUpType) {
            DefinedParams.SCREENED -> screened
            DefinedParams.OVERDUE -> overdue
            DefinedParams.MISSEDVISIT -> missedVisit
            DefinedParams.LTF -> ltf
            else -> null
        }
}

data class Designation(
    val name: String? = null,
)

data class HealthFacility(
    val id: Long,
    val name: String,
    val type: String?,
    val district: District,
    val chiefdom: ChiefDom?,
    val chiefdomId: Long,
    val latitude: String?,
    val longitude: String?,
    val postalCode: String?,
    val language: String?,
    val tenantId: Long,
    val fhirId: String?,
    val clinicalWorkflows: ArrayList<ClinicalWorkflow>,
    val linkedVillages: ArrayList<Village>,
    val phuFocalPersonNumber: Long? = null,
)

data class District(
    val id: Long,
    val name: String?,
    val code: String?,
)

data class ChiefDom(
    val id: Long,
    val name: String?,
    val code: String?,
)

data class ClinicalWorkflow(
    val id: Long,
    val name: String,
    val moduleType: String,
    val workflowName: String,
    val countryId: Long,
    val active: Boolean? = false,
    val deleted: Boolean? = false,
    val displayOrder: Int,
    val conditions: ArrayList<ClinicalWorkflowCondition>? = null,
)

data class WorkflowManifest(
    val clinicalWorkflowId: Long,
    val manifest: JsonObject? = null,
    val manifestVersion: Int? = null,
)

data class ClinicalWorkflowCondition(
    val gender: String? = null,
    val maxAge: Int? = null,
    val minAge: Int? = null,
    val subModule: String? = null,
    val groupName: String? = null,
    val displayGroupName: String? = null,
    val moduleType: String,
    val category: String,
)

data class Village(
    val id: Long,
    val name: String,
    val code: String? = null,
    val chiefdomId: Long,
    val countryId: Long,
    val districtId: Long,
    val chiefdomCode: String? = null,
    val districtCode: String? = null,
)

data class Menu(
    val id: Long,
    val roleName: String,
    val menus: ArrayList<MenuDetail>?,
    val active: Boolean? = false,
    val deleted: Boolean? = false,
    val meta: List<String>? = null,
)

data class MenuDetail(
    val name: String,
    val order: Int,
    val displayValue: String? = null,
    val workflowName: String? = null,
)

data class UserProfile(
    val id: Long,
    val firstName: String?,
    val roles: List<Role>,
    val middleName: String?,
    val lastName: String?,
    val gender: String?,
    val phoneNumber: String?,
    val username: String,
    val countryCode: String?,
    val country: Country?,
    val fhirId: String?,
    val designation: Designation?,
    val organizations: List<Organization>? = null,
    val villages: List<VillageEntity>? = null,
    val tenantId: Long,
    val suiteAccess: List<String>? = null,
    val supervisor: Supervisor? = null,
)

data class Supervisor(
    val id: Long? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val gender: String? = null,
    val phoneNumber: String? = null,
    val username: String? = null,
    val countryCode: String? = null,
    val country: Country? = null,
    val roles: List<Role>? = null,
    val organizations: List<Organization>? = null,
    val tenantId: Long? = null,
    val fhirId: String? = null,
    val suiteAccess: List<String>? = null,
    val villages: List<Village>? = null,
    val defaultRoleName: String? = null,
)

data class Role(
    val id: Long,
    val name: String,
    val displayName: String?,
    val level: Int,
    val authority: String,
)

data class Country(
    val id: Long,
    val name: String,
    val phoneNumberCode: String,
    val unitMeasurement: String?,
    val regionCode: String,
    val tenantId: Long,
)

data class Organization(
    val id: Long,
    val formDataId: Long,
    val name: String,
    val sequence: String?,
    val parentOrganizationId: Long?,
)

data class FormRequest(
    val nonNcdWorkflowEnabled: Boolean? = null,
    val workflowIds: List<Long>,
)

data class FormResponse(
    val formData: List<FormData>? = null,
    val clinicalTools: List<ClinicalWorkflow>? = null,
    val workflowManifests: List<WorkflowManifest>? = null,
    val riskBands: JsonObject? = null,
    val id: Long,
    val enrollment: NcdFormData? = null,
    val screening: NcdFormData? = null,
    val assessment: NcdFormData? = null,
    val customizedWorkflow: List<NcdCustomizedWorkflow>? = null,
    val modelQuestions: List<ModelQuestion>? = null,
)

data class NcdFormData(
    val id: Long,
    val inputForm: String,
    val consentForm: String,
)

data class NcdCustomizedWorkflow(
    val viewScreens: List<String>,
    val formInput: String,
    val id: Long,
)

data class ModelQuestion(
    val type: String,
    val questions: String?,
)

data class FormData(
    val id: Long,
    val formInput: String,
    val formType: String,
    val workflowName: String? = null,
    val clinicalWorkflowId: Long? = null,
    val version: Long? = null,
)

data class FormMetaRequest(
    val metaNames: List<String>,
)

data class UserSymptomsEntity(
    val symptoms: ArrayList<SignsAndSymptomsEntity>,
    val cvdRiskAlgorithms: RiskFactorResponse? = null,
    val diagnosis: ArrayList<DiagnosisEntity>? = null,
    val units: ArrayList<UnitMetricEntity>? = null,
    val dosageFrequencies: ArrayList<DosageFrequency>? = null,
    val reasons: ArrayList<ShortageReasonEntity>? = null,
)

data class ConsentFormResponse(val household: String?, val householdCulture: String?, val enrollmentCulture: String?, val enrollment: String?)

data class RiskFactorResponse(
    @SerializedName("non_lab")
    var nonLab: ArrayList<RiskClassificationModel>?,
)
