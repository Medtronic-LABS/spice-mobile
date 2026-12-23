package org.medtroniclabs.uhis.db.local

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import org.medtroniclabs.uhis.db.entity.EntitiesName.HOUSEHOLD_MEMBER
import org.medtroniclabs.uhis.db.entity.HouseholdMemberEntity

/**
 * Same chunked multi-row `INSERT OR REPLACE ... VALUES (...), (...), ...` approach as
 * [MemberAssessmentHistoryBulkInsertSql], applied to [HouseholdMemberEntity] (UHIS-2678 follow-up:
 * "members sync" measured a 2054ms per-row `@Insert` adapter cost for 4642 rows, the same
 * mechanism already fixed for assessment history). No Gson-serialized columns on this entity, so
 * there's no separate serialize step - every column here is a plain scalar.
 *
 * Unlike [MemberAssessmentHistoryBulkInsertSql], this has no dedicated unit test:
 * [HouseholdMemberEntity] extends `BaseEntity`, whose `createdBy` property calls
 * `SecuredPreference.getUserId()` at construction time, which throws outside a real Android
 * context - the same constraint already documented in `TxnIdSerializationTest`. Correctness here
 * is verified via manual/device testing instead.
 */
object HouseholdMemberBulkInsertSql {
    /** 37 columns x 25 rows = 925 bound params, safely under SQLite's ~999 default limit. */
    const val CHUNK_SIZE = 25

    private const val COLUMN_COUNT = 37

    fun buildChunkedQueries(rows: List<HouseholdMemberEntity>): List<SupportSQLiteQuery> = rows.chunked(CHUNK_SIZE).map { chunk -> buildQuery(chunk) }

    /**
     * `id` binds `NULL` for a row with `id == 0L` (no existing local match, resolved by the caller
     * before this is called), matching Room's own `autoGenerate` primary-key handling - see
     * [MemberAssessmentHistoryBulkInsertSql.buildQuery]'s KDoc for why binding a literal `0` instead
     * would be real data loss (every such row would collide on the same primary key under
     * `OR REPLACE`). `fhir_id` also carries a unique index on this table, so a conflict there
     * triggers the same `OR REPLACE` semantics too - identical to what Room's own per-row adapter
     * already does, not a new risk this introduces.
     */
    private fun buildQuery(chunk: List<HouseholdMemberEntity>): SupportSQLiteQuery {
        val columnsSql = "id, name, phone_number, phone_number_category, date_of_birth, gender, " +
            "household_id, villageId, shasthya_shebika_id, shasthya_kormi_id, chiefdom_id, sub_village_id, " +
            "patient_id, isActive, version, formVersion, lastUpdated, motherReferenceId, deceasedReason, latitude, longitude, " +
            "id_type, national_id, is_house_hold_head, household_fhir_id, guardian_hh_member_id, " +
            "guardian_hh_member_fhir_id, marital_status, disability, qr_code, created_by_role_name, txnId, " +
            "fhir_id, sync_status, created_by, updated_at, created_at"
        val oneRowPlaceholders = "(${List(COLUMN_COUNT) { "?" }.joinToString(", ")})"
        val allRowsPlaceholders = List(chunk.size) { oneRowPlaceholders }.joinToString(", ")
        val sql = "INSERT OR REPLACE INTO $HOUSEHOLD_MEMBER ($columnsSql) VALUES $allRowsPlaceholders"

        val args = ArrayList<Any?>(chunk.size * COLUMN_COUNT)
        chunk.forEach { row ->
            args.add(if (row.id == 0L) null else row.id)
            args.add(row.name)
            args.add(row.phoneNumber)
            args.add(row.phoneNumberCategory)
            args.add(row.dateOfBirth)
            args.add(row.gender)
            args.add(row.householdId)
            args.add(row.villageId)
            args.add(row.shasthyaShebikaId)
            args.add(row.shasthyaKormiId)
            args.add(row.chiefdomId)
            args.add(row.subVillageId)
            args.add(row.patientId)
            args.add(if (row.isActive) 1L else 0L)
            args.add(row.version)
            args.add(row.formVersion)
            args.add(row.lastUpdated)
            args.add(row.motherReferenceId)
            args.add(row.deceasedReason)
            args.add(row.latitude)
            args.add(row.longitude)
            args.add(row.idType)
            args.add(row.nationalId)
            args.add(if (row.isHouseholdHead) 1L else 0L)
            args.add(row.householdFhirId)
            args.add(row.guardianId)
            args.add(row.guardianFhirId)
            args.add(row.maritalStatus)
            args.add(row.disability)
            args.add(row.qrCode)
            args.add(row.createdByRoleName)
            args.add(row.txnId)
            args.add(row.fhirId)
            args.add(row.sync_status.name)
            args.add(row.createdBy)
            args.add(row.updatedAt)
            args.add(row.createdAt)
        }
        return SimpleSQLiteQuery(sql, args.toArray())
    }
}
