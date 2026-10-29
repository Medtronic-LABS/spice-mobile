package org.medtroniclabs.uhis.repo

import kotlinx.coroutines.CancellationException
import org.medtroniclabs.uhis.data.APIResponse
import org.medtroniclabs.uhis.data.model.SubVillage
import org.medtroniclabs.uhis.data.transfer.TransferMemberListItem
import org.medtroniclabs.uhis.db.entity.ChiefDomEntity
import org.medtroniclabs.uhis.db.entity.DistrictEntity
import org.medtroniclabs.uhis.db.entity.DivisionEntity
import org.medtroniclabs.uhis.db.entity.VillageEntity
import org.medtroniclabs.uhis.network.ApiHelper
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.resource.ResourceState
import retrofit2.Response
import timber.log.Timber
import javax.inject.Inject

/**
 * Remote data for household and member transfer.
 */
class TransferRepository @Inject constructor(
    private val apiHelper: ApiHelper,
) {
    /**
     * Loads the divisions available for transfer search.
     */
    suspend fun getDivisions(): Resource<List<DivisionEntity>> =
        loadList(
            call = { apiHelper.getDivisions() },
            failure = "Divisions request failed",
        )

    /**
     * Loads the districts that belong to [divisionId].
     */
    suspend fun getDistricts(divisionId: Long): Resource<List<DistrictEntity>> =
        loadList(
            call = { apiHelper.getDistricts(divisionId) },
            failure = "Districts request failed for division",
        )

    /**
     * Loads the upazilas that belong to [districtId].
     */
    suspend fun getUpazilas(districtId: Long): Resource<List<ChiefDomEntity>> =
        loadList(
            call = { apiHelper.getUpazilas(districtId) },
            failure = "Upazilas request failed for district",
        )

    /**
     * Loads the unions that belong to [upazilaId].
     */
    suspend fun getUnions(upazilaId: Long): Resource<List<VillageEntity>> =
        loadList(
            call = { apiHelper.getUnions(upazilaId) },
            failure = "Unions request failed for upazila",
        )

    /**
     * Loads the villages that belong to [unionId].
     */
    suspend fun getVillages(unionId: Long): Resource<List<SubVillage>> =
        loadList(
            call = { apiHelper.getVillages(unionId) },
            failure = "Villages request failed for union",
        )

    /**
     * Loads members who can be transferred from the selected region.
     * Null [gender] or [ageRange] is left off the request.
     */
    suspend fun getTransferMembers(
        divisionId: Long,
        districtId: Long,
        upazilaId: Long,
        unionId: Long,
        villageId: Long,
        skip: Int = 0,
        limit: Int = 20,
        gender: String?,
        ageRange: String?,
    ): Resource<TransferMemberPage> =
        try {
            val response =
                apiHelper.getTransferMembers(
                    divisionId = divisionId,
                    districtId = districtId,
                    upazilaId = upazilaId,
                    unionId = unionId,
                    villageId = villageId,
                    skip = skip,
                    limit = limit,
                    gender = gender,
                    ageRange = ageRange,
                )
            val body = response.body()
            val members = body?.entityList ?: body?.entity
            if (!response.isSuccessful || body?.status != true || members == null) {
                Resource(state = ResourceState.ERROR)
            } else {
                Resource(
                    state = ResourceState.SUCCESS,
                    data = TransferMemberPage(members = members, totalCount = body.totalCount),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Member list request failed for village $villageId")
            Resource(state = ResourceState.ERROR)
        }

    private suspend fun <T> loadList(
        call: suspend () -> Response<APIResponse<ArrayList<T>>>,
        failure: String,
    ): Resource<List<T>> =
        try {
            val response = call()
            val body = response.body()
            val places = body?.entityList ?: body?.entity
            if (!response.isSuccessful || body?.status != true || places == null) {
                Resource(state = ResourceState.ERROR)
            } else {
                Resource(state = ResourceState.SUCCESS, data = places)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, failure)
            Resource(state = ResourceState.ERROR)
        }
}

/** One page of transferable members and the server's total matching count, when supplied. */
data class TransferMemberPage(
    val members: List<TransferMemberListItem>,
    val totalCount: Int?,
)
