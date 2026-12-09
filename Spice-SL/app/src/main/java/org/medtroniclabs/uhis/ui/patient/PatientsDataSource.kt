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
import org.medtroniclabs.uhis.repo.TeleSupportCallRepository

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
    private val followUpType: String? = null,
    private val allUpazila: List<ChiefDomEntity> = emptyList(),
    private val allDistricts: List<DistrictEntity> = emptyList(),
    private val teleSupportCallRepo: TeleSupportCallRepository,
) : PagingSource<Int, PatientListResModel>() {
    /** Server rows fetched so far; the next request's skip. Rows dropped on the device still count. */
    private var loadedCount = 0
    private var totalCount = 0

    /** Server rows dropped on the device because of today's calls (follow-up list v2 only). */
    private var removedCount = 0

    /**
     * Follow-up list v2: members called today who match the call filters, taken once when the
     * load starts and sent on every page, so every page queries the same set on the server.
     */
    private var todayCalledPatientTrackIds: List<Long>? = null

    /**
     * Follow-up list v2: for Nurse, Health Educator and Telecounsellor, the Tele Support tabs load
     * from cfr-service, and today's calls stored on the device are applied to each page.
     */
    private val isFollowUpListV2 =
        isTelesupportMenuSupported() &&
            CommonUtils.isFollowUpListV2Enabled()

    private suspend fun followUpList(request: PatientDataModel): APIResponse<ArrayList<PatientListResModel>> =
        if (isFollowUpListV2) {
            apiHelper.patientFollowUpListV2(request)
        } else {
            apiHelper.patientFollowUpList(request)
        }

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

    private fun setQRValue(): String? = searchModel.searchQRValue

    private fun defaultRequest(): PatientDataModel {
        val filteredUnion = searchModel.patientFilter?.villageId ?: 0

        return PatientDataModel(
            skip = loadedCount,
            limit = LIST_LIMIT,
            tenantId = getTenantId(),
            isLabtestReferred = searchModel.isLabtestReferred,
            isMedicationPrescribed = searchModel.isMedicationPrescribed,
            patientSort = searchModel.patientSort,
            patientFilter = searchModel.patientFilter,
            searchQRValue = setQRValue(),
            unionId = if (filteredUnion > 0) listOf(filteredUnion) else searchModel.unionId,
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
            // Today's calls are stored under the tab they were made from, so v2 needs the tab type.
            val v2FollowUpType = followUpType?.takeIf { isFollowUpListV2 && it.isNotBlank() }
            val patientList = if (v2FollowUpType != null) {
                loadFollowUpListV2Page(v2FollowUpType)
            } else {
                loadServerPage()
            }
            // nextKey follows the server rows fetched, not the rows shown.
            LoadResult.Page(
                data = patientList,
                prevKey = if (pageIndex > PAGE_INDEX) pageIndex - 1 else null,
                nextKey = if (loadedCount < totalCount) pageIndex + 1 else null,
            )
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    /**
     * Loads the next server page as it is. The count is posted on the first page only.
     */
    private suspend fun loadServerPage(): List<PatientListResModel> {
        val isFirstLoad = loadedCount == 0
        val serverPage = fetchNextServerPage()
        if (isFirstLoad) {
            getPatientsCount.patientsCount(totalCount.toString())
        }
        return serverPage
    }

    /**
     * Loads the next page of the follow-up list v2 for the [followUpType] tab.
     *
     * The server data is current only up to the previous day, so the calls made today from this
     * tab, stored on the device, are applied to each server page before it is shown.
     */
    private suspend fun loadFollowUpListV2Page(followUpType: String): List<PatientListResModel> {
        // Calls stored on earlier days are already in the server data: delete them once, when the
        // list starts loading.
        if (loadedCount == 0) {
            teleSupportCallRepo.deleteCallsBeforeToday(followUpType)
            // The server filters on yesterday's data, so a member whose call today makes them
            // match the call filters is sent by id; the server returns them in its usual order.
            todayCalledPatientTrackIds = teleSupportCallRepo.getTodayCalledIdsMatching(followUpType, searchModel.patientFilter)
        }

        var patientList: List<PatientListResModel>
        do {
            val skip = loadedCount
            val serverPage = fetchNextServerPage()

            // Members called today get their updated attempts. Those deceased, reported as a wrong
            // number, out of attempts, or no longer matching the call filters (the server filtered
            // on yesterday's data) are dropped and counted in removedCount. Members who now match
            // the call filters came back from the server through todayCalledPatientTrackIds.
            // If this fails, loadedCount goes back so a retry fetches the same page.
            val result = try {
                teleSupportCallRepo.applyTodayCalls(followUpType, serverPage, searchModel.patientFilter)
            } catch (e: Exception) {
                loadedCount = skip
                throw e
            }
            removedCount += result.removedCount
            patientList = result.items

            // A page emptied by today's calls loads the next one: Paging doesn't append after an
            // empty page by itself.
        } while (patientList.isEmpty() && serverPage.isNotEmpty() && loadedCount < totalCount)

        // The count shown leaves out the dropped rows. It is posted on every page, since each page
        // can drop more rows.
        getPatientsCount.patientsCount((totalCount - removedCount).coerceAtLeast(0).toString())
        return patientList
    }

    /**
     * Fetches the next server page and updates [totalCount] and [loadedCount].
     *
     * [loadedCount] counts every server row, including rows the device drops later, so no server
     * row is fetched twice or skipped.
     */
    private suspend fun fetchNextServerPage(): List<PatientListResModel> {
        val response = fetchPage()
        response.totalCount?.let { count ->
            totalCount = count
        }
        val serverPage: List<PatientListResModel> = response.entityList ?: ArrayList()
        loadedCount += serverPage.size
        return serverPage
    }

    /**
     * Fetches the server page starting at [loadedCount], so each call returns the next page.
     */
    private suspend fun fetchPage(): APIResponse<ArrayList<PatientListResModel>> {
        val response: APIResponse<ArrayList<PatientListResModel>>
        run {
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
                        isFollowUp -> followUpList(request)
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
                        isSearchUserOrgPatient = isSiteBasedSearch,
                        patientFilter = modifiedPatientFilter,
                        dateRange = searchModel.patientFilter?.dateRange,
                        customDate = searchModel.patientFilter?.customDate,
                        villageId = searchModel.patientFilter?.subVillageId,
                        referredSite = searchModel.patientFilter?.referredSite,
                        remainingAttempts = searchModel.patientFilter?.remainingAttempts,
                        todayCalledPatientTrackIds = todayCalledPatientTrackIds,
                    )
                    followUpList(payLoad)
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
        }
        return response
    }
}
