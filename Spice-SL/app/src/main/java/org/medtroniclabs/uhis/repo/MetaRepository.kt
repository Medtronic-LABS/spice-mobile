package org.medtroniclabs.uhis.repo

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.db.AnalyticsRepository
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.ConsentFormType
import org.medtroniclabs.uhis.common.DateUtils
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.common.RiskBands
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.ClinicalWorkflow
import org.medtroniclabs.uhis.data.ConsentFormResponse
import org.medtroniclabs.uhis.data.FormData
import org.medtroniclabs.uhis.data.FormMetaRequest
import org.medtroniclabs.uhis.data.FormRequest
import org.medtroniclabs.uhis.data.FormResponse
import org.medtroniclabs.uhis.data.HealthFacility
import org.medtroniclabs.uhis.data.MenuDetail
import org.medtroniclabs.uhis.data.MetaDataResponse
import org.medtroniclabs.uhis.data.UserProfile
import org.medtroniclabs.uhis.data.UserSymptomsEntity
import org.medtroniclabs.uhis.data.WorkflowManifest
import org.medtroniclabs.uhis.data.model.ShasthyaKormi
import org.medtroniclabs.uhis.data.model.ShasthyaShebika
import org.medtroniclabs.uhis.data.model.SubVillage
import org.medtroniclabs.uhis.data.ncd.DeviceDetails
import org.medtroniclabs.uhis.data.ncd.NCDSupportRequest
import org.medtroniclabs.uhis.db.entity.ClinicalWorkflowConditionEntity
import org.medtroniclabs.uhis.db.entity.ClinicalWorkflowEntity
import org.medtroniclabs.uhis.db.entity.ConsentForm
import org.medtroniclabs.uhis.db.entity.CulturesEntity
import org.medtroniclabs.uhis.db.entity.FormEntity
import org.medtroniclabs.uhis.db.entity.HealthFacilityEntity
import org.medtroniclabs.uhis.db.entity.LinkedVillageEntity
import org.medtroniclabs.uhis.db.entity.MemberAssessmentHistoryEntity
import org.medtroniclabs.uhis.db.entity.MenuEntity
import org.medtroniclabs.uhis.db.entity.NCDAssessmentClinicalWorkflow
import org.medtroniclabs.uhis.db.entity.PregnancyDetail
import org.medtroniclabs.uhis.db.entity.RiskClassificationModel
import org.medtroniclabs.uhis.db.entity.RiskFactorEntity
import org.medtroniclabs.uhis.db.entity.ShasthyaKormiEntity
import org.medtroniclabs.uhis.db.entity.ShasthyaKormiLinkedVillageEntity
import org.medtroniclabs.uhis.db.entity.ShasthyaShebikaEntity
import org.medtroniclabs.uhis.db.entity.ShasthyaShebikaLinkedVillageEntity
import org.medtroniclabs.uhis.db.entity.SignsAndSymptomsEntity
import org.medtroniclabs.uhis.db.entity.SubVillageEntity
import org.medtroniclabs.uhis.db.entity.UserProfileEntity
import org.medtroniclabs.uhis.db.entity.VillageEntity
import org.medtroniclabs.uhis.db.entity.resolveDefaultChiefdom
import org.medtroniclabs.uhis.db.local.RoomHelper
import org.medtroniclabs.uhis.model.CultureLocaleModel
import org.medtroniclabs.uhis.model.MemberClinicalProfileModel
import org.medtroniclabs.uhis.network.ApiHelper
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.FamilyPlanningMethods
import org.medtroniclabs.uhis.ui.assessment.rmnch.PregnancyCohortRules
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH
import org.medtroniclabs.uhis.ui.assessment.utils.AssessmentUtil
import org.medtroniclabs.uhis.ui.boarding.ResourceLoadingSyncProgress
import org.medtroniclabs.uhis.ui.patient.UIConstants.SCREENING_UNIQUE_ID
import org.medtroniclabs.uhis.workflow.VisitRules
import org.medtroniclabs.uhis.workflow.WorkflowRegistry
import timber.log.Timber
import java.lang.reflect.Type
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class MetaRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private var apiHelper: ApiHelper,
    private var roomHelper: RoomHelper,
    private val analyticsRepository: AnalyticsRepository,
) {
    suspend fun updateDeviceDetails(deviceDetails: DeviceDetails): Resource<DeviceDetails> =
        try {
            val response = apiHelper.updateDeviceDetails(deviceDetails)
            if (response.isSuccessful) {
                val responseBody = response.body()
                if (responseBody?.status == true) {
                    Resource(state = ResourceState.SUCCESS)
                } else {
                    Resource(state = ResourceState.ERROR)
                }
            } else {
                Resource(state = ResourceState.ERROR)
            }
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    /**
     * Checks whether the installed app version is still allowed by the backend.
     *
     * Result semantics:
     *  - SUCCESS + optionalData == true  -> Update REQUIRED (data carries the server message, if any).
     *  - SUCCESS + optionalData == false -> Up-to-date.
     *  - ERROR                           -> Check failed (network/parse). Callers should fail open.
     */
    suspend fun checkAppVersion(): Resource<String> =
        try {
            val response = apiHelper.checkAppVersion()
            if (response.isSuccessful) {
                val body = response.body()
                if (body?.entity == false) {
                    Resource(
                        state = ResourceState.SUCCESS,
                        data = body.message,
                        optionalData = true,
                    )
                } else {
                    Resource(state = ResourceState.SUCCESS, optionalData = false)
                }
            } else {
                Resource(state = ResourceState.ERROR)
            }
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    /**
     * What one config pull downloaded, held in memory until all of its calls have succeeded, so a pull that
     * does not finish writes nothing to the database.
     */
    private class PulledConfig(
        val meta: MetaDataResponse,
        /** Null for roles that have no forms (health educators and tele-counselors). */
        val forms: PulledForms?,
        /** Null when form metadata was not requested; the symptom list is then cleared. */
        val formMetadata: UserSymptomsEntity?,
    )

    private class PulledForms(
        val response: FormResponse,
        val formData: List<FormData>,
        val clinicalTools: List<ClinicalWorkflow>,
    )

    /**
     * Pulls the config in two phases so an interrupted pull never leaves mixed or empty tables:
     *
     * 1. [downloadConfig] makes all three calls and keeps the answers in memory. The database is not touched,
     *    so a failed call, a lost connection or a killed app leaves the previous, complete config in place.
     * 2. [applyConfig] replaces the config tables inside one Room transaction. If it throws, or the process
     *    dies before the commit, SQLite rolls everything back. [storeLocationData] is true only from
     *    [org.medtroniclabs.uhis.ui.boarding.viewmodel.ResourceLoadingViewModel]: that pull replaces
     *    upazila, union, village, district, division, and the shasthya shebika and shasthya kormi lists. Every
     *    other pull leaves those tables unchanged.
     *
     * The applied config version is the body's [MetaDataResponse.configVersion], stored after the commit.
     * This is the only write. The version check must not overwrite it with GET /config-version: that number
     * can move before this body does, and storing it would skip the pull that actually carries the new config.
     * If the app dies between the commit and this write, the next version check pulls once more.
     */
    suspend fun getMetaDataInformation(
        changeFacility: Boolean,
        onProgress: ((Int) -> Unit)? = null,
        storeLocationData: Boolean = false,
    ): Resource<Boolean> =
        try {
            withContext(Dispatchers.IO) {
                val pulled = downloadConfig(onProgress)
                if (pulled == null) {
                    Resource(state = ResourceState.ERROR)
                } else {
                    val afterCommit = AfterCommit()
                    roomHelper.runInTransaction { applyConfig(pulled, changeFacility, afterCommit, storeLocationData) }
                    afterCommit.run()
                    onProgress?.invoke(ResourceLoadingSyncProgress.METADATA_PHASE_COMPLETE)
                    // Only after the commit above; stays untouched when the server sends no version.
                    // The same number is reported to analytics, so the version is not only on this phone.
                    val pulledConfigVersion: Long? = pulled.meta.configVersion
                    pulledConfigVersion?.let { version ->
                        ConfigVersionStore.put(version)
                        analyticsRepository.logEvent(
                            eventName = AnalyticsDefinedParams.CONFIG_VERSION_APPLIED,
                            additionalParams = mapOf(AnalyticsDefinedParams.APPLIED_CONFIG_VERSION to version),
                        )
                    }
                    Resource(state = ResourceState.SUCCESS)
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Config pull failed")
            Resource(state = ResourceState.ERROR)
        }

    /** Phase 1 of a config pull: the three downloads. Null when a call fails or its answer is unusable. */
    private suspend fun downloadConfig(onProgress: ((Int) -> Unit)?): PulledConfig? {
        val response = apiHelper.getMetaDataInformation()
        if (!(response.isSuccessful && response.body()?.status == true)) return null
        val meta = response.body()?.entity ?: return null
        onProgress?.invoke(ResourceLoadingSyncProgress.USER_DATA_COMPLETE)

        // Health educators and tele-counselors provide only tele-support, so neither forms nor
        // form metadata are required for these roles.
        val isTeleSupportOnly = CommonUtils.isHealthEducator() || CommonUtils.isTeleCounselor()

        var forms: PulledForms? = null
        if (!isTeleSupportOnly) {
            val formsResponse =
                apiHelper.getForms(
                    FormRequest(
                        nonNcdWorkflowEnabled = true, // CommonUtils.isCommunity() = True
                        meta.workflowIds.orEmpty(),
                    ),
                )
            if (!(formsResponse.isSuccessful && formsResponse.body()?.status == true)) return null
            val formsEntity = formsResponse.body()?.entity ?: return null
            forms =
                PulledForms(
                    response = formsEntity,
                    formData = formsEntity.formData ?: return null,
                    clinicalTools = formsEntity.clinicalTools ?: return null,
                )
        }
        onProgress?.invoke(ResourceLoadingSyncProgress.FORMS_COMPLETE)

        // Ensure the CVD risk classification table is always requested even when
        // the menu config doesn't list it, otherwise the backend skips it.
        val formMetaNames = meta.menu.meta
            .orEmpty()
            .toMutableList()
        if (!formMetaNames.contains(DefinedParams.META_RISK_ALGORITHM)) {
            formMetaNames.add(DefinedParams.META_RISK_ALGORITHM)
        }
        var formMetadata: UserSymptomsEntity? = null
        // Health educators and tele-counselors do not use service forms,
        // so form metadata is not required for these roles.
        if (!isTeleSupportOnly && formMetaNames.isNotEmpty()) {
            val metadataResponse = apiHelper.getFormMetadata(FormMetaRequest(formMetaNames))
            if (!(metadataResponse.isSuccessful && metadataResponse.body()?.status == true)) return null
            formMetadata = metadataResponse.body()?.entity ?: return null
        }
        onProgress?.invoke(ResourceLoadingSyncProgress.FORM_METADATA_COMPLETE)
        return PulledConfig(meta, forms, formMetadata)
    }

    /**
     * Phase 2 of a config pull: replaces config tables from [pulled]. Runs inside one Room transaction, so
     * it either completes or leaves the previous config untouched. Nothing in here may write to
     * [SecuredPreference] or to an in-memory registry directly: that state is not rolled back with the
     * transaction, so it goes through [afterCommit].
     *
     * [storeLocationData] is true only for the login pull from ResourceLoadingViewModel. That pull
     * replaces upazila, union, village, district, division, and the shasthya shebika and shasthya kormi lists.
     * Home and the scheduled sync leave the default false and keep the lists from the last login.
     */
    private suspend fun applyConfig(
        pulled: PulledConfig,
        changeFacility: Boolean,
        afterCommit: AfterCommit,
        storeLocationData: Boolean,
    ) {
        with(roomHelper) {
            pulled.meta.apply {
                val nurseVillageIds = villages?.map { it.id }?.toSet() ?: emptySet()
                saveHealthFacilityInDb(
                    filterNearestHealthFacilitiesByLinkedVillages(
                        nearestHealthFacilities.orEmpty(),
                        nurseVillageIds,
                    ),
                    defaultHealthFacility?.id ?: 0,
                    userHealthFacilities,
                )
                // Linked villages belong with the location lists. Only the login pull replaces them.
                if (storeLocationData) {
                    saveUserLinkedVillages(userHealthFacilities)
                }
                afterCommit.queue {
                    SecuredPreference.putString(
                        SecuredPreference.EnvironmentKey.DEFAULT_SITE_ID.name,
                        defaultHealthFacility?.fhirId ?: "",
                    )
                }

                // Upazila, union, village, and the people tied to those villages.
                // Only the login pull replaces them.
                if (storeLocationData) {
                    chiefdoms?.let { chiefdomList ->
                        resolveDefaultChiefdom(chiefdomList)?.let {
                            afterCommit.queue {
                                SecuredPreference.putLong(SecuredPreference.EnvironmentKey.DEFAULT_CHIEFDOM_ID_FOR_NURSE.name, it.id)
                            }
                        }

                        roomHelper.deleteChiefDoms()
                        roomHelper.saveChiefDoms(chiefdomList)
                    }

                    deleteAllVillages()
                    saveVillage(modifiedVillages(villages, userProfile.villages))
                    afterCommit.queue { saveLinkedVillageIds(villages) }
                    if (CommonUtils.isNurse() || CommonUtils.isCHCP()) {
                        saveSubVillages(subVillages)
                    } else if (CommonUtils.isFo()) {
                        // FO registers external members by Upazila/Union/Village, including Non-Rural
                        // unions that have no SS, so keep the full list alongside the SS-linked ones.
                        val ssSubVillages = shasthyaShebikas?.flatMap { it.subVillages ?: emptyList() }
                        saveSubVillages(
                            if (subVillages == null && ssSubVillages == null) {
                                null
                            } else {
                                (subVillages.orEmpty() + ssSubVillages.orEmpty()).distinctBy { it.id }
                            },
                        )
                    } else {
                        // Save SubVillages which are linked to shasthya shebikas
                        saveSubVillages(shasthyaShebikas?.flatMap { it.subVillages ?: emptyList() })
                    }
                    // Save ShasthyaShebikas (includes saving linked subVillages)
                    saveShasthyaShebikas(shasthyaShebikas)
                    saveShasthyaKormisFromMeta(shasthyaKormis)
                }
                saveConsentForm(consentForm)
                afterCommit.queue { saveFhirId(userProfile.fhirId, defaultHealthFacility, changeFacility) }
                saveUserProfileDetailsInDb(userProfile)
                afterCommit.queue { savePeerSupervisorId(userProfile) }
                afterCommit.queue {
                    SecuredPreference.putFeatures(features)
                    SecuredPreference.putTeleSupportMaxAttempts(remainingAttemptsCountByType, remainingAttemptsCount)
                }
                afterCommit.queue {
                    appTypes?.forEach {
                        when (it) {
                            DefinedParams.COMMUNITY -> SecuredPreference.putBoolean(
                                SecuredPreference.EnvironmentKey.IS_COMMUNITY.name,
                                true,
                            )

                            DefinedParams.NON_COMMUNITY -> SecuredPreference.putBoolean(
                                SecuredPreference.EnvironmentKey.IS_NON_COMMUNITY.name,
                                true,
                            )
                        }
                    }
                }
                saveMenusInDb(menu.menus.orEmpty(), menu.roleName)
                identityTypes?.let { types ->
                    afterCommit.queue { SecuredPreference.putIdentityTypes(types) }
                }
                if (storeLocationData) {
                    divisions?.let { divisionList ->
                        roomHelper.deleteDivisions()
                        roomHelper.saveDivisions(divisionList)
                    }
                    districts?.let { districtList ->
                        roomHelper.deleteDistricts()
                        roomHelper.saveDistricts(districtList)
                    }
                }
                cultures?.let { cultureList ->
                    roomHelper.deleteCultures()
                    roomHelper.saveCultures(cultureList)
                    afterCommit.queue { updateCulturesMeta(cultureList) }
                }
            }

            pulled.forms?.let { forms ->
                saveFormsInDb(forms.formData)
                forms.response.screening?.let {
                    roomHelper.insertConsentForm(
                        ConsentForm(
                            type = SCREENING_UNIQUE_ID,
                            content = it.consentForm,
                        ),
                    )
                }
                afterCommit.queue { RiskBands.refresh(forms.response.riskBands?.toString()) }
                saveClinicalWorkflowsInDb(forms.clinicalTools, forms.response.workflowManifests, afterCommit)
            }

            val formMetadata = pulled.formMetadata
            if (formMetadata == null) {
                roomHelper.deleteAllSymptoms()
            } else {
                saveFormMetadataInDb(formMetadata)
            }
        }
    }

    /** Replaces the symptom list and the other form-metadata lists. Part of [applyConfig]'s transaction. */
    private suspend fun saveFormMetadataInDb(res: UserSymptomsEntity) {
        res.symptoms.let { symptoms ->
            roomHelper.deleteAllSymptoms()
            val maxId = symptoms.maxOfOrNull { symptom -> symptom._id } ?: 0L
            symptoms.filter { symptom -> symptom.type != FamilyPlanningMethods }.let {
                roomHelper.insertSymptoms(it)
            }
            symptoms
                .filter { symptom -> symptom.type.equals(FamilyPlanningMethods, true) }
                .sortedBy { symptom -> symptom.displayOrder }
                .let { list ->
                    roomHelper.insertSymptoms(
                        convertFamilyPlanningMethodToSymptoms(
                            list,
                            maxId,
                        ),
                    )
                }
        }

        res.units?.let {
            roomHelper.deleteUnitMetric()
            roomHelper.saveUnitMetric(it)
        }

        res.dosageFrequencies?.let {
            roomHelper.deleteDosageFrequencyList()
            roomHelper.saveDosageFrequencyList(it)
        }

        res.diagnosis?.let {
            roomHelper.deleteDiagnosisList()
            roomHelper.saveDiagnosis(it)
        }

        res.reasons?.let {
            roomHelper.deleteNCDShortageReason()
            roomHelper.saveNCDShortageReason(it)
        }

        res.cvdRiskAlgorithms?.nonLab?.let { nonLab ->
            val baseType: Type =
                object :
                    TypeToken<ArrayList<RiskClassificationModel>>() {}.type
            val resultString = Gson().toJson(
                nonLab,
                baseType,
            )
            roomHelper.run {
                deleteRiskFactor()
                insertRiskFactor(
                    RiskFactorEntity(
                        nonLabEntity = resultString,
                    ),
                )
            }
        }
    }

    /**
     * Foreground / pre-sync config version check. No-op (no network re-pull) unless GET /config-version
     * differs from the applied one; never throws. A re-pull stores the configVersion on the metadata body
     * ([getMetaDataInformation]), not the number this check returned. An unchanged check reports the stored
     * version to analytics once per process, so a phone that already applied a version is visible off the device.
     *
     * Location lists are not replaced here. [storeLocationData] stays false, so upazila, union, village,
     * district, division, and the shasthya shebika and shasthya kormi lists remain as the last login stored them.
     */
    suspend fun refreshConfigIfVersionChanged(): ConfigRefreshResult {
        val result = ConfigVersionRefresher.refresh(
            fetchServerVersion = {
                val response = apiHelper.getConfigVersion()
                if (response.isSuccessful) response.body()?.entity else throw IllegalStateException("HTTP ${response.code()}")
            },
            appliedVersion = { ConfigVersionStore.get() },
            repull = { getMetaDataInformation(changeFacility = false, storeLocationData = false).state == ResourceState.SUCCESS },
        )
        if (result == ConfigRefreshResult.UNCHANGED && AppliedConfigVersionReporter.claimInUseReport()) {
            ConfigVersionStore.get()?.let { version ->
                analyticsRepository.logEvent(
                    eventName = AnalyticsDefinedParams.CONFIG_VERSION_IN_USE,
                    additionalParams = mapOf(AnalyticsDefinedParams.APPLIED_CONFIG_VERSION to version),
                )
            }
        }
        return result
    }

    private fun updateCulturesMeta(cultureList: ArrayList<CulturesEntity>) {
        val currentLocaleId = SecuredPreference.getCultureId()
        for (i in cultureList.indices) {
            if (currentLocaleId <= 0) {
                if (cultureList[i].name.contains(DefinedParams.EN_LOCALE, ignoreCase = true)) {
                    SecuredPreference.setUserPreference(
                        cultureList[i].id,
                        cultureList[i].name,
                        false,
                    )
                    break
                }
            } else if (cultureList[i].id == currentLocaleId) {
                val isEnabled = CommonUtils.checkIfTranslationEnabled(cultureList[i].name)
                SecuredPreference.setUserPreference(
                    cultureList[i].id,
                    cultureList[i].name,
                    isEnabled,
                )
                break
            }
        }
    }

    private fun modifiedVillages(
        allVillages: List<VillageEntity>?,
        userVillages: List<VillageEntity>?,
    ): List<VillageEntity> {
        allVillages?.forEach { root ->
            root.isUserVillage = userVillages?.firstOrNull { it.id == root.id } != null
        }
        return allVillages ?: emptyList()
    }

    /** Stores the ids of the user's villages once [modifiedVillages] has flagged them. */
    private fun saveLinkedVillageIds(allVillages: List<VillageEntity>?) {
        if (!allVillages.isNullOrEmpty()) {
            val storedVillages = SecuredPreference.getLongList(SecuredPreference.EnvironmentKey.LINKED_VILLAGE_IDS.name)
            val newVillages = allVillages.filter { it.isUserVillage }.map { it.id }
            val hasChanges = storedVillages.isEmpty() || storedVillages.toSet() != newVillages.toSet()
            if (hasChanges) {
                SecuredPreference.saveLongList(SecuredPreference.EnvironmentKey.LINKED_VILLAGE_IDS.name, newVillages)
            }
        }
    }

    private suspend fun saveUserLinkedVillages(userHealthFacilities: List<HealthFacility>?) {
        val linkedVillages = mutableListOf<LinkedVillageEntity>()
        userHealthFacilities?.let { facilities ->
            facilities.forEach { facility ->
                val list = facility.linkedVillages
                    .map {
                        LinkedVillageEntity(
                            villageId = it.id,
                            tenantId = facility.tenantId,
                            name = it.name,
                            villagecode = it.code,
                            chiefdomId = it.chiefdomId,
                            countryId = it.countryId,
                            districtId = it.districtId,
                            districtCode = it.districtCode,
                            chiefdomCode = it.chiefdomCode,
                        )
                    }.toList()

                linkedVillages.addAll(list)
            }
        }

        roomHelper.deleteAllLinkedVillages()
        roomHelper.insertLinkedVillages(linkedVillages)
    }

    private suspend fun saveConsentForm(consentForm: ConsentFormResponse?) {
        roomHelper.deleteAllConsentForm()
        consentForm?.let { forms ->
            forms.household?.let {
                roomHelper.insertConsentForm(
                    ConsentForm(
                        type = ConsentFormType.Household,
                        content = it,
                    ),
                )
            }
            forms.householdCulture?.let {
                roomHelper.insertConsentForm(
                    ConsentForm(
                        type = ConsentFormType.HouseHoldCulture,
                        content = it,
                    ),
                )
            }

            forms.enrollment?.let {
                roomHelper.insertConsentForm(
                    ConsentForm(
                        type = ConsentFormType.enrollment,
                        content = it,
                    ),
                )
            }

            forms.enrollmentCulture?.let {
                roomHelper.insertConsentForm(
                    ConsentForm(
                        type = ConsentFormType.enrollmentCulture,
                        content = it,
                    ),
                )
            }
        }
    }

    private fun filterNearestHealthFacilitiesByLinkedVillages(
        nearestHealthFacilities: List<HealthFacility>,
        villageIds: Set<Long>,
    ): List<HealthFacility> {
        if (villageIds.isEmpty()) return nearestHealthFacilities
        return nearestHealthFacilities.filter { facility ->
            facility.linkedVillages.any { linkedVillage -> linkedVillage.id in villageIds }
        }
    }

    private suspend fun saveHealthFacilityInDb(
        list: List<HealthFacility>,
        defaultId: Long,
        userHealthFacilities: List<HealthFacility>?,
    ) {
        roomHelper.deleteAllHealthFacility()
        list.forEach { healthFacility ->
            roomHelper.saveHealthFacility(
                mapToHealthFacilityEntity(
                    healthFacility = healthFacility,
                    defaultId = defaultId,
                    isUserSite = userHealthFacilities?.any { it.id == healthFacility.id } ?: false,
                ),
            )
        }
        val otherUserHealthFacility = userHealthFacilities?.filterNot { it in list }
        otherUserHealthFacility?.forEach { healthFacility ->
            roomHelper.saveHealthFacility(
                mapToHealthFacilityEntity(
                    healthFacility = healthFacility,
                    defaultId = defaultId,
                    isUserSite = true,
                ),
            )
        }
    }

    private fun mapToHealthFacilityEntity(
        healthFacility: HealthFacility,
        defaultId: Long,
        isUserSite: Boolean,
    ): HealthFacilityEntity {
        val isDefault = healthFacility.id == defaultId
        return HealthFacilityEntity(
            id = healthFacility.id,
            name = healthFacility.name,
            districtId = healthFacility.district.id,
            chiefdomId = healthFacility.chiefdom?.id ?: healthFacility.chiefdomId,
            tenantId = healthFacility.tenantId,
            fhirId = healthFacility.fhirId,
            type = healthFacility.type,
            isDefault = isDefault,
            isUserSite = isUserSite,
            phoneNumber = healthFacility.phuFocalPersonNumber?.toString(),
            linkedVillageIds = ArrayList(healthFacility.linkedVillages.map { it.id }),
        )
    }

    private fun saveFhirId(
        userId: String?,
        healthFacility: HealthFacility?,
        changeFacility: Boolean,
    ) {
        userId?.let {
            SecuredPreference.putString(SecuredPreference.EnvironmentKey.USER_FHIR_ID.name, it)
        }

        val spiceUserId = SecuredPreference.getUserId()
        SecuredPreference.putLong(SecuredPreference.EnvironmentKey.OLD_USER_ID.name, spiceUserId)

        if (!changeFacility) {
            healthFacility?.id?.let {
                SecuredPreference.putLong(
                    SecuredPreference.EnvironmentKey.ORGANIZATION_ID.name,
                    it,
                )
            }

            healthFacility?.fhirId?.let {
                SecuredPreference.putString(
                    SecuredPreference.EnvironmentKey.ORGANIZATION_FHIR_ID.name,
                    it,
                )
            }

            SecuredPreference.putLong(
                SecuredPreference.EnvironmentKey.TENANT_ID.name,
                healthFacility?.tenantId ?: 0,
            )

            healthFacility?.district?.id?.let {
                SecuredPreference.putLong(SecuredPreference.EnvironmentKey.DISTRICT_ID.name, it)
            }

            healthFacility?.chiefdom?.id?.let {
                SecuredPreference.putLong(SecuredPreference.EnvironmentKey.CHIEFDOM_ID.name, it)
            }
        }
    }

    private suspend fun saveClinicalWorkflowsInDb(
        clinicalTools: List<ClinicalWorkflow>,
        workflowManifests: List<WorkflowManifest>?,
        afterCommit: AfterCommit,
    ) {
        val manifestByWorkflowId = workflowManifests.orEmpty().associateBy { it.clinicalWorkflowId }
        val clinicalWorkFlowList = mutableListOf<ClinicalWorkflowEntity>()
        val clinicalWorkFlowConditions = mutableListOf<ClinicalWorkflowConditionEntity>()
        var isNcd360Enabled = false
        clinicalTools.forEach { clinicalWorkflow ->
            // Checked up front, before shouldSave's filtering: WorkflowMenuPolicy always excludes
            // NCD_360 from clinicalWorkFlowList (it isn't a real menu item), so facility capability
            // is captured here instead.
            with(WorkflowMenuPolicy) {
                if (clinicalWorkflow.isNCD360()) {
                    isNcd360Enabled = true
                }
                if (!shouldSave(
                        clinicalWorkflow = clinicalWorkflow,
                        isSk = CommonUtils.isSk(),
                        isFoOrPo = CommonUtils.isFoOrPo(),
                        isChcp = CommonUtils.isCHCP(),
                        capabilities = WorkflowRegistry.parse(manifestByWorkflowId[clinicalWorkflow.id]?.manifest?.toString()),
                    )
                ) {
                    return@forEach
                }
            }
            clinicalWorkFlowList.add(
                ClinicalWorkflowEntity(
                    id = clinicalWorkflow.id,
                    name = clinicalWorkflow.name,
                    moduleType = clinicalWorkflow.moduleType,
                    workflowName = clinicalWorkflow.workflowName,
                    countryId = clinicalWorkflow.countryId,
                    displayOrder = clinicalWorkflow.displayOrder,
                    manifest = manifestByWorkflowId[clinicalWorkflow.id]?.manifest?.toString(),
                    manifestVersion = manifestByWorkflowId[clinicalWorkflow.id]?.manifestVersion,
                ),
            )
            clinicalWorkFlowConditions.addAll(
                clinicalWorkflow.conditions
                    ?.map { condition ->
                        ClinicalWorkflowConditionEntity(
                            id = 0,
                            gender = condition.gender,
                            maxAge = condition.maxAge,
                            minAge = condition.minAge,
                            clinicalWorkflowId = clinicalWorkflow.id,
                            subModule = condition.subModule,
                            moduleType = condition.moduleType,
                            groupName = condition.groupName,
                            cultureGroupName = condition.displayGroupName,
                            category = condition.category,
                        )
                    }?.toList() ?: listOf(),
            )
        }
        roomHelper.replaceClinicalWorkflows(clinicalWorkFlowList, clinicalWorkFlowConditions)

        // Neither the registry nor the preference is rolled back with the transaction, so both wait for the commit.
        val ncd360Enabled = isNcd360Enabled
        val manifestsProvided = workflowManifests != null
        afterCommit.queue {
            WorkflowRegistry.refresh(clinicalWorkFlowList.map { it.workflowName to it.manifest }, manifestsProvided)
            SecuredPreference.putBoolean(SecuredPreference.EnvironmentKey.WORKFLOW_MANIFESTS_PROVIDED.name, manifestsProvided)

            // Persisted for callers that gate behavior on facility capability
            // (e.g. MetaRepository.getMenu, OfflineSyncRepository.getSyncedEntities).
            SecuredPreference.putBoolean(SecuredPreference.EnvironmentKey.IS_NCD_360_ENABLED.name, ncd360Enabled)
        }
    }

    private fun savePeerSupervisorId(userProfile: UserProfile) {
        userProfile.supervisor?.id?.let {
            SecuredPreference.putLong(SecuredPreference.EnvironmentKey.PEER_SUPERVISOR_ID.name, it)
        } ?: run {
            SecuredPreference.remove(SecuredPreference.EnvironmentKey.PEER_SUPERVISOR_ID.name)
        }
    }

    private suspend fun saveUserProfileDetailsInDb(userProfile: UserProfile) {
        roomHelper.deleteAllUserProfileDetails()
        roomHelper.saveUserProfileDetails(
            UserProfileEntity(
                id = 0,
                profileData = Gson().toJson(userProfile),
            ),
        )
    }

    private suspend fun saveMenusInDb(
        menus: List<MenuDetail>,
        roleName: String,
    ) {
        roomHelper.replaceMenus(
            menus.map { menu ->
                MenuEntity(
                    id = 0,
                    roleName = roleName,
                    name = menu.name,
                    displayOrder = menu.order,
                    menuId = menu.workflowName ?: menu.name,
                    displayValue = menu.displayValue,
                )
            },
        )
    }

    private suspend fun saveFormsInDb(formData: List<FormData>) {
        roomHelper.replaceForms(
            formData.map { data ->
                FormEntity(
                    id = data.id,
                    formInput = data.formInput,
                    formType = data.formType,
                    workflowName = data.workflowName,
                    clinicalWorkflowId = data.clinicalWorkflowId,
                    version = data.version,
                )
            },
        )
    }

    /**
     * Classifies a pregnancy as ANC or PNC care for RMNCH menu-gating.
     *
     * Returns [RMNCH.ANC] when the pregnancy is active and far enough past LMP with no
     * delivery recorded, [RMNCH.PNC] when within the postnatal window, or null when neither
     * applies (including when the pregnancy isn't relevant per [PregnancyCohortRules]).
     */
    fun getANCPNCStatus(pregnancyDetail: PregnancyDetail?): String? {
        pregnancyDetail ?: return null
        if (!PregnancyCohortRules.isRelevantForRmnchMenus(pregnancyDetail)) return null

        val daysFromDelivery = getDayCountFromDD(pregnancyDetail)
        val daysFromLmp = getDayCountFromLMP(pregnancyDetail)
        if (
            PregnancyCohortRules.isActivePregnancy(pregnancyDetail) &&
            daysFromLmp != null &&
            daysFromLmp >= VisitRules.lmpThresholdDays &&
            daysFromDelivery == null
        ) {
            return RMNCH.ANC
        }
        if (PregnancyCohortRules.isPostnatal(pregnancyDetail)) {
            return RMNCH.PNC
        }
        return null
    }

    /**
     * Builds the member's menu tile list and applies per-tile enable/disable rules.
     *
     * See `docs/menu-enable-disable-logic.md` for the full breakdown of how each tile
     * (RMNCH/pregnancy-related, Other Services, and the daily-capped NCD/Cataract/Eye Care
     * ones) decides whether it's enabled or disabled.
     */
    suspend fun getMenuForClinicalWorkflows(
        selectedHouseholdMemberID: Long,
        gender: String?,
    ): Resource<List<MenuEntity>> =
        try {
            ensureWorkflowRegistry()
            if (selectedHouseholdMemberID != -1L) {
                val memberData = roomHelper.getMemberClinicalProfileById(selectedHouseholdMemberID)
                val calenderPeriod = DateUtils.getV2YearMonthAndWeek(memberData.dateOfBirth)
                var months = (calenderPeriod.years * 12) + calenderPeriod.months

                if ((months == 15 || months == 588) && calenderPeriod.weeks == 0 && calenderPeriod.days == 0) {
                    months -= 1
                }

                val clinicalMenu = roomHelper.getClinicalWorkflowId(memberData.gender, months)

                val menuList = convertorClinicalWorkflowsToMenuEntity(clinicalMenu)

                if (months > 24) {
                    setCustomStatus(menuList, selectedHouseholdMemberID, memberData)
                } else {
                    setChildCustomStatus(menuList, selectedHouseholdMemberID, memberData.dateOfBirth)
                }

                Resource(
                    state = ResourceState.SUCCESS,
                    data = menuList.filter { !it.isDisabled },
                )
            } else if (!gender.isNullOrBlank()) {
                val list = roomHelper.getAssessmentClinicalWorkflow(gender, DefinedParams.Assessment)

                Resource(
                    state = ResourceState.SUCCESS,
                    data = convertorClinicalWorkflowsToMenuEntity(list),
                )
            } else {
                Resource(state = ResourceState.ERROR)
            }
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    /**
     * Applies per-menu enable/disable rules for the adult path (age > 24 months) of
     * [getMenuForClinicalWorkflows]. Fetches the member's pregnancy detail once (kept only
     * if still relevant per [PregnancyCohortRules]) and uses it to gate the RMNCH-related
     * tiles, alongside the same-day/gap-based checks for Other Services, NCD, Cataract, and
     * Eye Care ([isDailyServiceLimitReached]). [memberProfile] gates Family Planning
     * (Married only), matching the Services eligibility SQL.
     */
    private suspend fun setCustomStatus(
        menu: List<MenuEntity>,
        selectedHouseholdMemberID: Long,
        memberProfile: MemberClinicalProfileModel,
    ) {
        var memberPregnancyDetail: PregnancyDetail? = null
        roomHelper.getPregnancyDetailByPatientId(selectedHouseholdMemberID)?.let { pregnancyDetail ->
            if (PregnancyCohortRules.isRelevantForRmnchMenus(pregnancyDetail)) {
                memberPregnancyDetail = pregnancyDetail
            }
        }
        menu.forEach { item ->
            when (item.menuId) {
                MenuConstants.FP_MENU_ID -> {
                    item.isDisabled =
                        isFPMenuDisable(
                            memberPregnancyDetail,
                            selectedHouseholdMemberID,
                            memberProfile,
                        )
                }

                MenuConstants.PREGNANT_WOMEN_PROFILE -> {
                    item.isDisabled = isPWProfileMenuDisable(memberPregnancyDetail, selectedHouseholdMemberID)
                }

                MenuConstants.PREGNANCY_OUTCOME -> {
                    item.isDisabled = isPOMenuDisable(memberPregnancyDetail, selectedHouseholdMemberID)
                }

                MenuConstants.RMNCH_MENU_ID -> {
                    val rmnchWorkFlow = isRMNCHMenuDisable(memberPregnancyDetail, selectedHouseholdMemberID)
                    item.isDisabled = rmnchWorkFlow.first
                    item.subModule = rmnchWorkFlow.second
                }

                MenuConstants.OTHER_SERVICES -> {
                    item.isDisabled =
                        checkIfLastServiceProvidedIsAfter(
                            selectedHouseholdMemberID,
                            MenuConstants.OTHER_SERVICES,
                        )
                }

                MenuConstants.NCD_MENU_ID -> {
                    item.isDisabled =
                        isDailyServiceLimitReached(
                            selectedHouseholdMemberID,
                            MenuConstants.NCD_MENU_ID,
                            MAX_SERVICES_PER_DAY,
                            NCD_SERVICE_GAP_HOURS,
                        )
                }

                MenuConstants.CATARACT_MENU_ID -> {
                    item.isDisabled =
                        isDailyServiceLimitReached(
                            selectedHouseholdMemberID,
                            MenuConstants.CATARACT_MENU_ID,
                            MAX_SERVICES_PER_DAY,
                        )
                }

                MenuConstants.EYE_CARE_MENU_ID -> {
                    item.isDisabled =
                        isDailyServiceLimitReached(
                            selectedHouseholdMemberID,
                            MenuConstants.EYE_CARE_MENU_ID,
                            MAX_SERVICES_PER_DAY,
                        )
                }
            }
        }
    }

    /**
     * Applies per-menu enable/disable rules for the child path (age <= 24 months) of
     * [getMenuForClinicalWorkflows]. Only gates the RMNCH (childhood visit) and Other
     * Services tiles; NCD/Cataract/Eye Care are adult-only (18+) and untouched here.
     */
    private suspend fun setChildCustomStatus(
        menu: List<MenuEntity>,
        selectedHouseholdMemberID: Long,
        dateOfBirth: String?,
    ) {
        menu.forEach { item ->
            when (item.menuId) {
                MenuConstants.RMNCH_MENU_ID -> {
                    isChildVisitMenuDisable(
                        item,
                        selectedHouseholdMemberID,
                        dateOfBirth,
                    )
                }

                MenuConstants.OTHER_SERVICES -> {
                    item.isDisabled =
                        checkIfLastServiceProvidedIsAfter(
                            selectedHouseholdMemberID,
                            MenuConstants.OTHER_SERVICES,
                        )
                }
            }
        }
    }

    /**
     * Days elapsed since [pregnancyDetail]'s last menstrual period, or null if unparseable.
     */
    fun getDayCountFromLMP(pregnancyDetail: PregnancyDetail): Long? {
        val today = Date()
        val lmpDate = parseToDate(pregnancyDetail.lastMenstrualPeriod)
        return if (lmpDate != null) {
            DateUtils.daysBetweenDates(lmpDate, today)
        } else {
            null
        }
    }

    /**
     * Days elapsed since [pregnancyDetail]'s date of delivery, or null if unparseable.
     */
    fun getDayCountFromDD(pregnancyDetail: PregnancyDetail): Long? {
        val today = Date()
        val dDate = parseToDate(pregnancyDetail.dateOfDelivery)
        return if (dDate != null) {
            DateUtils.daysBetweenDates(dDate, today)
        } else {
            null
        }
    }

    // Reuse DateUtils: try common formats then daysBetweenDates for day difference
    fun parseToDate(dateStr: String?): Date? {
        if (dateStr.isNullOrBlank()) return null
        return DateUtils.convertStringToDate(dateStr, DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ)
            ?: DateUtils.convertStringToDate(dateStr, DateUtils.DATE_ddMMyyyy)
            ?: DateUtils.convertStringToDate(dateStr, DateUtils.DATE_FORMAT_yyyyMMdd)
    }

    /**
     * Family Planning tile disable rule: blocked when marital status is not Married
     * (aligned with Services list SQL), or if a FP service was already provided within
     * the last 15 days, or if the member is far enough into an ongoing, undelivered
     * pregnancy (FP isn't applicable mid-pregnancy). Enabled when Married and there's
     * no relevant pregnancy at all.
     */
    private suspend fun isFPMenuDisable(
        pregnancyDetail: PregnancyDetail?,
        selectedHouseholdMemberID: Long,
        memberProfile: MemberClinicalProfileModel,
    ): Boolean {
        if (!memberProfile.isMarriedForFamilyPlanning()) {
            return true
        }
        if (checkIfLastServiceProvidedIsAfter(selectedHouseholdMemberID, MenuConstants.FP_MENU_ID, 15)) {
            return true
        }
        if (pregnancyDetail == null) return false
        val daysFromDelivery = getDayCountFromDD(pregnancyDetail)
        val daysFromLmp = getDayCountFromLMP(pregnancyDetail)
        return (daysFromLmp != null && daysFromLmp >= PregnancyCohortRules.POSTNATAL_WINDOW_DAYS) && (daysFromDelivery == null)
    }

    /**
     * Pregnant Women Profile tile disable rule: blocked if the profile was already recorded
     * today, if the pregnancy has progressed past the postnatal window from LMP, or while
     * still within the postnatal window after delivery.
     */
    private suspend fun isPWProfileMenuDisable(
        pregnancyDetail: PregnancyDetail?,
        selectedHouseholdMemberID: Long,
    ): Boolean {
        if (checkIfLastServiceProvidedIsAfter(selectedHouseholdMemberID, MenuConstants.PREGNANT_WOMEN_PROFILE)) {
            return true
        }
        if (pregnancyDetail == null) return false
        val daysFromLmp = getDayCountFromLMP(pregnancyDetail)
        if (daysFromLmp != null && daysFromLmp >= PregnancyCohortRules.POSTNATAL_WINDOW_DAYS) {
            return true
        }
        return PregnancyCohortRules.isPostnatal(pregnancyDetail)
    }

    /**
     * RMNCH tile disable rule: classifies the pregnancy via [getANCPNCStatus] and delegates
     * to the matching visit-cadence check (ANC: [isAncMenuDisabledByLastVisit]; PNC: recent
     * PNC-mother service). Also returns the classification, used to set the tile's
     * [MenuEntity.subModule] (which sub-flow it opens into).
     */
    private suspend fun isRMNCHMenuDisable(
        pregnancyDetail: PregnancyDetail?,
        selectedHouseholdMemberID: Long,
    ): Pair<Boolean, String?> {
        getANCPNCStatus(pregnancyDetail)?.let { workflow ->
            if (workflow == RMNCH.ANC) {
                return isAncMenuDisabledByLastVisit(selectedHouseholdMemberID) to workflow
            } else if (workflow == RMNCH.PNC) {
                return checkIfLastServiceProvidedIsAfter(selectedHouseholdMemberID, MenuConstants.PNC_MOTHER) to workflow
            }
        }
        return (pregnancyDetail == null) to null
    }

    /**
     * Childhood Visit tile rule (child path only): disabled if a visit was already provided
     * within the age-appropriate threshold (1 day under 42 days old, else 15 days);
     * otherwise enabled, optionally carrying a "next visit unavailable" message.
     */
    private suspend fun isChildVisitMenuDisable(
        menuItem: MenuEntity,
        selectedHouseholdMemberID: Long,
        dateOfBirth: String?,
    ) {
        val ageInDays = DateUtils.calculateAgeInDays(dateOfBirth)
        menuItem.subModule = RMNCH.ChildHoodVisit

        if (ageInDays < 42) {
            menuItem.isDisabled = checkIfLastServiceProvidedIsAfter(
                selectedHouseholdMemberID,
                MenuConstants.CHILDHOOD_VISIT,
                1,
            )
            menuItem.navigationBlockedMessage = null
        } else {
            val isVisitNotYetDue = checkIfLastServiceProvidedIsAfter(
                selectedHouseholdMemberID,
                MenuConstants.CHILDHOOD_VISIT,
                15,
            )
            menuItem.isDisabled = false
            menuItem.navigationBlockedMessage = if (isVisitNotYetDue) {
                context.resources.getQuantityString(
                    R.plurals.child_health_next_visit_unavailable,
                    CHILD_HEALTH_NEXT_VISIT_DAYS,
                    CHILD_HEALTH_NEXT_VISIT_DAYS,
                )
            } else {
                null
            }
        }
    }

    /**
     * Pregnancy Outcome tile disable rule: blocked if an outcome was already recorded
     * today, or while still within the postnatal window after delivery. Enabled when
     * there's no relevant pregnancy (nothing pending, or already closed out and past the
     * window).
     */
    private suspend fun isPOMenuDisable(
        pregnancyDetail: PregnancyDetail?,
        selectedHouseholdMemberID: Long,
    ): Boolean {
        if (checkIfLastServiceProvidedIsAfter(selectedHouseholdMemberID, MenuConstants.PREGNANCY_OUTCOME)) {
            return true
        }
        if (pregnancyDetail == null) return false
        return PregnancyCohortRules.isPostnatal(pregnancyDetail)
    }

    private fun convertorClinicalWorkflowsToMenuEntity(clinicalWorkflows: List<NCDAssessmentClinicalWorkflow>): List<MenuEntity> {
        val (individualWorkflows, groupWorkflows) = clinicalWorkflows.partition { it.category.isNullOrBlank() }
        return (individualWorkflows + groupWorkflows.distinctBy { it.category }).map { workflow ->
            MenuEntity(
                id = workflow.id,
                menuId = workflow.category ?: workflow.workflowName,
                name = workflow.cultureGroupName ?: workflow.groupName ?: workflow.name,
                displayOrder = workflow.displayOrder ?: 0,
                subModule = workflow.subModule,
            )
        }
    }

    /**
     * Fetches the saved menus, excluding [MenuConstants.MY_PATIENTS_MENU_ID] for SK users whose
     * health facility is not NCD-360. My Patients exists to help an SK follow up with patients
     * linked to facility care; in a Non-NCD 360 facility there's no facility linkage, so this
     * tile is irrelevant and could mislead the SK into thinking follow-up calls are expected of
     * them.
     */
    suspend fun getMenu(): Resource<List<MenuEntity>> =
        try {
            ensureWorkflowRegistry() // the list screens read the manifests from it when the user opens them
            val data = roomHelper.getMenus()
            val filteredData = if (CommonUtils.isSk() && !isNCD360Enabled()) {
                data.filterNot { it.menuId == MenuConstants.MY_PATIENTS_MENU_ID }
            } else {
                data
            }
            Resource(state = ResourceState.SUCCESS, data = filteredData)
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    /** After a cold start nothing has saved the workflows yet, so load the registry from Room once. */
    suspend fun ensureWorkflowRegistry() {
        WorkflowRegistry.ensureLoaded {
            roomHelper.getMenuForClinicalWorkflows().map { it.workflowName to it.manifest } to
                SecuredPreference.getBoolean(SecuredPreference.EnvironmentKey.WORKFLOW_MANIFESTS_PROVIDED.name)
        }
    }

    /**
     * Lowercased [ClinicalWorkflowEntity.workflowName] values from forms sync ([saveClinicalWorkflowsInDb]).
     * Aligns dashboard tiles with configured clinical tools rather than [MenuEntity.menuId].
     */
    suspend fun getClinicalWorkflowWorkflowNamesLower(): Set<String> =
        try {
            ensureWorkflowRegistry() // the dashboard reads the manifests next
            roomHelper
                .getMenuForClinicalWorkflows()
                .mapNotNull { wf ->
                    wf.workflowName
                        ?.trim()
                        ?.lowercase()
                        ?.takeIf { it.isNotEmpty() }
                }.toSet()
        } catch (_: Exception) {
            emptySet()
        }

    private companion object {
        private const val CHILD_HEALTH_NEXT_VISIT_DAYS = 15
        private const val MAX_SERVICES_PER_DAY = 2
        private const val NCD_SERVICE_GAP_HOURS = 2L
    }

    suspend fun getUserProfile(): Resource<UserProfile> =
        try {
            val data = roomHelper.getUserProfile()
            val userProfile: UserProfile =
                Gson().fromJson(data.profileData, UserProfile::class.java)
            Resource(state = ResourceState.SUCCESS, data = userProfile)
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    suspend fun getAllSubVillageIds(): List<Long> = roomHelper.getAllSubVillageIds()

    /**
     * See [SecuredPreference.EnvironmentKey.IS_NCD_360_ENABLED], set in [saveClinicalWorkflowsInDb].
     */
    fun isNCD360Enabled(): Boolean = SecuredPreference.getBoolean(SecuredPreference.EnvironmentKey.IS_NCD_360_ENABLED, true)

    /**
     * True when [memberLocalId]'s most recent [serviceTypeFor] service is still within
     * [thresholdDays] of today - i.e. the service was already provided recently enough
     * that it shouldn't be offered again yet.
     */
    suspend fun checkIfLastServiceProvidedIsAfter(
        memberLocalId: Long,
        serviceTypeFor: String,
        thresholdDays: Long = 1,
    ): Boolean {
        val serviceHistory = getLastServiceHistory(memberLocalId, serviceTypeFor.lowercase(Locale.ENGLISH)) ?: return false
        return DateUtils.isIsoOffsetDateTimeOnLocalCalendarAfter(serviceHistory.visitDate, thresholdDays)
    }

    /**
     * True when [memberLocalId] has already reached [maxPerDay] occurrences of [serviceTypeFor]
     * today, or - when [gapHours] is given - when the most recent one today is still within that
     * many hours, i.e. the minimum gap between services hasn't been satisfied yet.
     */
    private suspend fun isDailyServiceLimitReached(
        memberLocalId: Long,
        serviceTypeFor: String,
        maxPerDay: Int,
        gapHours: Long? = null,
    ): Boolean {
        val todayHistory = roomHelper.getTodayServiceHistory(memberLocalId, serviceTypeFor.lowercase(Locale.ENGLISH))
        if (todayHistory.size >= maxPerDay) return true
        if (gapHours == null) return false
        val lastVisitMillis = DateUtils.convertToTimestamp(todayHistory.firstOrNull()?.visitDate) ?: return false
        val hoursSinceLastVisit = TimeUnit.MILLISECONDS.toHours(System.currentTimeMillis() - lastVisitMillis)
        return hoursSinceLastVisit < gapHours
    }

    /**
     * True when the member's last ANC visit is still within its record-specific revisit
     * interval (derived from that visit's [MemberAssessmentHistoryEntity.customStatus] via
     * [AssessmentUtil.getAncMenuRevisitDays]) - unlike the other RMNCH checks, which use a
     * fixed day threshold.
     */
    private suspend fun isAncMenuDisabledByLastVisit(memberLocalId: Long): Boolean {
        val lastAncHistory = getLastServiceHistory(memberLocalId, MenuConstants.ANC) ?: return false
        val ancVisitDays = AssessmentUtil.getAncMenuRevisitDays(lastAncHistory.customStatus)
        return DateUtils.isIsoOffsetDateTimeOnLocalCalendarAfter(lastAncHistory.visitDate, ancVisitDays)
    }

    /**
     * Most recent [MemberAssessmentHistoryEntity] for [memberLocalId] matching
     * [serviceTypeFor], or null if none exists.
     */
    suspend fun getLastServiceHistory(
        memberLocalId: Long,
        serviceTypeFor: String,
    ): MemberAssessmentHistoryEntity? = roomHelper.getLastServiceHistory(memberLocalId, serviceTypeFor)

    suspend fun getUserHealthFacility(): Resource<ArrayList<HealthFacilityEntity>> =
        try {
            val response = roomHelper.getUserHealthFacility(true)
            Resource(state = ResourceState.SUCCESS, data = response)
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    suspend fun getCultures(): Resource<List<CulturesEntity>> =
        try {
            val response = roomHelper.getCultures()
            Resource(state = ResourceState.SUCCESS, response)
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    suspend fun cultureLocaleUpdate(localeRequest: CultureLocaleModel) = apiHelper.cultureLocaleUpdate(localeRequest)

    suspend fun createSupportRequest(request: NCDSupportRequest): Resource<String> =
        try {
            val response = apiHelper.createSupportRequest(request)
            Resource(state = ResourceState.SUCCESS, data = response.body()?.message)
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    private fun convertFamilyPlanningMethodToSymptoms(
        inputList: List<SignsAndSymptomsEntity>,
        maxId: Long,
    ): List<SignsAndSymptomsEntity> {
        val resultList = mutableListOf<SignsAndSymptomsEntity>()
        val categoryMap = mutableMapOf<String, Int>()
        var idCounter = 1
        var categoryId = maxId + 1
        for (item in inputList) {
            if (!categoryMap.containsKey(item.category)) {
                item.category?.let { categoryName ->
                    resultList.add(
                        SignsAndSymptomsEntity(
                            _id = categoryId++,
                            symptom = categoryName,
                            type = item.type,
                            displayValue = categoryName,
                            displayOrder = idCounter++,
                            value = categoryName,
                            isTitle = true,
                        ),
                    )
                    categoryMap[categoryName] = idCounter
                }
            }

            resultList.add(
                SignsAndSymptomsEntity(
                    _id = item._id,
                    symptom = item.symptom,
                    type = item.type,
                    displayValue = item.displayValue,
                    displayOrder = idCounter++,
                    value = item.value,
                    isTitle = false,
                ),
            )
        }
        return resultList
    }

    private suspend fun saveSubVillages(subVillages: List<SubVillage>?) {
        subVillages?.let { list ->
            val subVillageEntities = list.map { subVillage ->
                SubVillageEntity(
                    id = subVillage.id,
                    name = subVillage.name,
                    code = subVillage.code,
                    villageId = subVillage.villageId,
                )
            }
            roomHelper.deleteAllSubVillages()
            roomHelper.saveSubVillages(subVillageEntities)
        }
    }

    private suspend fun saveShasthyaKormisFromMeta(shasthyaKormis: List<ShasthyaKormi>?) {
        if (shasthyaKormis == null) return
        roomHelper.deleteAllShasthyaKormiLinkedVillages()
        roomHelper.deleteAllShasthyaKormis()
        if (shasthyaKormis.isEmpty()) return
        val entities =
            shasthyaKormis.map { k ->
                ShasthyaKormiEntity(
                    id = k.id,
                    firstName = k.firstName,
                    lastName = k.lastName,
                    gender = k.gender,
                    phoneNumber = k.phoneNumber,
                    username = k.username,
                    email = k.email,
                )
            }
        roomHelper.saveShasthyaKormis(entities)
        val linked = mutableListOf<ShasthyaKormiLinkedVillageEntity>()
        shasthyaKormis.forEach { k ->
            k.villages?.forEach { v ->
                linked.add(
                    ShasthyaKormiLinkedVillageEntity(
                        shasthyaKormiId = k.id,
                        villageId = v.id,
                    ),
                )
            }
        }
        if (linked.isNotEmpty()) {
            roomHelper.insertShasthyaKormiLinkedVillages(linked)
        }
    }

    private suspend fun saveShasthyaShebikas(shasthyaShebikas: List<ShasthyaShebika>?) {
        shasthyaShebikas?.let { list ->
            // Save ShasthyaShebika entities (without subVillages)
            val shasthyaShebikaEntities = list.map { shebika ->
                ShasthyaShebikaEntity(
                    id = shebika.id,
                    name = shebika.name,
                    phoneNumber = shebika.phoneNumber,
                    ssId = shebika.ssId,
                    shasthyaKormiId = shebika.shasthyaKormiId,
                    isActive = shebika.isActive,
                )
            }
            roomHelper.deleteAllShasthyaShebikas()
            roomHelper.saveShasthyaShebikas(shasthyaShebikaEntities)

            // Save linked subVillages in junction table
            val linkedVillages = mutableListOf<ShasthyaShebikaLinkedVillageEntity>()
            list.forEach { shebika ->
                shebika.subVillages?.forEach { subVillage ->
                    linkedVillages.add(
                        ShasthyaShebikaLinkedVillageEntity(
                            shasthyaShebikaId = shebika.id,
                            subVillageId = subVillage.id,
                        ),
                    )
                }
            }
            roomHelper.deleteAllShasthyaShebikaLinkedVillages()
            if (linkedVillages.isNotEmpty()) {
                roomHelper.insertShasthyaShebikaLinkedVillages(linkedVillages)
            }
        }
    }

    suspend fun getConsentHtmlRawString(formType: String) = roomHelper.getConsentFormByType(formType)

    suspend fun riskFactorListing() = roomHelper.getAllRiskFactorEntityList()

    suspend fun getShastyhaShebikas(shasthyaKormiId: Long): List<ShasthyaShebikaEntity> = roomHelper.getShasthyaShebikaByShasthyaKormiId(shasthyaKormiId)

    suspend fun getSubVillagesByShasthyaShebikaIds(ids: List<Long>): List<SubVillageEntity> = roomHelper.getSubVillagesByShasthyaShebikaIds(ids)

    /**
     * Sub-villages linked to one Shasthya Shebika.
     */
    suspend fun getSubVillagesByShasthyaShebikaId(shasthyaShebikaId: Long): List<SubVillageEntity> =
        roomHelper.getSubVillagesByShasthyaShebikaId(shasthyaShebikaId)

    suspend fun getAllVillageEntity() = roomHelper.getAllVillageEntity()

    suspend fun getSubVillagesByVillageIds(ids: List<Long>): List<SubVillageEntity> = roomHelper.getSubVillage(ids)
}
