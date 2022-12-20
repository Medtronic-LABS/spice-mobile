package com.medtroniclabs.spice.ui

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.medtroniclabs.spice.data.model.PatientListRespModel
import com.medtroniclabs.spice.data.model.PatientsDataModel
import com.medtroniclabs.spice.network.ApiHelper
import com.medtroniclabs.spice.network.resource.APIResponse
import com.medtroniclabs.spice.ui.medicalreview.GetPatientsCount

private const val PAGE_INDEX = 0
const val LIST_LIMIT = 15

class PatientsDataSource(
    private val isPatientSearch: Boolean,
    private val isSiteBasedSearch: Boolean,
    private val searchModel: PatientsDataModel,
    private val apiHelper: ApiHelper,
    private val getPatientsCount: GetPatientsCount
) :
    PagingSource<Int, PatientListRespModel>() {

    private var loadedCount = 0

    override fun getRefreshKey(state: PagingState<Int, PatientListRespModel>): Int? {
        return state.anchorPosition?.let { anchorPosition ->
            state.closestPageToPosition(anchorPosition)?.prevKey?.plus(1)
                ?: state.closestPageToPosition(anchorPosition)?.nextKey?.minus(1)
        }
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, PatientListRespModel> {
        val pageIndex = params.key ?: PAGE_INDEX
        return try {
            val response: APIResponse<ArrayList<PatientListRespModel>>
            if (isPatientSearch) {
                if (searchModel.searchId.isNullOrBlank()) {
                    //Advanced Search
                    val request = PatientsDataModel(
                        skip = loadedCount,
                        limit = LIST_LIMIT,
                        firstName = searchModel.firstName,
                        lastName = searchModel.lastName,
                        phoneNumber = searchModel.phoneNumber,
                        tenantId = searchModel.tenantId,
                        operatingUnitId = searchModel.operatingUnitId,
                        isLabtestReferred = searchModel.isLabtestReferred,
                        isMedicationPrescribed = searchModel.isMedicationPrescribed,
                        patientSortDTO = searchModel.patientSortDTO,
                        patientFilterDTO = searchModel.patientFilterDTO
                    )
                    response =
                        if (isSiteBasedSearch) apiHelper.advancedSearchSite(request) else apiHelper.advancedSearchCountry(
                            request
                        )
                } else {
                    //National or Patient Id Search
                    response = apiHelper.searchPatientById(
                        PatientsDataModel(
                            skip = loadedCount,
                            limit = LIST_LIMIT,
                            isSearchUserOrgPatient = isSiteBasedSearch,
                            searchId = searchModel.searchId,
                            tenantId = searchModel.tenantId,
                            operatingUnitId = searchModel.operatingUnitId,
                            isLabtestReferred = searchModel.isLabtestReferred,
                            isMedicationPrescribed = searchModel.isMedicationPrescribed,
                            patientSortDTO = searchModel.patientSortDTO,
                            patientFilterDTO = searchModel.patientFilterDTO
                        )
                    )
                }
            } else {
                //Patient List
                response = apiHelper.patientsList(
                    PatientsDataModel(
                        skip = loadedCount,
                        limit = LIST_LIMIT,
                        tenantId = searchModel.tenantId,
                        operatingUnitId = searchModel.operatingUnitId,
                        isLabtestReferred = searchModel.isLabtestReferred,
                        isMedicationPrescribed = searchModel.isMedicationPrescribed,
                        patientSortDTO = searchModel.patientSortDTO,
                        patientFilterDTO = searchModel.patientFilterDTO
                    )
                )
            }
            val patientList: ArrayList<PatientListRespModel> = response.entity ?: ArrayList()
            val overallPatient: Int = response.totalCount ?: 0
            if (loadedCount == 0)
                getPatientsCount.patientsCount(overallPatient.toString())
            loadedCount += patientList.size
            LoadResult.Page(
                data = patientList,
                prevKey = if (pageIndex > PAGE_INDEX) pageIndex - 1 else null,
                nextKey = if (loadedCount < overallPatient) pageIndex + 1 else null
            )
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }
}