package com.medtroniclabs.spice.data.enrollment

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.FilterModel
import com.medtroniclabs.spice.data.model.PatientListReqModel
import com.medtroniclabs.spice.data.model.SearchResponse
import com.medtroniclabs.spice.network.ApiHelper
import com.medtroniclabs.spice.ui.RoleConstant
import com.medtroniclabs.spice.ui.medicalreview.GetPatientsCount

private const val PAGE_INDEX = 0
const val LIST_LIMIT = 10

class PatientListDataSource(
    private val apiHelper: ApiHelper,
    private val getPatientsCount: GetPatientsCount,
    private val operatingUnit: String?,
    private val filters: FilterModel? = null,
    private val sort: HashMap<String, Any>? = null,
    private val isLabtestReferred: Boolean,
    private val isMedicationPrescribed: Boolean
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
            val response = apiHelper.patientsList(
                PatientListReqModel(
                    loadedCount,
                    LIST_LIMIT,
                    operatingUnit = operatingUnit,
                    filter = filters,
                    sort = sort,
                    isLabtestReferred = isLabtestReferred,
                    isMedicationPrescribed = isMedicationPrescribed
                )
            )
            if (loadedCount == 0)
                getPatientsCount.patientsCount(response.total.toString())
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