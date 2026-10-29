package org.medtroniclabs.uhis.ui.transfer.datasource

import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import org.medtroniclabs.uhis.common.DateUtils
import org.medtroniclabs.uhis.data.transfer.TransferMemberListItem
import org.medtroniclabs.uhis.repo.TransferRepository
import org.medtroniclabs.uhis.ui.transfer.model.SearchLocation
import org.medtroniclabs.uhis.ui.transfer.model.TransferMember

private const val INITIAL_OFFSET = 0
const val TRANSFER_MEMBER_PAGE_LIMIT = 20

/** Loads transferable members with the same skip/limit Paging 3 pattern used by patient lists. */
class TransferMemberDataSource(
    private val location: SearchLocation,
    private val gender: String?,
    private val ageRange: String?,
    private val transferRepository: TransferRepository,
) : PagingSource<Int, TransferMember>() {
    override fun getRefreshKey(state: PagingState<Int, TransferMember>): Int? =
        state.anchorPosition?.let { anchorPosition ->
            val anchorPage = state.closestPageToPosition(anchorPosition)
            anchorPage?.prevKey?.plus(state.config.pageSize)
                ?: anchorPage?.nextKey?.minus(state.config.pageSize)?.coerceAtLeast(INITIAL_OFFSET)
        }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, TransferMember> {
        val skip = params.key ?: INITIAL_OFFSET
        val limit = params.loadSize
        return try {
            val result =
                transferRepository.getTransferMembers(
                    divisionId = location.divisionId,
                    districtId = location.districtId,
                    upazilaId = location.upazilaId,
                    unionId = location.unionId,
                    villageId = location.villageId,
                    skip = skip,
                    limit = limit,
                    gender = gender,
                    ageRange = ageRange,
                )
            if (!result.isSuccess()) {
                return LoadResult.Error(IllegalStateException("Member list request failed"))
            }

            val page = result.data
            val responseMembers = page?.members.orEmpty()
            val membersByHousehold = responseMembers.groupBy { member -> member.householdId }
            val members =
                responseMembers.map { item ->
                    val householdMembers =
                        item.householdId
                            ?.let { householdId -> membersByHousehold[householdId] }
                            .orEmpty()
                    item.toTransferMember(householdMembers)
                }
            val hasNextPage =
                page?.totalCount?.let { count -> skip + members.size < count }
                    ?: (members.size == limit)
            LoadResult.Page(
                data = members,
                prevKey = if (skip == INITIAL_OFFSET) null else (skip - limit).coerceAtLeast(INITIAL_OFFSET),
                nextKey = if (hasNextPage) skip + members.size else null,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }
}

private fun TransferMemberListItem.toTransferMember(householdMembers: List<TransferMemberListItem>): TransferMember =
    TransferMember(
        name = memberName.orEmpty(),
        gender = gender.orEmpty(),
        age = DateUtils.getV2YearMonthAndWeek(dateOfBirth).years,
        village = "",
        isExternal = externalMember == true,
        isHouseholdHead = memberName?.equals(householdHeadName, ignoreCase = true) == true,
        mobile = phoneNumber.orEmpty(),
        nid = nationalId.orEmpty(),
        householdHead = householdHeadName.orEmpty(),
        registrationDate = "",
        sk = shasthyaKormiName.orEmpty(),
        ss = shasthyaShebikaName.orEmpty(),
        totalInHousehold = householdMembers.size,
        services = persistentListOf(),
        id = memberId?.toLongOrNull() ?: 0L,
        patientId = patientId.orEmpty(),
        householdId = householdId?.toLongOrNull() ?: 0L,
        unionId = unionId ?: 0L,
        villageId = villageId ?: 0L,
        shasthyaShebikaId = shasthyaShebikaId ?: 0L,
        shasthyaKormiId = shasthyaKormiId ?: 0L,
        householdMemberNames =
            householdMembers
                .filterNot { member -> member.memberId == memberId }
                .mapNotNull { member -> member.memberName?.takeIf(String::isNotBlank) }
                .toImmutableList(),
    )
