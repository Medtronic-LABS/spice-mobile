package com.medtroniclabs.spice.ui

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.medtroniclabs.spice.data.model.*
import com.medtroniclabs.spice.network.ApiHelper

private const val PAGE_INDEX = 0
const val LIST_LIMIT = 10

class PatientSearchDataSource(
    private val isMyPatients: Boolean,
    private val isFromEnrollment: Boolean,
    private val isSiteBasedSearch: Boolean,
    private val apiHelper: ApiHelper,
    private val searchPatientId: String,
    private val model: AdvancedSearchModel,
    private val advancedSearchListener: AdvancedSearchListener,
    private val operating_unit: String?
) :
    PagingSource<Int, SearchResponse>() {

    private var loadedCount = 0

    override fun getRefreshKey(state: PagingState<Int, SearchResponse>): Int? {
        return state.anchorPosition?.let { anchorPosition ->
            state.closestPageToPosition(anchorPosition)?.prevKey?.plus(1)
                ?: state.closestPageToPosition(anchorPosition)?.nextKey?.minus(1)
        }
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, SearchResponse> {
        val pageIndex = params.key ?: PAGE_INDEX
        return try {
            val response : PatientListRespModel
            if (searchPatientId.isEmpty()) {
                response = if (!isSiteBasedSearch)
                    apiHelper.advancedSearchCountry(
                        PatientListReqModel(
                            loadedCount,
                            LIST_LIMIT,
                            is_from_enrollment = isFromEnrollment,
                            is_mypatients = isMyPatients,
                            model.tenant_id,
                            model.first_name,
                            model.last_name,
                            model.phone_number,
                            operating_unit = operating_unit
                        )
                    )
                else
                    apiHelper.advancedSearchSite(
                        PatientListReqModel(
                            loadedCount,
                            LIST_LIMIT,
                            is_from_enrollment = isFromEnrollment,
                            is_mypatients = isMyPatients,
                            model.tenant_id,
                            model.first_name,
                            model.last_name,
                            model.phone_number
//                            model.sort
                        )
                    )
            } else {
                response = apiHelper.searchPatientById(
                    SearchPatientModel(
                        loadedCount,
                        LIST_LIMIT,
                        searchPatientId,
                        isSiteBasedSearch,
                        is_from_enrollment = isFromEnrollment,
                        is_mypatients = isMyPatients,
                        operating_unit
                    )
                )
            }
            if (loadedCount == 0)
                advancedSearchListener.advancedPatientsCount(response.total.toString())
            loadedCount += response.data.size
            LoadResult.Page(
                data = response.data,
                prevKey = if (pageIndex > PAGE_INDEX) pageIndex - 1 else null,
                nextKey = if (loadedCount < response.total) pageIndex + 1 else null
            )
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }
}