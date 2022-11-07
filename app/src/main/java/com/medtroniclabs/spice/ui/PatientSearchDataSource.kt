package com.medtroniclabs.spice.ui

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.medtroniclabs.spice.custom.SecuredPreference
import com.google.gson.annotations.SerializedName
import com.medtroniclabs.spice.data.model.*
import com.medtroniclabs.spice.network.ApiHelper

private const val PAGE_INDEX = 0
const val LIST_LIMIT = 10

class PatientSearchDataSource(
    private val isSiteBasedSearch: Boolean,
    private val apiHelper: ApiHelper,
    private val searchPatientId: String,
    private val model: AdvancedSearchModel,
    private val advancedSearchListener: AdvancedSearchListener,
    @SerializedName("operating_unit")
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
            val response : PatientListRespModel
            if (searchPatientId.isBlank()) {
                response = if (!isSiteBasedSearch)
                    apiHelper.advancedSearchCountry(
                        PatientListReqModel(
                            loadedCount,
                            LIST_LIMIT,
                            tenantId = model.tenantId,
                            firstName = model.firstName,
                            lastName = model.lastName,
                            phoneNumber = model.phoneNumber,
                            operatingUnit = operatingUnit,
                            filter = filters,
                            sort = sort,
                            isLabtestReferred = isLabtestReferred,
                            isMedicationPrescribed = isMedicationPrescribed
                        )
                    )
                else
                    apiHelper.advancedSearchSite(
                        PatientListReqModel(
                            loadedCount,
                            LIST_LIMIT,
                            tenantId = model.tenantId,
                            firstName = model.firstName,
                            lastName = model.lastName,
                            phoneNumber = model.phoneNumber,
                            filter = filters,
                            sort = sort,
                            isLabtestReferred = isLabtestReferred,
                            isMedicationPrescribed = isMedicationPrescribed
                        )
                    )
            } else {
                response = apiHelper.searchPatientById(
                    SearchPatientModel(
                        loadedCount,
                        LIST_LIMIT,
                        searchPatientId,
                        isSiteBasedSearch,
                        operatingUnit = operatingUnit,
                        filter = filters,
                        sort = sort,
                        isLabtestReferred = isLabtestReferred,
                        isMedicationPrescribed = isMedicationPrescribed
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