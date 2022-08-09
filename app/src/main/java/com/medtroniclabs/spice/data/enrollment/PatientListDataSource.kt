package com.medtroniclabs.spice.data.enrollment

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.medtroniclabs.spice.common.IntentConstants.CVDRISKSCORE
import com.medtroniclabs.spice.common.IntentConstants.ISREDRISKPATIENT
import com.medtroniclabs.spice.common.IntentConstants.IntentNextMedicalReviewDate
import com.medtroniclabs.spice.data.model.PatientListReqModel
import com.medtroniclabs.spice.data.model.SearchResponse
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils.getSortHashmap
import com.medtroniclabs.spice.network.ApiHelper
import com.medtroniclabs.spice.ui.medicalreview.GetPatientsCount

private const val PAGE_INDEX = 0
const val LIST_LIMIT = 10

class PatientListDataSource(
    private val apiHelper: ApiHelper,
    private val getPatientsCount: GetPatientsCount,
    private val is_mypatients: Boolean,
    private val is_from_enrollment: Boolean,
    private val is_red_risk_patient: Int?,
    private val last_review_date: Int?,
    private val cvd_risk_score: Int,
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
            val sortListObject = ArrayList<Pair<String, Any>>()
            if (is_mypatients) {
                is_red_risk_patient?.let {
                    sortListObject.add(Pair(ISREDRISKPATIENT, it))
                }
                last_review_date?.let {
                    sortListObject.add(Pair(IntentNextMedicalReviewDate,it))
                }
            }
            sortListObject.add(Pair(CVDRISKSCORE, cvd_risk_score))
            val response = apiHelper.patientsList(
                PatientListReqModel(
                    loadedCount,
                    LIST_LIMIT,
                    is_from_enrollment = is_from_enrollment,
                    is_mypatients = is_mypatients,
                    sort = getSortHashmap(sortListObject),
                    operating_unit = operating_unit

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