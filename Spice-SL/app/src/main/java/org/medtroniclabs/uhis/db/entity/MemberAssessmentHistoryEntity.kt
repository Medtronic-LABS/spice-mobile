package org.medtroniclabs.uhis.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName
import org.medtroniclabs.uhis.db.entity.EntitiesName.MEMBER_ASSESSMENT_HISTORY_ENTITY

/**
 * Member assessment history entity to store history of assessments.
 *
 * Bulk upserts of this entity go through
 * [org.medtroniclabs.uhis.db.local.MemberAssessmentHistoryBulkInsertSql] instead of Room's
 * generated per-row `@Insert` adapter. That object hardcodes a `columnsSql` string, a
 * `COLUMN_COUNT`, and a positional `args.add(...)` sequence that must all stay in the same column
 * order as this entity, plus a `CHUNK_SIZE` sized so `CHUNK_SIZE * COLUMN_COUNT` stays under
 * SQLite's ~999 bound-parameter limit - adding, removing, reordering, or renaming a column here
 * must be mirrored in all three places there, or the chunked insert silently mis-binds columns or
 * breaks.
 */
@Entity(
    tableName = MEMBER_ASSESSMENT_HISTORY_ENTITY,
    indices = [
        // memberId-alone (idx_member_assessment_history_member_id), visitDate-alone
        // (idx_member_assessment_history_visit_date), and serviceProvided-alone
        // (idx_member_assessment_history_service_provided) were dropped in UHIS-2678: a codebase
        // audit found no query that could use them - every real memberId-only lookup is served by
        // the leftmost prefix of idx_mah_member_visit/idx_mah_member_service_visit below, and every
        // visitDate/serviceProvided filter wraps the column in LOWER(...)/date(datetime(...)),
        // which a plain B-tree index can't be seeked through anyway. Each dropped index is one
        // fewer B-tree write per row on every insert.
        Index(value = ["memberId", "visitDate"], name = INDEX_MAH_MEMBER_VISIT),
        Index(value = ["memberFhirId"], name = "idx_member_assessment_history_member_fhir_id"),
        Index(value = [MAH_COLUMN_PRACTITIONER_ID], name = INDEX_MAH_PRACTITIONER_ID),
        Index(value = ["memberId", "serviceProvided", "visitDate"], name = INDEX_MAH_MEMBER_SERVICE_VISIT),
        // Every sync (first and incremental) resolves incoming rows by encounterId - without this,
        // that lookup is a full scan of the whole local table, not just the incoming batch, so it
        // gets slower every month as a real user's history grows (UHIS-2676 investigation: masked
        // during testing by how large the local table happened to be on a given run).
        Index(value = ["encounterId"], name = "idx_member_assessment_history_encounter_id"),
    ],
)
data class MemberAssessmentHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    var id: Long = 0,
    @SerializedName("householdMemberId")
    val memberFhirId: String? = null,
    val memberId: Long? = null,
    val visitDate: String?,
    val serviceProvided: String?,
    val encounterId: String? = null,
    val customStatus: ArrayList<String>? = null,
    val latestVisit: Boolean,
    val referralStatus: String?,
    @ColumnInfo(name = MAH_COLUMN_REFERRAL_FACILITY_TYPE)
    val referralFacilityType: String? = null,
    val referralReason: String?,
    var nextFollowUpDate: String? = null,
    val serviceProvidedByName: String? = null,
    val serviceProvidedByRole: String? = null,
    val facilityName: String? = null,
    @ColumnInfo(MAH_COLUMN_PRACTITIONER_ID)
    var practitionerId: String? = null,
    val observations: MemberAssessmentObservations? = null,
    @ColumnInfo(name = MAH_COLUMN_SHASTHYA_SHEBIKA_ID)
    val shasthyaShebikaId: String? = null,
    /**
     * Local id of the [AssessmentEntity] this row was created for at submit time; NULL for every
     * row downloaded from the server. When the upload of that assessment is confirmed, its backend
     * id (the status response's `fhirId`, which is the history `encounterId`) is stamped onto this
     * row through this link, so the later history download matches it by `encounterId` instead of
     * the visitDate/serviceProvided fallback.
     *
     * Not indexed: it is only read once per confirmed assessment, and an index would add a B-tree
     * write to every downloaded row (see the UHIS-2678 notes on the indices above).
     */
    @ColumnInfo(name = MAH_COLUMN_LOCAL_ASSESSMENT_ID)
    val localAssessmentId: Long? = null,
)

const val MAH_COLUMN_PRACTITIONER_ID = "practitionerId"
const val MAH_COLUMN_REFERRAL_FACILITY_TYPE = "referralFacilityType"
const val MAH_COLUMN_SHASTHYA_SHEBIKA_ID = "shasthyaShebikaId"
const val MAH_COLUMN_LOCAL_ASSESSMENT_ID = "localAssessmentId"
const val INDEX_MAH_PRACTITIONER_ID = "idx_mah_practitioner_id"
const val INDEX_MAH_MEMBER_VISIT = "idx_mah_member_visit"
const val INDEX_MAH_MEMBER_SERVICE_VISIT = "idx_mah_member_service_visit"
