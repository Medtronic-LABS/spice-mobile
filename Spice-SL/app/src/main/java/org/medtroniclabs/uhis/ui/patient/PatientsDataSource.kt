package org.medtroniclabs.uhis.ui.patient

import androidx.paging.PagingSource
import androidx.paging.PagingState
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.common.FilterEnum
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.APIResponse
import org.medtroniclabs.uhis.data.model.FilterModel
import org.medtroniclabs.uhis.data.model.PatientDataModel
import org.medtroniclabs.uhis.data.model.PatientListResModel
import org.medtroniclabs.uhis.db.entity.ChiefDomEntity
import org.medtroniclabs.uhis.db.entity.DistrictEntity
import org.medtroniclabs.uhis.network.ApiHelper

private const val PAGE_INDEX = 0
const val LIST_LIMIT = 15

internal fun resolveUpazilaIds(
    filter: FilterModel?,
    allUpazila: List<ChiefDomEntity>,
    allDistricts: List<DistrictEntity>,
): List<Long> =
    when {
        !filter?.upazilaIds.isNullOrEmpty() -> {
            filter.upazilaIds.orEmpty()
        }

        filter?.districtId != null -> {
            allUpazila
                .filter { it.districtId == filter.districtId }
                .map { it.id }
        }

        filter?.divisionId != null -> {
            val districtIds = allDistricts
                .filter { it.divisionId == filter.divisionId }
                .mapTo(mutableSetOf()) { it.id }

            allUpazila
                .filter { it.districtId in districtIds }
                .map { it.id }
        }

        else -> {
            allUpazila.map { it.id }
        }
    }.distinct()

class PatientsDataSource(
    private val isSiteBasedSearch: Boolean,
    private val searchModel: PatientDataModel,
    private val apiHelper: ApiHelper,
    private val getPatientsCount: GetPatientsCount,
    private val origin: String,
    private val isPsychologist: Boolean?,
    private val followUpType: String? = null,
    private val allUpazila: List<ChiefDomEntity> = emptyList(),
    private val allDistricts: List<DistrictEntity> = emptyList(),
) : PagingSource<Int, PatientListResModel>() {
    private var loadedCount = 0
    private var totalCount = 0

    override fun getRefreshKey(state: PagingState<Int, PatientListResModel>): Int? =
        state.anchorPosition?.let { anchorPosition ->
            state.closestPageToPosition(anchorPosition)?.prevKey?.plus(1)
                ?: state.closestPageToPosition(anchorPosition)?.nextKey?.minus(1)
        }

    /**
     * Check if we got tenant id from default health facility in user-data API,
     * otherwise fallback to log in response tenantId.
     *
     * e.g, for telecounselor there won't be any default health facility,
     * the tenantId will always be login response tenantId
     */
    private fun getTenantId(): Long =
        SecuredPreference.getTenantId().takeIf { it > 0 } ?: SecuredPreference.getString(SecuredPreference.EnvironmentKey.TENANT_ID.toString())?.toLongOrNull()
            ?: 0

    private fun setQRCode(): String? = null

    private fun setQRValue(): String? = searchModel.searchQRValue

    private fun defaultRequest(): PatientDataModel {
        val filteredUnion = searchModel.patientFilter?.villageId ?: 0

        return PatientDataModel(
            skip = loadedCount,
            limit = LIST_LIMIT,
            tenantId = getTenantId(),
            operatingUnitId = searchModel.operatingUnitId,
            accountId = searchModel.accountId,
            isLabtestReferred = searchModel.isLabtestReferred,
            isMedicationPrescribed = searchModel.isMedicationPrescribed,
            patientSort = searchModel.patientSort,
            patientFilter = searchModel.patientFilter,
            searchQRValue = setQRValue(),
            qrCode = setQRCode(),
            counsellorId = searchModel.counsellorId,
            isParaCounsellingDisabled = searchModel.isParaCounsellingDisabled,
            unionId = if (filteredUnion > 0) listOf(filteredUnion) else searchModel.unionId,
            userId = searchModel.userId,
            isPsychologist = isPsychologist,
            prescribedSiteId = searchModel.prescribedSiteId,
            followUpType = followUpType,
            callStatus = searchModel.patientFilter?.callStatus,
            patientType = searchModel.patientFilter?.patientType,
        )
    }

    private fun isTelesupportMenuSupported(): Boolean =
        CommonUtils.isHealthEducator() ||
            CommonUtils.isNurse() ||
            CommonUtils.isTeleCounselor()

    private fun searchStatusForOrigin(patientStatusFromFilter: String?): String? =
        when {
            origin.equals(UIConstants.ENROLLMENT_UNIQUE_ID, ignoreCase = true) -> {
                patientStatusFromFilter ?: FilterEnum.NOT_ENROLLED.name
            }

            isDispenseOrigin() -> {
                patientStatusFromFilter ?: FilterEnum.ENROLLED.name
            }

            else -> {
                null
            }
        }

    private fun clearsPatientStatusFromFilter(): Boolean = origin.equals(UIConstants.ENROLLMENT_UNIQUE_ID, ignoreCase = true) || isDispenseOrigin()

    /** Dispense search (text/QR) must flag medicine dispense; scoped to origin, not role. */
    private fun isDispenseOrigin(): Boolean = origin.equals(UIConstants.DISPENSE, ignoreCase = true)

    private fun medicineDispenseForSearch(): Boolean? = if (isDispenseOrigin()) true else null

    private fun FilterModel?.withoutDefaultPcFilterOnly(): FilterModel? {
        if (this == null) return null
        return if (copy(isDefaultPcFilter = false) == FilterModel(isDefaultPcFilter = false)) {
            null
        } else {
            this
        }
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, PatientListResModel> {
        val pageIndex = params.key ?: PAGE_INDEX
        return try {
            val response: APIResponse<ArrayList<PatientListResModel>>
            /*
             * Please make sure you are confident before making any changes
             * on the following request construction.
             * Request construction - Starts
             */
            val isQrSearch = !searchModel.searchQRValue.isNullOrBlank()
            val isFollowUp = origin == UIConstants.FOLLOW_UP
            val isExactSearch = !searchModel.searchText.isNullOrBlank()

            response = when {
                isQrSearch -> {
                    val request = defaultRequest().copy(
                        isSearchUserOrgPatient = isSiteBasedSearch,
                        patientSort = null,
                        patientFilter = null,
                        status = searchStatusForOrigin(searchModel.patientFilter?.patientStatus),
                        medicineDispense = medicineDispenseForSearch(),
                    )
                    when {
                        isFollowUp -> apiHelper.patientFollowUpList(request)
                        else -> apiHelper.searchPatientById(request)
                    }
                }

                isFollowUp -> {
                    val isTeleSupport = isTelesupportMenuSupported()
                    val modifiedPatientFilter = if (isTeleSupport) {
                        FilterModel(
                            upazilaIds = resolveUpazilaIds(
                                filter = searchModel.patientFilter,
                                allUpazila = allUpazila,
                                allDistricts = allDistricts,
                            ),
                            diagnosisType = if (followUpType == DefinedParams.SCREENED) {
                                searchModel.patientFilter?.referralReason
                            } else {
                                searchModel.patientFilter?.diagnosisType
                            },
                            patientType = searchModel.patientFilter?.patientType,
                            cvdRisk = searchModel.patientFilter?.cvdRisk,
                            riskStatus = searchModel.patientFilter?.riskStatus,
                            daysSinceLastCall = searchModel.patientFilter?.daysSinceLastCall,
                        )
                    } else {
                        null
                    }

                    val payLoad = defaultRequest().copy(
                        searchText = searchModel.searchText,
                        firstName = searchModel.firstName,
                        lastName = searchModel.lastName,
                        phoneNumber = searchModel.phoneNumber,
                        isSearchUserOrgPatient = isSiteBasedSearch,
                        patientFilter = modifiedPatientFilter,
                        dateRange = searchModel.patientFilter?.dateRange,
                        customDate = searchModel.patientFilter?.customDate,
                        villageId = searchModel.patientFilter?.subVillageId,
                        referredSite = searchModel.patientFilter?.referredSite,
                        remainingAttempts = searchModel.patientFilter?.remainingAttempts,
                    )
                    apiHelper.patientFollowUpList(payLoad)
                }

                isExactSearch -> {
                    val request = defaultRequest()

                    val exactSearch = request.copy(
                        searchText = searchModel.searchText,
                        isSearchUserOrgPatient = isSiteBasedSearch,
                        status = searchStatusForOrigin(request.patientFilter?.patientStatus),
                        medicineDispense = medicineDispenseForSearch(),
                        patientFilter = if (clearsPatientStatusFromFilter()) {
                            null
                        } else {
                            request.patientFilter
                                ?.copy(patientStatus = null)
                                .withoutDefaultPcFilterOnly()
                        },
                    )

                    apiHelper.searchPatientById(exactSearch)
                }

                else -> {
                    val request = defaultRequest()
                    request.patientFilter = request.patientFilter?.copy(patientStatus = null)
                    apiHelper.patientsList(request)
                }
            }
            // Request construction - Ends
            val patientList: ArrayList<PatientListResModel> = response.entityList ?: ArrayList()
            response.totalCount?.let { count ->
                totalCount = count
            }
            if (loadedCount == 0) {
                getPatientsCount.patientsCount(totalCount.toString())
            }
            loadedCount += patientList.size
            LoadResult.Page(
                data = patientList,
                prevKey = if (pageIndex > PAGE_INDEX) pageIndex - 1 else null,
                nextKey = if (loadedCount < totalCount) pageIndex + 1 else null,
            )
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }
}
