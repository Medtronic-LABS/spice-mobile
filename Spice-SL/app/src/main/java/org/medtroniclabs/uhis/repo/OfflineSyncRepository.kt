package org.medtroniclabs.uhis.repo

import androidx.lifecycle.MutableLiveData
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.medtroniclabs.uhis.app.analytics.db.AnalyticsRepository
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.convertToUtcDateTime
import org.medtroniclabs.uhis.appextensions.postError
import org.medtroniclabs.uhis.appextensions.postSuccess
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.model.RequestMemberDetails
import org.medtroniclabs.uhis.data.offlinesync.model.Assessment
import org.medtroniclabs.uhis.data.offlinesync.model.AssessmentDetails
import org.medtroniclabs.uhis.data.offlinesync.model.AssessmentEncounter
import org.medtroniclabs.uhis.data.offlinesync.model.FollowUpCriteria
import org.medtroniclabs.uhis.data.offlinesync.model.HouseHold
import org.medtroniclabs.uhis.data.offlinesync.model.HouseHoldMember
import org.medtroniclabs.uhis.data.offlinesync.model.ProvenanceDto
import org.medtroniclabs.uhis.data.offlinesync.model.RequestGetSyncStatus
import org.medtroniclabs.uhis.data.offlinesync.model.ResponseInitialDownload
import org.medtroniclabs.uhis.data.offlinesync.model.ResponseMemberDetails
import org.medtroniclabs.uhis.data.offlinesync.model.ResponseSyncedFollowUps
import org.medtroniclabs.uhis.data.offlinesync.model.ResponseSyncedHouseholds
import org.medtroniclabs.uhis.data.offlinesync.model.ResponseSyncedMembers
import org.medtroniclabs.uhis.data.offlinesync.model.SavedMemberDetails
import org.medtroniclabs.uhis.data.offlinesync.model.SyncEntityList
import org.medtroniclabs.uhis.data.offlinesync.model.SyncResponse
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineConstant
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineConstant.OFFLINE_SYNC_TAG
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineSyncStatus
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineUtils
import org.medtroniclabs.uhis.data.offlinesync.utils.OutboundTxnIdEnsurer
import org.medtroniclabs.uhis.data.resource.RequestAllEntities
import org.medtroniclabs.uhis.db.entity.EntitiesName
import org.medtroniclabs.uhis.db.entity.FollowUp
import org.medtroniclabs.uhis.db.entity.FollowUpCall
import org.medtroniclabs.uhis.db.entity.MemberAssessmentHistoryEntity
import org.medtroniclabs.uhis.db.local.AssessmentHistoryResolver
import org.medtroniclabs.uhis.db.local.MemberAssessmentHistoryBulkInsertSql
import org.medtroniclabs.uhis.db.local.PregnancyDetailRebuilder
import org.medtroniclabs.uhis.db.local.RoomHelper
import org.medtroniclabs.uhis.network.ApiHelper
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH.ANC
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH.CHILD_MENU
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH.ChildHoodVisit
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH.PNC
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH.PNC_MOTHER_MENU
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH.visitNo
import org.medtroniclabs.uhis.ui.assessment.utils.AssessmentUtil
import org.medtroniclabs.uhis.ui.boarding.ResourceLoadingSyncProgress
import retrofit2.Response
import timber.log.Timber
import java.io.File
import java.lang.reflect.Type
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.measureTime
import kotlin.time.measureTimedValue

/**
 * Households + members + follow-ups ready to save, with per-API watermarks.
 *
 * [historyCatchUpFrom] is where assessment history's catch-up call starts: the earliest
 * presync-file time among the types that made a catch-up round, or null when none did.
 */
private data class SyncedEntityDownload(
    val download: ResponseInitialDownload,
    val householdsLastSynced: String?,
    val membersLastSynced: String?,
    val followUpsLastSynced: String?,
    val historyCatchUpFrom: String? = null,
)

/**
 * One API's two rounds. [second] is the catch-up call, null when there was no second round.
 */
private data class EntityRounds<T>(
    val first: T,
    val second: T?,
)

/**
 * Every entity type's rounds plus [historyCatchUpFrom], before `mergeRounds` folds them into a
 * [SyncedEntityDownload]. [followUps] is null when follow-ups were skipped.
 */
private data class SyncedEntityRounds(
    val households: EntityRounds<ResponseSyncedHouseholds>,
    val members: EntityRounds<ResponseSyncedMembers>,
    val followUps: EntityRounds<ResponseSyncedFollowUps>?,
    /** See [SyncedEntityDownload.historyCatchUpFrom]. */
    val historyCatchUpFrom: String?,
)

/**
 * Moves synced data between the device and the backend, in both directions.
 *
 * - **Upload:** [postOfflineUnSyncedChangesWithMutex] sends every unsynced household, member,
 *   assessment and follow-up as one batch, and [getSyncStatusForOffline] polls that batch until the
 *   backend has settled each entity.
 * - **Download:** [fetchSyncedData] pulls households, members, follow-ups and assessment history,
 *   incrementally from each entity's last-sync watermark, and saves them in one transaction.
 * - **Login sync:** [getInsertOrUpdateLocalData] runs the first full download on a device that has
 *   never synced; [applyResync] runs a backend-requested reset of part of the synced data.
 */
@Singleton
class OfflineSyncRepository @Inject constructor(
    private var apiHelper: ApiHelper,
    private var roomHelper: RoomHelper,
    private var analyticsRepository: AnalyticsRepository,
    private val metaRepository: MetaRepository,
) {
    private val mutex = Mutex()

    private suspend fun getUnSyncedAssessmentByPatientId(hhmId: Long): List<Assessment> = convertEntityToRequest(roomHelper.getUnSyncedAssessmentByHHMId(hhmId))

    private suspend fun getOtherUnSyncedAssessments(addedAssessmentIds: List<String>): List<Assessment> =
        convertEntityToRequest(roomHelper.getOtherUnSyncedAssessments(addedAssessmentIds))

    /**
     * Episode the assessment belongs to, so the backend can attach it to the right pregnancy or
     * childhood record.
     *
     * Reads only the episode saved in this assessment's linked history. Missing history or a
     * missing episode resolves to null; a newer member episode must never be substituted.
     * Other assessment types send no episode id.
     */
    private suspend fun getPregnancyEpisodeId(entity: AssessmentDetails): String? {
        val storedEpisodeId =
            roomHelper
                .getAssessmentHistoryByLocalAssessmentId(entity.id)
                ?.observations
                ?.pregnancyEpisodeId
        return PregnancyDetailRebuilder.resolveUploadEpisodeId(
            assessmentType = entity.assessmentType,
            storedEpisodeId = storedEpisodeId,
        )
    }

    /**
     * Maps local assessment rows to the upload payload.
     *
     * Side effect: an assessment without a txnId gets one generated and saved here (see
     * [ensureAssessmentTxnIdValue]), so a retry after a crash sends the same id.
     */
    private suspend fun convertEntityToRequest(list: List<AssessmentDetails>): List<Assessment> {
        val peerSupervisorId = SecuredPreference.getLong(SecuredPreference.EnvironmentKey.PEER_SUPERVISOR_ID.name)
        return list.map { entity ->
            val assessmentDetail = getAssessmentDetails(entity)
            Assessment(
                referenceId = entity.id,
                villageId = entity.villageId,
                shasthyaShebikaId = entity.shasthyaShebikaId,
                assessmentType = entity.assessmentType,
                assessmentDetails = assessmentDetail,
                version = entity.version,
                patientStatus = entity.referralStatus,
                referredReasons = entity.referredReason?.filter { it.isNotBlank() }?.joinToString(", "),
                summary = entity.otherDetails?.let { JsonParser.parseString(it) },
                peerSupervisorId = peerSupervisorId,
                encounter = AssessmentEncounter(
                    householdId = entity.householdId,
                    memberId = entity.memberId,
                    referred = entity.isReferred,
                    patientId = entity.patientId,
                    provenance = ProvenanceDto(
                        modifiedDate = entity.createdAt.convertToUtcDateTime(),
                    ),
                    latitude = entity.latitude,
                    longitude = entity.longitude,
                    customStatus = entity.status?.filter { it.isNotBlank() },
                    visitNumber = getVisitNumber(entity.assessmentType, assessmentDetail),
                    pregnancyEpisodeId = getPregnancyEpisodeId(entity),
                ),
                followUpId = entity.followUpId,
                updatedAt = entity.createdAt,
                txnId = ensureAssessmentTxnIdValue(entity.id, entity.txnId),
            )
        }
    }

    /**
     * The assessment's txnId, generating and saving one when it has none. The backend dedupes
     * uploads on txnId, so it must stay the same across retries of the same row.
     */
    private suspend fun ensureAssessmentTxnIdValue(
        assessmentId: Long,
        current: String?,
    ): String {
        val resolved = OutboundTxnIdEnsurer.resolve(current)
        if (resolved.wasGenerated) {
            roomHelper.updateAssessmentTxnId(assessmentId, resolved.txnId)
        }
        return resolved.txnId
    }

    /**
     * Gives every entity in the batch a txnId, including members and assessments nested under a
     * household or a mother, and saves each generated id to its row before the batch is sent.
     */
    private suspend fun ensureOutboundTxnIds(
        households: List<HouseHold>,
        members: List<HouseHoldMember>,
        assessments: List<Assessment>,
        followUps: List<FollowUp>,
    ) {
        households.forEach { household ->
            ensureHouseholdTxnId(household)
            household.householdMembers.forEach { ensureMemberTxnId(it) }
        }
        members.forEach { ensureMemberTxnId(it) }
        assessments.forEach { ensureAssessmentTxnId(it) }
        followUps.forEach { ensureFollowUpTxnId(it) }
    }

    private suspend fun ensureHouseholdTxnId(household: HouseHold) {
        val resolved = OutboundTxnIdEnsurer.resolve(household.txnId)
        if (resolved.wasGenerated) {
            household.txnId = resolved.txnId
            household.referenceId?.toLongOrNull()?.let { roomHelper.updateHouseholdTxnId(it, resolved.txnId) }
        }
    }

    private suspend fun ensureMemberTxnId(member: HouseHoldMember) {
        val resolved = OutboundTxnIdEnsurer.resolve(member.txnId)
        if (resolved.wasGenerated) {
            member.txnId = resolved.txnId
            member.referenceId?.toLongOrNull()?.let { roomHelper.updateMemberTxnId(it, resolved.txnId) }
        }
        // Nested entities travel inside this member, so they need their ids too.
        member.assessments.forEach { ensureAssessmentTxnId(it) }
        member.children?.forEach { ensureMemberTxnId(it) }
    }

    private suspend fun ensureAssessmentTxnId(assessment: Assessment) {
        val resolved = OutboundTxnIdEnsurer.resolve(assessment.txnId)
        if (resolved.wasGenerated) {
            assessment.txnId = resolved.txnId
            roomHelper.updateAssessmentTxnId(assessment.referenceId, resolved.txnId)
        }
    }

    private suspend fun ensureFollowUpTxnId(followUp: FollowUp) {
        val resolved = OutboundTxnIdEnsurer.resolve(followUp.txnId)
        if (resolved.wasGenerated) {
            followUp.txnId = resolved.txnId
            roomHelper.updateFollowUpTxnId(followUp.referenceId, resolved.txnId)
        }
    }

    private fun getAssessmentDetails(assessment: AssessmentDetails): JsonElement {
        val assessmentDetails = JsonParser.parseString(assessment.assessmentDetails)
        return assessmentDetails
    }

    /**
     * RMNCH visit number from the assessment JSON, for ANC, PNC (mother) and child visits; null
     * for every other assessment type.
     */
    private fun getVisitNumber(
        assessmentType: String,
        assessmentDetails: JsonElement,
    ): Long? =
        when (assessmentType.lowercase()) {
            ANC.lowercase() -> getRMNCHVisitNumber(ANC, assessmentDetails)
            PNC_MOTHER_MENU.lowercase() -> getRMNCHVisitNumber(PNC, assessmentDetails)
            CHILD_MENU.lowercase() -> getRMNCHVisitNumber(ChildHoodVisit, assessmentDetails)
            else -> null
        }

    /**
     * Reads `[key].visitNo` from the assessment JSON. Throws when either level is missing, which
     * would fail the whole upload, so callers only pass types whose form always has it.
     */
    private fun getRMNCHVisitNumber(
        key: String,
        assessmentDetails: JsonElement,
    ): Long =
        assessmentDetails.asJsonObject
            .get(key)
            .asJsonObject
            .get(visitNo)
            .asLong

    suspend fun getSyncStatus(request: RequestGetSyncStatus): Response<SyncResponse> = apiHelper.getOfflineSyncStatus(request)

    /**
     * Stamps the backend id and sync status on the local row of [tableName] with [id].
     *
     * @return the number of rows changed; 0 means no local row matched
     */
    private suspend fun updateFhirId(
        tableName: String,
        id: String,
        fhirId: String?,
        status: String,
    ): Int = roomHelper.updateFhirId(tableName, id, fhirId, status)

    /**
     * Login-time download. On a device that has never synced (no watermark at all) it deletes every
     * synced table, follow-ups included, and downloads everything. On a synced device it does
     * nothing here: the background sync after Landing keeps the data current.
     *
     * Posts success or error to [liveData].
     */
    suspend fun getInsertOrUpdateLocalData(
        liveData: MutableLiveData<Resource<Boolean>>,
        onProgress: ((Int) -> Unit)? = null,
    ) {
        // No watermark means no completed download, so whatever is in the tables can't be trusted
        // to match the server: start from empty.
        if (!hasCompletedServerSync()) {
            onProgress?.invoke(ResourceLoadingSyncProgress.INITIAL_DOWNLOAD_START)
            roomHelper.deleteAllHouseholds()
            roomHelper.deleteAllHouseholdMembers()
            roomHelper.deleteAllPregnancyDetails()
            roomHelper.deleteAllAssessments()
            roomHelper.deleteAllFollowUpCalls()
            roomHelper.deleteAllFollowUps()
            roomHelper.deleteAllMemberAssessmentHistory()

            val villageIds = roomHelper.getAllSubVillageIds()
            // Fetch Synced Data
            val isInitialDataSuccess = measureTimedValue { fetchSyncedData(villageIds, null, onProgress, isFirstTimeSync = true) }
            Timber.tag("bug_n_bug").d("Total time taken for response + data storage : ${isInitialDataSuccess.duration.inWholeSeconds}")

            if (isInitialDataSuccess.value) {
                // A first sync downloads everything, so it also covers any pending resync: a fresh
                // install, or a resync whose watermark removal left no watermark at all.
                pendingResyncToken()?.let {
                    markResyncTokenApplied(it)
                    logResyncEvent(AnalyticsDefinedParams.REMOTE_RESYNC_SUCCESS, it)
                }
                liveData.postSuccess(true)
            } else {
                liveData.postError("Something went wrong")
            }
        } else {
            onProgress?.invoke(ResourceLoadingSyncProgress.LOCAL_PERSIST_COMPLETE)
            liveData.postSuccess(true)
        }
    }

    /**
     * Scope of the pending resync token, or null when there is none or this device has never
     * synced (the normal first sync then covers it).
     */
    fun pendingResyncScope(): ResyncScope? {
        if (pendingResyncToken() == null || !hasCompletedServerSync()) {
            return null
        }
        return ResyncScope.fromName(SecuredPreference.getString(SecuredPreference.EnvironmentKey.RESYNC_PENDING_SCOPE.name))
    }

    /**
     * Promotes drafts and uploads every pending local change; the caller polls the batch.
     *
     * Drafts are normally promoted when Landing opens, but a session expiry goes straight to
     * login without passing Landing, so a form open at that moment can leave one behind. Promoting
     * here means the delete that follows (resync, village change) never blocks on it.
     */
    suspend fun uploadPendingChanges() {
        roomHelper.promoteDraftAssessmentsToNotSynced()
        postOfflineUnSyncedChangesWithMutex(OfflineConstant.SYNC_MODE_INITIAL)
    }

    /**
     * Uploads every pending local change before a resync deletes anything; the caller polls the
     * batch.
     */
    suspend fun uploadPendingChangesForResync() {
        pendingResyncToken()?.let { logResyncEvent(AnalyticsDefinedParams.REMOTE_RESYNC_STARTED, it) }
        uploadPendingChanges()
    }

    /**
     * True when any row a resync could delete has not reached the backend yet.
     */
    suspend fun hasUnsyncedLocalData(): Boolean =
        roomHelper.getUnSyncedHouseholdCount(resyncBlockingStatuses) > 0 ||
            roomHelper.getUnSyncedHouseholdMemberCount(resyncBlockingStatuses) > 0 ||
            roomHelper.getUnSyncedAssessmentCount(resyncBlockingStatuses) > 0 ||
            roomHelper.getUnSyncedFollowUpCount(resyncBlockingStatuses) > 0

    /**
     * Reports that a precondition stopped the resync at [stage]; the token stays pending.
     */
    suspend fun logResyncBlocked(stage: String) {
        pendingResyncToken()?.let {
            logResyncEvent(
                AnalyticsDefinedParams.REMOTE_RESYNC_BLOCKED,
                it,
                mapOf(AnalyticsDefinedParams.SYNC_STAGE to stage),
            )
        }
    }

    /**
     * Reports that the login stopped because the backend is correcting this user's data, with the
     * pending token and scope the freeze belongs to. Logged without them if no token is pending,
     * so the stop is still recorded.
     */
    suspend fun logResyncFrozen(isUploadResolved: Boolean) {
        val extraParams = mapOf(AnalyticsDefinedParams.RESYNC_UPLOAD_RESOLVED to isUploadResolved.toString())
        val token = pendingResyncToken()
        if (token != null) {
            logResyncEvent(AnalyticsDefinedParams.REMOTE_RESYNC_FROZEN, token, extraParams)
        } else {
            analyticsRepository.logEvent(
                eventName = AnalyticsDefinedParams.REMOTE_RESYNC_FROZEN,
                additionalParams = extraParams,
            )
        }
    }

    /**
     * Deletes [scope]'s tables and everything below them, then downloads them in full and the
     * rest incrementally. Marks the token applied on success; on failure it stays pending, and a
     * retry repeats the same steps.
     */
    suspend fun applyResync(
        scope: ResyncScope,
        liveData: MutableLiveData<Resource<Boolean>>,
        onProgress: ((Int) -> Unit)? = null,
    ) {
        val failedRowsDropped = countFailedRowsInScope(scope)
        scope.removedWatermarks.forEach { SecuredPreference.remove(it) }
        roomHelper.runInTransaction { deleteResyncScope(scope) }
        onProgress?.invoke(ResourceLoadingSyncProgress.INITIAL_DOWNLOAD_START)

        // Entities whose watermark is gone are fetched in full, the others incrementally.
        // isFirstTimeSync only makes the pregnancy/child rebuild fold the downloaded history
        // without re-reading the table, which is right here: every scope empties both tables and
        // downloads all history again.
        val villageIds = roomHelper.getAllSubVillageIds()
        val isSuccess = fetchSyncedData(villageIds, null, onProgress, isFirstTimeSync = true)
        val token = pendingResyncToken()
        if (isSuccess) {
            token?.let {
                markResyncTokenApplied(it)
                logResyncEvent(
                    AnalyticsDefinedParams.REMOTE_RESYNC_SUCCESS,
                    it,
                    mapOf(AnalyticsDefinedParams.RESYNC_FAILED_ROWS_DROPPED to failedRowsDropped.toString()),
                    scope,
                )
            }
            liveData.postSuccess(true)
        } else {
            token?.let { logResyncEvent(AnalyticsDefinedParams.REMOTE_RESYNC_FAILED, it, scope = scope) }
            liveData.postError("Something went wrong")
        }
    }

    /**
     * Deletes the tables a resync of [scope] downloads again, plus everything that depends on them.
     * Lower levels hold the local id of the level above, so resetting a level means resetting all
     * levels below it; history and pregnancy/child details go in every scope.
     */
    private suspend fun deleteResyncScope(scope: ResyncScope) {
        if (scope == ResyncScope.HOUSEHOLDS) {
            roomHelper.deleteAllHouseholds()
        }
        if (scope <= ResyncScope.MEMBERS) {
            roomHelper.deleteAllHouseholdMembers()
            // Assessments keep the member's local id, which re-inserted members don't get back.
            roomHelper.deleteAllAssessments()
        }
        if (scope == ResyncScope.FOLLOW_UPS) {
            roomHelper.deleteAllFollowUpCalls()
            roomHelper.deleteAllFollowUps()
        }
        roomHelper.deleteAllMemberAssessmentHistory()
        roomHelper.deleteAllPregnancyDetails() // also clears ChildVisitDetail
    }

    /**
     * Rows the backend rejected, which nothing retries; the resync deletes the ones in [scope].
     */
    private suspend fun countFailedRowsInScope(scope: ResyncScope): Int {
        val failed = listOf(OfflineSyncStatus.Failed.name)
        var count = 0
        if (scope == ResyncScope.HOUSEHOLDS) {
            count += roomHelper.getUnSyncedHouseholdCount(failed)
        }
        if (scope <= ResyncScope.MEMBERS) {
            count += roomHelper.getUnSyncedHouseholdMemberCount(failed) + roomHelper.getUnSyncedAssessmentCount(failed)
        }
        if (scope == ResyncScope.FOLLOW_UPS) {
            count += roomHelper.getUnSyncedFollowUpCount(failed)
        }
        return count
    }

    private fun pendingResyncToken(): String? = SecuredPreference.getString(SecuredPreference.EnvironmentKey.RESYNC_PENDING_TOKEN.name)

    /**
     * Records [token] as applied and clears the pending token and scope. The backend keeps
     * returning the same token on every login, and the last-applied one is what stops it from
     * triggering again.
     */
    private fun markResyncTokenApplied(token: String) {
        SecuredPreference.putString(SecuredPreference.EnvironmentKey.LAST_APPLIED_RESYNC_TOKEN.name, token)
        SecuredPreference.remove(SecuredPreference.EnvironmentKey.RESYNC_PENDING_TOKEN)
        SecuredPreference.remove(SecuredPreference.EnvironmentKey.RESYNC_PENDING_SCOPE)
    }

    /**
     * Logs a resync event for [token] with its scope: [scope] when given, since a success has
     * already cleared the pending one, otherwise the pending scope.
     */
    private suspend fun logResyncEvent(
        eventName: String,
        token: String,
        extraParams: Map<String, String> = emptyMap(),
        scope: ResyncScope? = null,
    ) {
        val scopeName = scope?.name ?: SecuredPreference.getString(SecuredPreference.EnvironmentKey.RESYNC_PENDING_SCOPE.name)
        analyticsRepository.logEvent(
            eventName = eventName,
            additionalParams = mapOf(
                AnalyticsDefinedParams.RESYNC_TOKEN to token,
                AnalyticsDefinedParams.RESYNC_SCOPE to scopeName,
            ) + extraParams,
        )
    }

    /**
     * Downloads households, members and follow-ups in parallel, then assessment history, and saves
     * everything in one transaction. The watermarks are written only after the save commits, so a
     * failure anywhere leaves them untouched and the next run asks for the same window again.
     *
     * Households, members and follow-ups each send their own watermark (see
     * [resolveEntityLastSyncTime]). Assessment history has none of its own, because its endpoint
     * returns no lastSyncTime: it uses [serverLastSyncedAt] instead, and null downloads all of it.
     *
     * For FO/PO/CHCP users the history request is built from member ids rather than villages: the
     * members in this download, the members the user served (practitioner query), and members who
     * received NCD services.
     *
     * @param villageIds villages to download
     * @param serverLastSyncedAt lastSyncTime for the assessment history request; null for all of it
     * @param isFirstTimeSync true when the history and pregnancy/child tables were emptied first, so
     * the pregnancy/child rebuild can fold the downloaded history without re-reading the table
     * @param isNewVillageSync true for villages just assigned to the user: downloads all of their
     * data, and leaves the watermarks alone because they also cover the user's other villages
     * @return true if every download and the local save succeeded
     */
    suspend fun fetchSyncedData(
        villageIds: List<Long> = listOf(),
        serverLastSyncedAt: String? = null,
        onProgress: ((Int) -> Unit)? = null,
        isFirstTimeSync: Boolean = false,
        isNewVillageSync: Boolean = false,
    ): Boolean {
        val syncedResponse = measureTimedValue { getSyncedEntities(villageIds, isNewVillageSync, onProgress) }
        Timber.tag("bug_n_bug").d("Time taken for fetch synced API : ${syncedResponse.duration.inWholeSeconds}")
        val syncedEntities = mergeRounds(syncedResponse.value ?: return false)
        onProgress?.invoke(ResourceLoadingSyncProgress.SYNCED_PAYLOAD_RECEIVED)

        val responseInitialDownload = syncedEntities.download
        val historyCatchUpFrom = syncedEntities.historyCatchUpFrom

        val onHistoryFirstRound: () -> Unit = {
            onProgress?.invoke(ResourceLoadingSyncProgress.ASSESSMENT_HISTORY_FIRST_ROUND_RECEIVED)
        }

        val assessmentHistory = measureTimedValue {
            if (CommonUtils.isFoPoOrChcp()) {
                // One round per request for these roles. They are the same roles `catchUpEnabled`
                // excludes in getSyncedEntities, so no entity catches up and historyCatchUpFrom is
                // always null here - keep both in step if that flag ever changes.
                val memberIds = mutableSetOf<Long>()
                val history = mutableListOf<MemberAssessmentHistoryEntity>()

                memberIds.addAll(extractSyncedMemberIds(responseInitialDownload.members))

                // First fetch practitioner-based records, then fetch history for those members.
                // A member may not be registered by this user but still have received care from
                // them; without their history some dashboards (e.g. Link to Care) can't be
                // calculated.
                val practitionerResponse = fetchMemberAssessmentHistory(
                    lastSyncedAt = serverLastSyncedAt,
                    practitionerId = SecuredPreference.getUserFhirId(),
                )
                onHistoryFirstRound()
                if (!practitionerResponse.isSuccessful) {
                    return false
                }
                history.addAll(practitionerResponse.body() ?: emptyList())

                // Members found in the practitioner-based history
                memberIds.addAll(extractAssessmentHistoryMemberIds(history))
                // Members who received NCD services
                memberIds.addAll(roomHelper.getMembersFromAssessmentHistoryWhoReceivedNCD())

                if (memberIds.isNotEmpty()) {
                    val memberResponse = fetchMemberAssessmentHistory(
                        lastSyncedAt = serverLastSyncedAt,
                        memberIds = memberIds.toList(),
                    )
                    if (!memberResponse.isSuccessful) {
                        return false
                    }
                    history.addAll(memberResponse.body() ?: emptyList())
                }

                history
            } else {
                // History makes a second call only when historyCatchUpFrom is set (see
                // getSyncedEntities). That happens on a first sync, a resync or a new-village
                // sync, where entities are downloaded in full from presync files.
                //
                // On a normal incremental sync, historyCatchUpFrom is null, so history is fetched
                // only once, from serverLastSyncedAt.
                val villageHistory = downloadRounds(
                    requestedSince = serverLastSyncedAt,
                    catchUpSince = { historyCatchUpFrom },
                    onFirstRound = onHistoryFirstRound,
                    emptyBody = { emptyList() },
                ) { since ->
                    fetchMemberAssessmentHistory(
                        villageList = villageIds,
                        lastSyncedAt = since,
                    )
                } ?: return false
                villageHistory.catchUpFirst()
            }
        }
        Timber.tag("bug_n_bug").d("Time taken for assessment history API : ${assessmentHistory.duration.inWholeSeconds}")
        onProgress?.invoke(ResourceLoadingSyncProgress.ASSESSMENT_HISTORY_RECEIVED)

        val downloadTime = measureTime { saveRequestInitialDownload(responseInitialDownload, assessmentHistory.value, isFirstTimeSync) }
        Timber.tag("bug_n_bug").d("Time taken for data storage : ${downloadTime.inWholeSeconds}")
        // Moving the watermarks forward here would skip changes in the other villages between the
        // old watermark and now; the next incremental sync starts from the old one instead.
        if (!isNewVillageSync) {
            persistEntityLastSyncTimes(syncedEntities)
        }
        onProgress?.invoke(ResourceLoadingSyncProgress.LOCAL_PERSIST_COMPLETE)
        return true
    }

    private fun extractSyncedMemberIds(members: List<HouseHoldMember>?): List<Long> = members.orEmpty().mapNotNull { it.id?.toLongOrNull() }

    private fun extractAssessmentHistoryMemberIds(history: List<MemberAssessmentHistoryEntity>): List<Long> =
        history.mapNotNull { it.memberFhirId?.toLongOrNull() }

    /**
     * Downloads one member with their assessment history and saves both, for a member the device
     * doesn't hold yet.
     *
     * @return the member's local id and date of birth, or null when the request or the save fails
     */
    suspend fun fetchAndSaveMemberDetails(memberId: String): SavedMemberDetails? {
        val response = apiHelper.getMemberDetails(RequestMemberDetails(memberId))
        if (!response.isSuccessful) {
            return null
        }
        val body = response.body()?.string() ?: return null
        return try {
            val gson = Gson()
            val type: Type = object : TypeToken<ResponseMemberDetails>() {}.type
            val memberDetails: ResponseMemberDetails? = gson.fromJson(body, type)
            memberDetails?.let { saveMemberDetailsResponse(it, memberId) }
        } catch (e: Exception) {
            Timber.d("Exception ${e.localizedMessage}")
            null
        }
    }

    /**
     * Saves the downloaded member as synced, then their history. When the insert reports no new
     * row, the member already exists and is looked up by [requestedMemberId].
     */
    private suspend fun saveMemberDetailsResponse(
        response: ResponseMemberDetails,
        requestedMemberId: String,
    ): SavedMemberDetails? {
        val localMemberId = roomHelper
            .insertOrUpdateHHMFromBE(
                response.member.toHouseholdMemberEntity(null, OfflineSyncStatus.Success),
            ).takeIf { it > 0 } ?: roomHelper.getHouseholdMemberIdByFhirId(requestedMemberId)
            ?: return null

        saveAssessmentHistory(response.assessmentHistory ?: emptyList())

        return SavedMemberDetails(
            localMemberId = localMemberId,
            dateOfBirth = response.member.dateOfBirth,
        )
    }

    /**
     * Resolves each row against existing local data, then persists in a single batch insert.
     *
     * The lookups feeding that resolution are themselves batched (one `IN (...)` query per lookup
     * kind, not one query per row) via [AssessmentHistoryResolver] - a per-row insert here once
     * turned a full first-time sync into N separate Room transactions (UHIS-1387), and per-row
     * *lookups* left in its place turned out to be just as costly on real hardware: ~53s of a 62s
     * sync for ~4000 rows on a device, against ~3s for the same rows on an emulator, because each
     * of those ~8000 individual SQLCipher-encrypted reads pays real per-call overhead that a fast
     * host CPU mostly hides (UHIS-2496 investigation).
     *
     * The insert itself is a chunked multi-row `INSERT OR REPLACE` ([MemberAssessmentHistoryBulkInsertSql])
     * rather than Room's per-row adapter, and on first-time sync [RoomHelper.rebuildPregnancyAndChildDetailForHistory]
     * folds directly from the in-memory resolved list instead of re-reading this table - together
     * with sharing one `Gson` instance in [OfflineStatusTypeConverter][org.medtroniclabs.uhis.db.converters.OfflineStatusTypeConverter],
     * these took this phase from ~9.4s to ~2s for ~6000 rows on real hardware (UHIS-2678 investigation).
     *
     * The lookups, resolution and insert run in one transaction, whoever calls this. The sync
     * download already wraps it in one; the member-details download does not. Keeping it atomic
     * here means [linkAssessmentHistoryToEncounter], which runs in its own transaction, always
     * lands wholly before or after it: before, the server row matches the stamped row by
     * encounterId; after, the link step finds the server row and deletes the local copy. Neither
     * order leaves two rows for one encounter. The unmatched-row diagnostic is logged after the
     * commit.
     */
    private suspend fun saveAssessmentHistory(
        assessmentHistory: List<MemberAssessmentHistoryEntity>,
        isFirstTimeSync: Boolean = false,
    ) {
        val filteredHistory = assessmentHistory
            .filterNot { AssessmentUtil.isMedicalReviewVisitService(it.serviceProvided) }
            .distinctBy(::assessmentHistoryDedupKey)
        if (filteredHistory.isEmpty()) return

        val (resolved, existingCandidatesForFallback) = roomHelper.runInTransaction {
            resolveAndInsertAssessmentHistory(filteredHistory, isFirstTimeSync)
        }
        reportUnmatchedHistoryBesideLocalRow(resolved, existingCandidatesForFallback)
    }

    /**
     * The transactional part of [saveAssessmentHistory]: looks up existing rows, resolves
     * [filteredHistory] against them and bulk-inserts the result.
     *
     * @return the resolved rows and the fallback candidates they were resolved against
     */
    private suspend fun resolveAndInsertAssessmentHistory(
        filteredHistory: List<MemberAssessmentHistoryEntity>,
        isFirstTimeSync: Boolean,
    ): Pair<List<MemberAssessmentHistoryEntity>, List<MemberAssessmentHistoryEntity>> {
        val memberFhirIds = filteredHistory.mapNotNull { it.memberFhirId }.distinct()
        val memberIdByFhirId = roomHelper.getHouseholdMemberIdsByFhirIds(memberFhirIds)

        val encounterIds = filteredHistory.mapNotNull { it.encounterId?.takeIf { id -> id.isNotBlank() } }.distinct()
        val existingByEncounterId = roomHelper.getAssessmentHistoriesByEncounterIds(encounterIds)

        // See AssessmentHistoryResolver.needsFallbackCandidate's KDoc for why this can't simply key
        // off "row has an encounterId" (UHIS-2676 regression, fixed in UHIS-2701).
        val fallbackMemberFhirIds = filteredHistory
            .filter { row -> AssessmentHistoryResolver.needsFallbackCandidate(row, existingByEncounterId) }
            .mapNotNull { it.memberFhirId }
            .distinct()
        val fallbackMemberIds = fallbackMemberFhirIds.mapNotNull { memberIdByFhirId[it] }.distinct()
        val existingCandidatesForFallback = if (fallbackMemberFhirIds.isEmpty() && fallbackMemberIds.isEmpty()) {
            emptyList()
        } else {
            roomHelper.getAssessmentHistoriesByMemberFhirIdsOrMemberIds(fallbackMemberFhirIds, fallbackMemberIds)
        }

        val resolved = AssessmentHistoryResolver.resolve(
            history = filteredHistory,
            memberIdByFhirId = memberIdByFhirId,
            existingByEncounterId = existingByEncounterId,
            existingCandidatesForFallback = existingCandidatesForFallback,
        )

        val serializedJsonColumns = MemberAssessmentHistoryBulkInsertSql.serializeJsonColumns(resolved)
        val queries = MemberAssessmentHistoryBulkInsertSql.buildChunkedQueries(resolved, serializedJsonColumns)
        roomHelper.executeMemberAssessmentHistoryBulkInsert(queries)

        roomHelper.rebuildPregnancyAndChildDetailForHistory(resolved, isFirstTimeSync)

        return resolved to existingCandidatesForFallback
    }

    /**
     * Diagnostic for duplicate history entries: logs one analytics event when a downloaded row
     * matched nothing locally (it was inserted as new), yet the same member already had a local row
     * for that service that the server's copy has not replaced - a row that should normally have
     * absorbed it. That is either a row with no encounterId, or a row created at submit (it still
     * carries its `localAssessmentId`) whose stamped encounterId did not come down in this
     * download, which is how a status fhirId that differs from the history encounterId would show
     * for some service type. The
     * event carries the number of such pairs and the first [MAX_UNMATCHED_HISTORY_RECORDS] of them
     * (server row beside the local one), so the field that kept them apart (visitDate text, member,
     * service) is visible without the device's database. The cap keeps the payload small after a
     * long download outage; the count stays exact.
     *
     * Each downloaded row can trigger this at most once: only rows inserted as new by this save are
     * checked, and a later download of the same server row matches it by encounterId. It can also
     * fire without a duplicate, e.g. a server row from another device next to an unconfirmed local
     * visit of the same service; the visit dates in the event tell them apart.
     */
    private suspend fun reportUnmatchedHistoryBesideLocalRow(
        resolved: List<MemberAssessmentHistoryEntity>,
        existingCandidatesForFallback: List<MemberAssessmentHistoryEntity>,
    ) {
        val downloadedEncounterIds = resolved.mapNotNullTo(HashSet()) { it.encounterId?.takeIf(String::isNotBlank) }
        val unreplacedLocalRows = existingCandidatesForFallback.filter { local ->
            local.encounterId.isNullOrBlank() ||
                (local.localAssessmentId != null && local.encounterId !in downloadedEncounterIds)
        }
        if (unreplacedLocalRows.isEmpty()) return
        val pairs = resolved
            .filter { it.id == 0L }
            .mapNotNull { row ->
                unreplacedLocalRows
                    .firstOrNull { local ->
                        val sameMember = (row.memberFhirId != null && local.memberFhirId == row.memberFhirId) ||
                            (row.memberId != null && local.memberId == row.memberId)
                        sameMember && local.serviceProvided?.equals(row.serviceProvided, ignoreCase = true) == true
                    }?.let { local -> row to local }
            }
        if (pairs.isEmpty()) return
        val records = pairs.take(MAX_UNMATCHED_HISTORY_RECORDS).map { (server, local) ->
            mapOf(
                AnalyticsDefinedParams.HISTORY_SERVICE_PROVIDED to server.serviceProvided,
                AnalyticsDefinedParams.HISTORY_SERVER_VISIT_DATE to server.visitDate,
                AnalyticsDefinedParams.HISTORY_SERVER_ENCOUNTER_ID to server.encounterId,
                AnalyticsDefinedParams.HISTORY_LOCAL_ID to local.id.toString(),
                AnalyticsDefinedParams.HISTORY_LOCAL_MEMBER_ID to local.memberId?.toString(),
                AnalyticsDefinedParams.HISTORY_LOCAL_VISIT_DATE to local.visitDate,
                AnalyticsDefinedParams.HISTORY_LOCAL_ASSESSMENT_ID to local.localAssessmentId?.toString(),
            )
        }
        Timber.tag(OFFLINE_SYNC_TAG).w("%d downloaded history rows matched no local row beside an unreplaced one: %s", pairs.size, records)
        analyticsRepository.logEvent(
            eventName = AnalyticsDefinedParams.ASSESSMENT_HISTORY_UNMATCHED_LOCAL_ROW,
            isCompleted = false,
            additionalParams = mapOf(
                AnalyticsDefinedParams.HISTORY_UNMATCHED_COUNT to pairs.size.toString(),
                AnalyticsDefinedParams.HISTORY_UNMATCHED_RECORDS to records,
            ),
        )
    }

    /**
     * Identity used to drop duplicate history rows within one download: the encounter id when
     * there is one, otherwise member + visit date + service.
     */
    private fun assessmentHistoryDedupKey(history: MemberAssessmentHistoryEntity): String =
        history.encounterId?.takeIf { it.isNotBlank() }
            ?: listOfNotNull(
                history.memberFhirId,
                history.visitDate,
                history.serviceProvided?.lowercase(Locale.ENGLISH),
            ).joinToString("|")

    /**
     * Persists one sync batch's households/members/follow-ups/assessment-history as a single Room
     * transaction, so this commits once instead of once per DAO call. Room's journal mode isn't set
     * explicitly here, so it defaults to `AUTOMATIC`: WAL where available, but a plain rollback
     * journal on any device Android classifies as low-RAM - and on a rollback journal, N separate
     * transactions pay N full commit/fsync costs where one shared transaction pays for one
     * (UHIS-2676 investigation).
     */
    private suspend fun saveRequestInitialDownload(
        requestInitialDownload: ResponseInitialDownload,
        assessmentHistory: List<MemberAssessmentHistoryEntity>,
        isFirstTimeSync: Boolean = false,
    ) = roomHelper.runInTransaction {
        val hhMappingTimed = measureTimedValue { insertHouseholds(requestInitialDownload.households) }
        Timber
            .tag("bug_n_bug")
            .d("Time taken for household sync : ${hhMappingTimed.duration.inWholeSeconds} for count : ${requestInitialDownload.households?.size}")
        val hhMemberTimed = measureTime { insertHouseholdMembers(requestInitialDownload.members, hhMappingTimed.value) }
        Timber.tag("bug_n_bug").d("Time taken for members sync : ${hhMemberTimed.inWholeSeconds} for count : ${requestInitialDownload.members?.size}")

        // Update households where count exceeds no of members
        roomHelper.updateUndercountedHouseholds()

        // Update guardian id if exists with respective to fhir_id
        roomHelper.updateGuardianHhIds()

        // Update households where count of disabilities exceeds actual no of disability members
        roomHelper.updateUndercountedDisabilityHouseholds()

        // List of changes for Followup incremental
        // 1. Delete All Followup where Followup id is null and SyncStatus is InProgress -> Because it is created from Mobile
        // 2. Update record when sync status is Not NotSynced
        // 3. Delete All FollowUp where isCompleted true and syncStatus is Success
        // Insert follow up
        val followUpTimed = measureTime {
            requestInitialDownload.followUps?.let { followUps ->
                followUps.forEach { followUp ->
                    followUp.patientStatus = followUp.patientStatus ?: ""
                    followUp.syncStatus = OfflineSyncStatus.Success
                }
                roomHelper.insertOrUpdateFollowUp(followUps)
                saveFollowUpCallDetails(followUps.flatMap { it.followUpDetails.orEmpty() })
            }
        }
        Timber.tag("bug_n_bug").d("Time taken for follow up sync : ${followUpTimed.inWholeSeconds} for count : ${requestInitialDownload.followUps?.size}")

        // Set FollowUpCriteria in Preference
        requestInitialDownload.followUpCriteria?.let {
            SecuredPreference.putFollowUpCriteria(it)
        } ?: run {
            val followUpCriteria = FollowUpCriteria(3, 5, 3, 7, 7, 5)
            SecuredPreference.putFollowUpCriteria(followUpCriteria)
        }
        val assessmentHistoryTimed = measureTime { saveAssessmentHistory(assessmentHistory, isFirstTimeSync) }
        Timber.tag("bug_n_bug").d("Time taken for assessment history sync : ${assessmentHistoryTimed.inWholeSeconds} for count : ${assessmentHistory.size}")
    }

    /**
     * Saves downloaded follow-up calls as synced. A call already on the device (same follow-up,
     * call date and caller) keeps its local id and follow-up link; a new one is linked through its
     * call register id.
     */
    private suspend fun saveFollowUpCallDetails(callDetails: List<FollowUpCall>) {
        if (callDetails.isEmpty()) return
        // The backend can hold the same call twice under different ids. The lookup below only
        // matches rows already saved, so copies arriving in one download are dropped here first.
        val uniqueCallDetails = callDetails.distinctBy { Triple(it.callRegisterId, it.callDate, it.calledByUserId) }
        // One lookup for every saved call of these follow-ups, matched in memory by follow-up,
        // call date and caller. A saved offline-sync call's followUpId is the backend follow-up id,
        // the same value a downloaded call carries as callRegisterId.
        val existingByKey = roomHelper
            .getFollowUpCallsByFollowUpIds(uniqueCallDetails.map { it.callRegisterId }.distinct())
            .associateBy { Triple(it.followUpId, it.callDate, it.calledByUserId) }
        val updatedCallDetails = uniqueCallDetails.map { callDetail ->
            val existingCall = existingByKey[Triple(callDetail.callRegisterId, callDetail.callDate, callDetail.calledByUserId)]
            if (existingCall != null) {
                callDetail.copy(id = existingCall.id, followUpId = existingCall.followUpId, isSynced = true)
            } else {
                callDetail.copy(followUpId = callDetail.callRegisterId, isSynced = true)
            }
        }
        roomHelper.insertFollowUpCall(updatedCallDetails)
    }

    /**
     * Saves downloaded households as synced. Households without a backend id are skipped.
     *
     * @return backend (FHIR) id to local id for every saved household, so this batch's members can
     * be linked without a lookup
     */
    private suspend fun insertHouseholds(households: List<HouseHold>?): Map<String, Long> {
        if (households.isNullOrEmpty()) return emptyMap()

        val householdsWithFhirId = households.filter { !it.id.isNullOrBlank() }
        if (householdsWithFhirId.isEmpty()) return emptyMap()

        val entities = householdsWithFhirId.map { it.toHouseholdEntity(OfflineSyncStatus.Success) }
        val localIds = roomHelper.insertOrUpdateHHFromBE(entities)

        // Relies on insertOrUpdateHHFromBE returning the local ids in input order.
        return householdsWithFhirId.mapIndexed { index, household -> household.id!! to localIds[index] }.toMap()
    }

    /**
     * Resolves each member's household in a handful of batch queries, then persists via
     * [RoomHelper.insertOrUpdateHHMFromBEBulk]'s chunked multi-row insert rather than Room's
     * per-row `@Insert` adapter - together with the `createdBy` cache in [SecuredPreference], this
     * took "members sync" from ~4s to ~1s for 4642 rows on real hardware (UHIS-2678 investigation).
     */
    private suspend fun insertHouseholdMembers(
        householdMembers: List<HouseHoldMember>?,
        hhIdMap: Map<String, Long>,
    ) {
        if (householdMembers.isNullOrEmpty()) return

        // hhIdMap only covers households from this same download batch - members whose household
        // was synced earlier need a DB fallback lookup by fhir_id, batched here instead of one
        // query per member.
        val missingHouseholdFhirIds = householdMembers
            .mapNotNull { it.householdId }
            .filterNot { hhIdMap.containsKey(it) }
            .distinct()
        val fallbackHhIdMap = if (missingHouseholdFhirIds.isEmpty()) {
            emptyMap()
        } else {
            roomHelper.getHouseholdIdsByFhirIds(missingHouseholdFhirIds)
        }

        val entities = householdMembers.mapNotNull { member ->
            val householdId = member.householdId?.let { hhIdMap[it] ?: fallbackHhIdMap[it] }
            if (member.householdId != null && householdId == null) {
                // Household FHIR id was set but not found locally - skip, matching the previous
                // per-member lookup behavior (getHouseholdIdByFhirId returning null skipped the insert).
                null
            } else {
                member.toHouseholdMemberEntity(householdId, OfflineSyncStatus.Success)
            }
        }

        roomHelper.insertOrUpdateHHMFromBEBulk(entities)
    }

    /**
     * Downloads households, members and follow-ups in parallel. Returns null if any call fails.
     *
     * How the catch-up works: a request sent with no lastSyncTime (first sync, resync, or
     * [isNewVillageSync]) is served from a presync file the backend generates on a schedule, so it
     * can be old, and each type's file can be from a different time. For each such type a second,
     * incremental call is made from the time the file returned. Both rounds are later merged with
     * the second round winning (see [mergeRounds]), and assessment history makes its own second
     * call from [SyncedEntityRounds.historyCatchUpFrom]. Everything is then saved once.
     * Requests that already carry a lastSyncTime make one call. FO/PO/CHCP never catch up.
     * Background: `docs/initial_download_presync_catch_up_proposal.md`.
     *
     * Skips [ApiHelper.fetchSyncedFollowUps] entirely for an SK user whose health facility is not
     * NCD-360: follow-ups are facility-linked referral work, which doesn't apply in a Non-NCD 360
     * (community-level-only) facility. In that case follow-ups stay null without failing the
     * overall download, and household/member sync proceeds as usual.
     */
    private suspend fun getSyncedEntities(
        villageList: List<Long>,
        isNewVillageSync: Boolean,
        onProgress: ((Int) -> Unit)? = null,
    ): SyncedEntityRounds? =
        try {
            coroutineScope {
                val skipFollowUps = CommonUtils.isSk() && !metaRepository.isNCD360Enabled()
                val lastSyncTime = { key: SecuredPreference.EnvironmentKey ->
                    if (isNewVillageSync) null else resolveEntityLastSyncTime(key)
                }
                // The assessment history block in fetchSyncedData assumes these same roles make a
                // single round - enabling catch-up here without updating it would move the entity
                // watermarks past history's, leaving a gap no later sync re-requests.
                val catchUpEnabled = !CommonUtils.isFoPoOrChcp()

                val householdsSince = lastSyncTime(SecuredPreference.EnvironmentKey.HOUSEHOLDS_LAST_SYNCED)
                val membersSince = lastSyncTime(SecuredPreference.EnvironmentKey.MEMBERS_LAST_SYNCED)
                // No fallback to SERVER_LAST_SYNCED: until this key is set, follow-ups are fetched
                // from the start, so an installation upgraded from a version that kept only open
                // follow-ups receives the completed ones and their calls once.
                val followUpsSince = if (isNewVillageSync) {
                    null
                } else {
                    SecuredPreference.getString(SecuredPreference.EnvironmentKey.FOLLOW_UPS_LAST_SYNCED_V2.name)
                }

                // Reported once every type's first call is back, so the progress bar still moves
                // while the catch-up calls run.
                val firstRoundsPending = AtomicInteger(if (skipFollowUps) 2 else 3)
                val onFirstRound = {
                    if (firstRoundsPending.decrementAndGet() == 0) {
                        onProgress?.invoke(ResourceLoadingSyncProgress.SYNCED_FIRST_ROUND_RECEIVED)
                    }
                }

                val householdsDeferred = async {
                    downloadRounds(householdsSince, { presyncCatchUpSince(catchUpEnabled, householdsSince, it.lastSyncTime) }, onFirstRound) { since ->
                        apiHelper.fetchSyncedHouseholds(RequestAllEntities(villageList, since))
                    }
                }
                val membersDeferred = async {
                    downloadRounds(membersSince, { presyncCatchUpSince(catchUpEnabled, membersSince, it.lastSyncTime) }, onFirstRound) { since ->
                        apiHelper.fetchSyncedMembers(RequestAllEntities(villageList, since))
                    }
                }
                val followUpsDeferred = if (skipFollowUps) {
                    null
                } else {
                    async {
                        downloadRounds(followUpsSince, { presyncCatchUpSince(catchUpEnabled, followUpsSince, it.lastSyncTime) }, onFirstRound) { since ->
                            apiHelper.fetchSyncedFollowUps(RequestAllEntities(villageList, since))
                        }
                    }
                }

                val households = householdsDeferred.await()
                val members = membersDeferred.await()
                val followUps = followUpsDeferred?.await()
                if (households == null || members == null || (followUps == null && !skipFollowUps)) {
                    return@coroutineScope null
                }

                SyncedEntityRounds(
                    households = households,
                    members = members,
                    followUps = followUps,
                    // The time history's second call starts from. It is set only when at least one
                    // type made a second call, and a type makes one only when it was requested
                    // without a lastSyncTime (first sync, resync, new villages). We take the
                    // earliest such file time, so history covers the oldest gap.
                    //
                    // On a normal incremental sync, every type sends a lastSyncTime, so none makes
                    // a second call, this stays null, and history is fetched only once.
                    historyCatchUpFrom = minLastSyncTime(
                        households.second?.let { households.first.lastSyncTime },
                        members.second?.let { members.first.lastSyncTime },
                        followUps?.second?.let { followUps.first.lastSyncTime },
                    ),
                )
            }
        } catch (e: Exception) {
            Timber.d("Exception ${e.localizedMessage}")
            null
        }

    /**
     * Runs one API: a first call, then a second (catch-up) call when [catchUpSince] asks for one.
     *
     * @param requestedSince lastSyncTime for the first call; null asks for everything, which the
     * backend serves from a presync file.
     * @param catchUpSince given the first response, the lastSyncTime for the second call, or null
     * for no second call.
     * @param onFirstRound called once the first call returns, whether or not it succeeded, so the
     * progress bar moves.
     * @param emptyBody what a 2xx with no body means - null (the default) makes it a failure.
     * @param call makes the request with the given lastSyncTime.
     * @return null when either call fails - a failed second call fails the whole result, not just
     * the catch-up - so the caller saves nothing and writes no watermark.
     */
    private suspend fun <T> downloadRounds(
        requestedSince: String?,
        catchUpSince: (T) -> String?,
        onFirstRound: () -> Unit,
        emptyBody: (() -> T)? = null,
        call: suspend (String?) -> Response<T>,
    ): EntityRounds<T>? {
        val firstResponse = call(requestedSince)
        onFirstRound()
        if (!firstResponse.isSuccessful) return null
        val first = firstResponse.body() ?: emptyBody?.invoke() ?: return null
        val catchUpFrom = catchUpSince(first) ?: return EntityRounds(first, null)
        val secondResponse = call(catchUpFrom)
        if (!secondResponse.isSuccessful) return null
        val second = secondResponse.body() ?: emptyBody?.invoke() ?: return null
        return EntityRounds(first, second)
    }

    /**
     * The lastSyncTime for an entity type's catch-up call, or null for no catch-up.
     *
     * A type catches up only when [catchUpEnabled] (false for FO/PO/CHCP), it was requested with
     * no lastSyncTime ([requestedSince] is null, so the response came from a presync file), and
     * the response returned a non-blank [responseLastSyncTime] to continue from.
     */
    private fun presyncCatchUpSince(
        catchUpEnabled: Boolean,
        requestedSince: String?,
        responseLastSyncTime: String?,
    ): String? =
        if (catchUpEnabled && requestedSince == null) {
            responseLastSyncTime?.takeIf { it.isNotBlank() }
        } else {
            null
        }

    /**
     * Catch-up rows first, so [saveAssessmentHistory]'s `distinctBy` keeps the newer copy.
     */
    private fun <T> EntityRounds<List<T>>.catchUpFirst(): List<T> = (second ?: emptyList()) + first

    /**
     * Folds every type's rounds into the [SyncedEntityDownload] the save path expects.
     *
     * Lists are merged by [mergeSyncRounds]. `followUpCriteria` is not a list: the second
     * round's value is taken when present, else the first round's. Each watermark is the second
     * round's time when there was one ([latestOfRounds]).
     */
    private fun mergeRounds(rounds: SyncedEntityRounds): SyncedEntityDownload {
        val (households, members, followUps) = rounds
        return SyncedEntityDownload(
            download = ResponseInitialDownload(
                households = mergeSyncRounds(households.first.households, households.second?.households) { it.id },
                members = mergeSyncRounds(members.first.members, members.second?.members) { it.id },
                followUps = mergeSyncRounds(followUps?.first?.followUps, followUps?.second?.followUps) { it.id?.toString() },
                followUpCriteria = followUps?.let { it.second?.followUpCriteria ?: it.first.followUpCriteria },
            ),
            householdsLastSynced = latestOfRounds(households.first.lastSyncTime, households.second?.lastSyncTime),
            membersLastSynced = latestOfRounds(members.first.lastSyncTime, members.second?.lastSyncTime),
            followUpsLastSynced = followUps?.let { latestOfRounds(it.first.lastSyncTime, it.second?.lastSyncTime) },
            historyCatchUpFrom = rounds.historyCatchUpFrom,
        )
    }

    /**
     * Merges a type's two rounds, catch-up first so `distinctBy` keeps the newer copy of a
     * record that is in both. Rows without an id are appended, never deduplicated.
     */
    private fun <T> mergeSyncRounds(
        first: List<T>?,
        second: List<T>?,
        idOf: (T) -> String?,
    ): List<T>? {
        if (second.isNullOrEmpty()) return first
        if (first.isNullOrEmpty()) return second
        val (withId, withoutId) = (second + first).partition { !idOf(it).isNullOrBlank() }
        return withId.distinctBy(idOf) + withoutId
    }

    /**
     * The watermark to store: the catch-up round's time, else the first round's.
     */
    private fun latestOfRounds(
        first: String?,
        second: String?,
    ): String? = second?.takeIf { it.isNotBlank() } ?: first

    /**
     * Requests assessment history, filtered by villages, members or practitioner; whichever are
     * set. A null [lastSyncedAt] asks for all of it.
     */
    private suspend fun fetchMemberAssessmentHistory(
        villageList: List<Long> = emptyList(),
        lastSyncedAt: String? = null,
        memberIds: List<Long> = emptyList(),
        practitionerId: String? = null,
    ): Response<List<MemberAssessmentHistoryEntity>> {
        val request = RequestAllEntities(
            villageIds = villageList,
            lastSyncTime = lastSyncedAt,
            memberIds = memberIds,
            practitionerId = practitionerId,
        )
        return apiHelper.fetchMemberAssessmentHistory(request)
    }

    private fun deleteDirectory(directory: File): Boolean {
        if (directory.exists()) {
            directory.listFiles()?.forEach { file ->
                if (file.isDirectory) {
                    deleteDirectory(file)
                } else {
                    file.delete()
                }
            }
        }

        return directory.delete()
    }

    /**
     * Prepares members for upload: attaches each member's unsynced assessments, and nests newborns
     * not yet known to the backend (no backend id) under their mother, so the backend can create
     * them together. A nested child is removed from the top-level list.
     *
     * Adds every member's and assessment's local id to [memberIds] and [assessmentIds], which the
     * caller uses to mark them in progress and to find the remaining assessments.
     */
    private suspend fun formatMemberForPnc(
        input: List<HouseHoldMember>,
        memberIds: MutableList<String>,
        assessmentIds: MutableList<String>,
    ): List<HouseHoldMember> {
        val motherIds = mutableSetOf<String>()

        input.forEach { hhm ->
            memberIds.add(hhm.referenceId!!)
            hhm.motherReferenceId?.let {
                hhm.isChild = true
                motherIds.add(it)
            }
            hhm.assessments = getUnSyncedAssessmentByPatientId(hhm.referenceId.toLong())
            assessmentIds.addAll(hhm.assessments.map { it.referenceId.toString() })
        }

        val childIds = mutableListOf<String>()
        motherIds.forEach { motherId ->
            val children = input.filter { it.motherReferenceId == motherId && it.id == null }
            val mother = input.find { it.referenceId == motherId }
            if (children.isNotEmpty()) {
                if (mother != null) {
                    mother.children = children
                    // Remove only children that are explicitly nested under mother.
                    childIds.addAll(children.map { it.referenceId!! })
                }
            }
        }

        return input.filter { !childIds.contains(it.referenceId) }
    }

    /**
     * Uploads every unsynced household, member, assessment and follow-up as one batch.
     *
     * Members are nested under their household and newborns under their mother; assessments under
     * their member where possible. Everything sent is marked InProgress and the batch's request id
     * saved before the call; [getSyncStatusForOffline] settles the batch later.
     *
     * @return the batch's request id, or an empty list when there was nothing to upload. A failed
     * call still returns the id: the status poll decides the outcome, not this call.
     */
    private suspend fun postOfflineUnSyncedChanges(syncMode: String): List<String> {
        val householdIds = mutableListOf<String>()
        val householdMemberIds = mutableListOf<String>()
        val assessmentIds = mutableListOf<String>()
        val followUpIds = mutableListOf<Long>()

        val houseHoldList = roomHelper.getAllUnSyncedHouseHolds(householdIds) // Hot Fix change - Done
        householdIds.addAll(houseHoldList.map { it.referenceId!! })
        houseHoldList.forEach { householdEntity ->
            val memberList =
                roomHelper.getAllUnSyncedHouseHoldMembers((householdEntity.referenceId!!.toLong())) // Hot Fix Change - Need to check

            householdEntity.householdMembers.addAll(formatMemberForPnc(memberList, householdMemberIds, assessmentIds))
        }

        val members = roomHelper.getOtherHouseholdMembers(householdMemberIds) // Hot Fix Change - Need to check
        val otherMembers = formatMemberForPnc(members, householdMemberIds, assessmentIds)

        // Assessment
        val otherAssessments = getOtherUnSyncedAssessments(assessmentIds) // Hot Fix change - Done
        assessmentIds.addAll(otherAssessments.map { it.referenceId.toString() })

        // Followup
        val allFollowUps = roomHelper.getAllFollowUpRequests()
        allFollowUps.forEach { followUp ->
            followUpIds.add(followUp.referenceId)
            followUp.id?.let {
                followUp.followUpDetails = roomHelper.getAllFollowUpCalls(it)
            }
        }

        // Nothing to Post anything
        if (houseHoldList.isEmpty() &&
            otherMembers.isEmpty() &&
            otherAssessments.isEmpty() &&
            allFollowUps.isEmpty()
        ) {
            return listOf()
        }

        analyticsRepository.logEvent(
            eventName = AnalyticsDefinedParams.POST_OFFLINE_SYNC_TRIGGERED,
            additionalParams = mapOf(
                AnalyticsDefinedParams.SYNC_MODE to syncMode,
                AnalyticsDefinedParams.SYNC_HOUSEHOLD_COUNT to houseHoldList.size.toString(),
                AnalyticsDefinedParams.SYNC_HOUSEHOLD_MEMBER_COUNT to otherMembers.size.toString(),
                AnalyticsDefinedParams.SYNC_ASSESSMENT_COUNT to otherAssessments.size.toString(),
                AnalyticsDefinedParams.SYNC_FOLLOW_UP_COUNT to allFollowUps.size.toString(),
            ),
        )

        // Safety net: every outbound create/edit must carry a txnId for server-side dedupe.
        // Persist any backfill so a crashed retry reuses the same id.
        ensureOutboundTxnIds(houseHoldList, otherMembers, otherAssessments, allFollowUps)

        val request = OfflineUtils.getRequestObject()
        request[OfflineConstant.SYNC_MODE] = syncMode
        request[OfflineConstant.HOUSE_HOLDS] = houseHoldList
        request[OfflineConstant.HOUSE_HOLD_MEMBERS] = otherMembers
        request[OfflineConstant.ASSESSMENTS] = otherAssessments
        request[OfflineConstant.FOLLOWUPS] = allFollowUps

        val data = Gson().toJson(request)
        Timber.tag("post data here").d(data)

        // This endpoint always responds HTTP 200 regardless of outcome, and the body's `status`
        // flag isn't a reliable accept/reject signal either (confirmed against actual backend
        // behavior) - so there's no way to react differently to success vs. failure here. Mark
        // everything InProgress and save the request id BEFORE making the call (not after), so
        // tracking survives even if the process dies anywhere between sending the request and
        // getting a response back. The separate status-check poll is what actually resolves this
        // batch - see getSyncStatusForOffline().
        //
        // OFFLINE_SYNC_REQUEST_ID is saved here, once, for every sync mode - callers (ScheduledSyncWork,
        // OfflineSyncViewModel, ResourceLoadingViewModel) used to each save it themselves after this
        // function returned, which was both duplicated and inconsistent (a couple of call sites
        // never saved it at all), and left the same process-death gap this function otherwise closes.
        //
        // FollowUpCall is deliberately not marked here - its isSynced flag is set only once
        // fetchSyncedData() downloads confirmed data back from the server, not just because a call
        // was bundled into this payload (see saveFollowUpCallDetails()).
        val requestId = request[OfflineConstant.REQUEST_ID] as String
        roomHelper.changeHouseholdStatus(householdIds, OfflineSyncStatus.InProgress.name)
        roomHelper.changeHouseholdMemberStatus(householdMemberIds, OfflineSyncStatus.InProgress.name)
        roomHelper.changeAssessmentStatus(assessmentIds, OfflineSyncStatus.InProgress.name)
        roomHelper.changeFollowUpStatus(followUpIds, OfflineSyncStatus.InProgress.name)

        // Written synchronously (commit, not apply) - this is the only durable record that a
        // batch was sent at all, and the next sync pass's status-check depends on it existing.
        SecuredPreference.saveStringArray(
            SecuredPreference.EnvironmentKey.OFFLINE_SYNC_REQUEST_ID.name,
            arrayOf(requestId),
            commit = true,
        )

        try {
            apiHelper.postOfflineSync(request)
        } catch (e: Exception) {
            // Nothing more to do here - the status-check poll is what determines the real outcome,
            // not this call's result. Still log it, though - otherwise a real network failure here
            // leaves no trace at all.
            analyticsRepository.logEvent(
                eventName = AnalyticsDefinedParams.POST_OFFLINE_SYNC_API_EXCEPTION,
                isCompleted = false,
                additionalParams = mapOf(AnalyticsDefinedParams.SYNC_MODE to syncMode),
            )
            Timber.tag(OFFLINE_SYNC_TAG).w(e, "postOfflineSync threw for requestId=$requestId")
        }

        return listOf(requestId)
    }

    // The entity types the device has a table for. The status response also lists the server's own
    // join rows (MemberAssessmentFollowUpMap, HouseholdMemberMap), which the device neither
    // uploaded nor stores; applying a result for one would match nothing and be counted as
    // unmatched, raising a data-loss alert for a write that was never supposed to happen.
    private val locallyStoredEntityTypes = setOf(
        EntitiesName.HOUSEHOLD,
        EntitiesName.HOUSEHOLD_MEMBER,
        EntitiesName.ASSESSMENT,
        EntitiesName.FOLLOW_UP,
    )

    /**
     * Applies whatever per-entity results a status response carries (Success and Failed are
     * persisted, InProgress is left alone) and reports whether every entity has reached a terminal
     * state.
     *
     * @return true when no entity in [entityList] is still InProgress
     */
    private suspend fun applyEntityStatuses(
        entityList: List<SyncEntityList>?,
        requestId: String,
    ): Boolean {
        var isAllEntitiesSynced = true
        var applied = 0
        var unmatched = 0
        entityList?.forEach { entity ->
            when (entity.status) {
                OfflineSyncStatus.Success.name -> {
                    // FollowUp is exempt from the fhirId requirement: it is not a FHIR resource,
                    // so it resolves Success with fhirId null and there is nothing to stamp - only
                    // the status to settle. Requiring one skipped it silently, yet every entity was
                    // terminal, so the worker declared the batch done and the row stayed InProgress
                    // for good.
                    val hasStampOrNeedsNone = entity.fhirId != null || entity.type == EntitiesName.FOLLOW_UP
                    if (entity.type != null && entity.referenceId != null &&
                        entity.type in locallyStoredEntityTypes && hasStampOrNeedsNone
                    ) {
                        if (applyStatus(requestId, entity.type, entity.referenceId, entity.fhirId, OfflineSyncStatus.Success.name)) {
                            applied++
                        } else {
                            unmatched++
                        }
                    }
                }

                OfflineSyncStatus.Failed.name -> {
                    // No fhirId condition: a Failed result carries none for any type, since the
                    // server has nothing to report an id for.
                    if (entity.type != null && entity.referenceId != null && entity.type in locallyStoredEntityTypes) {
                        if (applyStatus(requestId, entity.type, entity.referenceId, entity.fhirId, OfflineSyncStatus.Failed.name)) {
                            applied++
                        } else {
                            unmatched++
                        }
                    }
                }

                OfflineSyncStatus.InProgress.name -> {
                    isAllEntitiesSynced = false
                }
            }
        }
        val total = entityList?.size ?: 0
        Timber.tag(OFFLINE_SYNC_TAG).i(
            "requestId=%s: applied %d of %d entity results (%d matched no local row)",
            requestId,
            applied,
            total,
            unmatched,
        )

        // Reported only when a *terminal* result failed to land. Deliberately not "applied == 0":
        // a response whose entities are all still InProgress applies nothing and is perfectly
        // healthy, so keying off that would fire on every normal poll of a resolving batch and
        // bury the real signal. unmatched > 0 means the backend considers a record settled while
        // the device has no row for it - the shape of silent data loss, and invisible to every
        // other signal the device emits. One event per batch, not per entity: see
        // AnalyticsDefinedParams.
        if (unmatched > 0) {
            analyticsRepository.logEvent(
                eventName = AnalyticsDefinedParams.OFFLINE_SYNC_STATUS_NOT_APPLIED,
                isCompleted = false,
                additionalParams = mapOf(
                    AnalyticsDefinedParams.SYNC_REQUEST_ID to requestId,
                    AnalyticsDefinedParams.SYNC_ENTITY_TOTAL_COUNT to total.toString(),
                    AnalyticsDefinedParams.SYNC_ENTITY_APPLIED_COUNT to applied.toString(),
                    AnalyticsDefinedParams.SYNC_ENTITY_UNMATCHED_COUNT to unmatched.toString(),
                ),
            )
        }
        return isAllEntitiesSynced
    }

    /**
     * Persists one entity result and reports whether it actually changed a row.
     *
     * A result that matches nothing locally is the shape of a silent data-loss bug - the
     * backend believes the record is synced while the device still has it pending - so it is
     * logged rather than discarded.
     */
    private suspend fun applyStatus(
        requestId: String,
        type: String,
        referenceId: String,
        fhirId: String?,
        status: String,
    ): Boolean {
        val rowsChanged = updateFhirId(type, referenceId, fhirId, status)
        if (rowsChanged > 0 && type == EntitiesName.ASSESSMENT && status == OfflineSyncStatus.Success.name && fhirId != null) {
            referenceId.toLongOrNull()?.let { linkAssessmentHistoryToEncounter(it, fhirId) }
        }
        if (rowsChanged == 0) {
            Timber.tag(OFFLINE_SYNC_TAG).w(
                "requestId=%s: %s/%s -> %s matched no local row",
                requestId,
                type,
                referenceId,
                status,
            )
        }
        return rowsChanged > 0
    }

    /**
     * Ties the history row created at submit for [localAssessmentId] to its backend [encounterId]
     * (the confirmed Assessment's fhirId), so the history download matches it by encounterId
     * rather than by visitDate/serviceProvided, whose exact string match has let the server copy
     * in as a second row.
     *
     * When the server copy has already been downloaded as a separate row, the local one is removed
     * instead of being stamped, leaving the server row as the only one for this encounter; that
     * deletion is reported as an analytics event once the transaction has committed. A failure here
     * is logged and does not affect the status that was already applied: the row then falls back
     * to the visitDate match, as before.
     */
    private suspend fun linkAssessmentHistoryToEncounter(
        localAssessmentId: Long,
        encounterId: String,
    ) {
        try {
            val deleted = roomHelper.runInTransaction {
                val local = roomHelper.getAssessmentHistoryByLocalAssessmentId(localAssessmentId) ?: return@runInTransaction null
                val downloaded = roomHelper.getMemberAssessmentHistoryByEncounterId(encounterId)
                when {
                    downloaded == null -> {
                        roomHelper.updateAssessmentHistoryEncounterId(local.id, encounterId)
                        null
                    }

                    downloaded.id != local.id -> {
                        roomHelper.deleteMemberAssessmentHistory(local)
                        local to downloaded
                    }

                    else -> {
                        null
                    }
                }
            }
            deleted?.let { (local, downloaded) -> reportLocalHistoryRowDeleted(local, downloaded) }
        } catch (e: Exception) {
            Timber.tag(OFFLINE_SYNC_TAG).w(e, "Could not link history of assessment %d to encounter %s", localAssessmentId, encounterId)
        }
    }

    /**
     * Reports that [local], the history row created at submit, was deleted because [downloaded],
     * the server's copy of the same encounter, already existed as a separate row.
     */
    private suspend fun reportLocalHistoryRowDeleted(
        local: MemberAssessmentHistoryEntity,
        downloaded: MemberAssessmentHistoryEntity,
    ) {
        Timber.tag(OFFLINE_SYNC_TAG).w(
            "Deleted local history %d (assessment %s, %s) - server row %d already held encounter %s (%s)",
            local.id,
            local.localAssessmentId,
            local.visitDate,
            downloaded.id,
            downloaded.encounterId,
            downloaded.visitDate,
        )
        analyticsRepository.logEvent(
            eventName = AnalyticsDefinedParams.ASSESSMENT_HISTORY_LOCAL_ROW_DELETED,
            isCompleted = true,
            additionalParams = mapOf(
                AnalyticsDefinedParams.HISTORY_SERVICE_PROVIDED to local.serviceProvided,
                AnalyticsDefinedParams.HISTORY_SERVER_VISIT_DATE to downloaded.visitDate,
                AnalyticsDefinedParams.HISTORY_SERVER_ENCOUNTER_ID to downloaded.encounterId,
                AnalyticsDefinedParams.HISTORY_LOCAL_ID to local.id.toString(),
                AnalyticsDefinedParams.HISTORY_LOCAL_MEMBER_ID to local.memberId?.toString(),
                AnalyticsDefinedParams.HISTORY_LOCAL_VISIT_DATE to local.visitDate,
                AnalyticsDefinedParams.HISTORY_LOCAL_ASSESSMENT_ID to local.localAssessmentId?.toString(),
            ),
        )
    }

    /**
     * Polls the backend for one batch's per-entity results and applies them locally.
     *
     * @return true when this batch needs no further polling.
     */
    suspend fun getSyncStatusForOffline(id: String): Boolean {
        val req = RequestGetSyncStatus(requestId = id)
        try {
            // Get Sync Status
            val response = getSyncStatus(req)
            if (response.isSuccessful) {
                val entityList = response.body()?.entityList
                if (entityList.isNullOrEmpty()) {
                    // An empty list means the server has no record of this batch at all - it is
                    // not "still resolving". The create endpoint persists every entity as
                    // InProgress before it responds (confirmed against backend behaviour), so any
                    // batch that reached the server answers a status check with a non-empty list,
                    // whatever stage it has got to. Empty therefore means the create never landed,
                    // and waiting longer cannot change that.
                    //
                    // Revert every currently-InProgress record directly so it's retryable on the
                    // next pass; backend txnId dedupe makes a redundant resubmission harmless if
                    // a different, still-outstanding batch happens to get swept up too.
                    // Reported: this means an upload never reached the server, and it triggers a
                    // blanket revert of every InProgress row. Both are rare and serious enough
                    // that the rate is worth watching on real installs.
                    analyticsRepository.logEvent(
                        eventName = AnalyticsDefinedParams.OFFLINE_SYNC_BATCH_UNKNOWN_TO_SERVER,
                        isCompleted = false,
                        additionalParams = mapOf(AnalyticsDefinedParams.SYNC_REQUEST_ID to id),
                    )
                    Timber.tag(OFFLINE_SYNC_TAG).w("requestId=%s unknown to the server - reverting InProgress records", id)
                    roomHelper.revertAllInProgressToNetworkError()
                    return true
                }

                return applyEntityStatuses(entityList, id)
            } else {
                Timber.tag(OFFLINE_SYNC_TAG).w("Status check for requestId=%s failed: HTTP %d", id, response.code())
                return false
            }
        } catch (e: Exception) {
            // Reported rather than swallowed. A silent catch here is why the 11-Oct-2026 incident
            // left no trace on the device and had to be reconstructed from backend access logs -
            // and it is still one of the open candidates for that incident, because a throw partway
            // through applyEntityStatuses would abandon every entity after it while the caller just
            // sees "not resolved yet". Timber alone is not enough: nobody has logcat from a CHW's
            // device weeks later, so this needs to reach analytics to be visible at all.
            analyticsRepository.logEvent(
                eventName = AnalyticsDefinedParams.GET_SYNC_STATUS_API_EXCEPTION,
                isCompleted = false,
                additionalParams = mapOf(
                    AnalyticsDefinedParams.SYNC_REQUEST_ID to id,
                    AnalyticsDefinedParams.SYNC_ERROR to (e.javaClass.simpleName + ": " + e.message.orEmpty()),
                ),
            )
            Timber.tag(OFFLINE_SYNC_TAG).w(e, "Status check threw for requestId=%s", id)
            return false
        }
    }

    /**
     * [postOfflineUnSyncedChanges] under a lock, so two callers (the workers, the manual sync, the
     * login screen) never build and send overlapping batches from the same unsynced rows.
     */
    suspend fun postOfflineUnSyncedChangesWithMutex(syncMode: String): List<String> {
        mutex.withLock {
            return postOfflineUnSyncedChanges(syncMode)
        }
    }

    /**
     * True while an upload is being built or sent.
     */
    fun isPostOfflineSyncAlreadyRunning() = mutex.isLocked

    /**
     * Clears the stored request id once [polledRequestId] has resolved, but only while that batch
     * still owns the preference - see [OfflineUtils.clearSyncRequestIdIfOwned] for why an
     * unconditional clear loses a newer batch's tracking.
     *
     * The clear and the event reporting a declined clear live together here because both workers
     * need the pair and had it inline, where the two copies could drift. A declined clear means a
     * newer batch now owns the preference - the overlap behind the 11-Oct-2026 incident - and
     * counting it answers "how often do two pollers collide in the field" from the device itself,
     * rather than by mining backend access logs for Status(old) -> Create(new) -> Status(old).
     */
    suspend fun clearPolledRequestId(polledRequestId: String) {
        if (OfflineUtils.clearSyncRequestIdIfOwned(polledRequestId)) {
            return
        }

        analyticsRepository.logEvent(
            eventName = AnalyticsDefinedParams.OFFLINE_SYNC_REQUEST_ID_SUPERSEDED,
            isCompleted = false,
            additionalParams = mapOf(AnalyticsDefinedParams.SYNC_REQUEST_ID to polledRequestId),
        )
    }

    /**
     * True if any last-sync watermark exists, including the deprecated combined
     * [SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED].
     */
    private fun hasCompletedServerSync(): Boolean {
        if (SecuredPreference.getString(SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED.name) != null) {
            return true
        }
        return entityLastSyncKeys.any { SecuredPreference.getString(it.name) != null }
    }

    /**
     * Removes every last-sync watermark, so [hasCompletedServerSync] turns false and the next
     * [getInsertOrUpdateLocalData] deletes all synced tables and downloads everything again.
     * Removing only [SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED] is not enough since the
     * per-entity keys were added: any of them still set keeps the sync incremental.
     */
    fun clearLastSyncWatermarks() {
        SecuredPreference.remove(SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED)
        entityLastSyncKeys.forEach { SecuredPreference.remove(it) }
    }

    /**
     * Last sync time to send for [key]. Uses that API's flag when set; otherwise
     * [SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED] so upgraded installations stay incremental.
     */
    private fun resolveEntityLastSyncTime(key: SecuredPreference.EnvironmentKey): String? =
        SecuredPreference.getString(key.name)
            ?: SecuredPreference.getString(SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED.name)

    /**
     * Writes each API's lastSyncTime and sets [SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED] to the min of the three
     * (format `yyyy-MM-dd'T'HH:mm:ssXXX`, e.g. `2026-08-19T03:34:25+00:00`).
     */
    private fun persistEntityLastSyncTimes(syncedEntities: SyncedEntityDownload) {
        putLastSyncTime(SecuredPreference.EnvironmentKey.HOUSEHOLDS_LAST_SYNCED, syncedEntities.householdsLastSynced)
        putLastSyncTime(SecuredPreference.EnvironmentKey.MEMBERS_LAST_SYNCED, syncedEntities.membersLastSynced)
        putLastSyncTime(SecuredPreference.EnvironmentKey.FOLLOW_UPS_LAST_SYNCED_V2, syncedEntities.followUpsLastSynced)
        putLastSyncTime(
            SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED,
            minLastSyncTime(
                syncedEntities.householdsLastSynced,
                syncedEntities.membersLastSynced,
                syncedEntities.followUpsLastSynced,
            ),
        )
    }

    /**
     * Persists [value] when the API returned a non-blank lastSyncTime.
     */
    private fun putLastSyncTime(
        key: SecuredPreference.EnvironmentKey,
        value: String?,
    ) {
        if (!value.isNullOrBlank()) {
            SecuredPreference.putString(key.name, value)
        }
    }
}

/**
 * Statuses of a row that hasn't reached the backend, which a resync would delete. [OfflineSyncStatus.Failed]
 * is not among them: the backend rejected those rows and nothing retries them.
 */
private val resyncBlockingStatuses = listOf(
    OfflineSyncStatus.Draft.name,
    OfflineSyncStatus.NotSynced.name,
    OfflineSyncStatus.InProgress.name,
    OfflineSyncStatus.NetworkError.name,
)

/** Preference keys that each of the three entity download APIs persists independently. */
private val entityLastSyncKeys = listOf(
    SecuredPreference.EnvironmentKey.HOUSEHOLDS_LAST_SYNCED,
    SecuredPreference.EnvironmentKey.MEMBERS_LAST_SYNCED,
    SecuredPreference.EnvironmentKey.FOLLOW_UPS_LAST_SYNCED_V2,
)

/**
 * Earliest lastSyncTime among [times] via lexicographic min.
 * Safe because the backend always uses the same padded ISO-8601 offset form, e.g. `2026-08-19T03:34:25+00:00`.
 */
private fun minLastSyncTime(vararg times: String?): String? = times.mapNotNull { it?.takeIf(String::isNotBlank) }.minOrNull()

/**
 * Most server/local pairs one "Assessment History Unmatched Local Row" event carries; the event's
 * count still reports all of them.
 */
private const val MAX_UNMATCHED_HISTORY_RECORDS = 10
