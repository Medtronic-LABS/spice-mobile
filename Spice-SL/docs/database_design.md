# UHIS Local Database Design

Design reference for `SpiceDataBase` (`app/src/main/java/org/medtroniclabs/uhis/db/`)
— the app's offline-first, SQLCipher-encrypted Room database. Reflects the
schema as of **version 15** (34 active entities). See `SpiceDataBase.kt`'s
`@Database` annotation for the authoritative, current entity list; this doc
explains the *why* behind it.

## Architecture

- **Singleton**: `SpiceDataBase.getInstance(context)`, double-checked locking
  (`@Volatile` + `synchronized`).
- **Encryption**: SQLCipher (`net.zetetic.database.sqlcipher`) via
  `SupportOpenHelperFactory`, keyed by `BuildConfig.ROOM_DB_ENCRYPTION_KEY` —
  applied only when `!BuildConfig.DEBUG` (debug builds run unencrypted for
  easier local inspection).
- **Offline-first**: `HouseholdEntity`, `HouseholdMemberEntity` and
  `AssessmentEntity` extend `BaseEntity` (`fhirId`, `sync_status`,
  `created_by`, `updated_at`, `created_at`); these and `FollowUp` carry a
  `txnId` column, letting background sync (`offlinesync/`) track what's been
  pushed to the server and deduplicate retries.
- **Facade**: `RoomHelper`/`RoomHelperImpl` sit between the 12 DAOs and the
  repository layer as a single consumer-facing interface — repositories and
  ViewModels talk to `RoomHelper`, never to a DAO directly.
- **Type conversion**: a single `OfflineStatusTypeConverter` registered via
  `@TypeConverters` (see below).

## Entity catalog (34 active entities, by domain)

### Household & Member

| Entity | Table | Key fields |
|---|---|---|
| `HouseholdEntity` | `Household` | `household_no`, `name`, `village_id`, `sub_village_id`, `shasthya_shebika_id`, `no_of_people`, `monthly_income(_range)`, `formVersion` (server form version, separate from the record `version`). Indices: sub_village_id, village_id, shasthya_shebika_id, household_no, updated_at. |
| `HouseholdMemberEntity` | `HouseholdMember` | `name`, `phone_number`, `date_of_birth`, `gender`, `household_id`, `villageId`, `patient_id`, `guardian_hh_member_id/fhir_id`, `qr_code`, `formVersion` (server form version, separate from the record `version`). Indices: household_id, updated_at, unique fhir_id, guardian_hh_member_fhir_id, disability. |

Both extend `BaseEntity` for sync bookkeeping + `txnId`.

### Assessment & Clinical History

| Entity | Table | Key fields |
|---|---|---|
| `AssessmentEntity` | `Assessment` | `householdMemberLocalId`, FHIR ids (`memberId`/`householdId`/`patientId`), `assessmentType`, `assessmentDetails`, `referralStatus`, `shasthyaShebikaId`, captured server form `version` (the form itself is identified by `assessmentType`). Legacy records keep a NULL version. Indices: householdMemberLocalId, updated_at. |
| `SignsAndSymptomsEntity` | `SymptomEntity` | `symptom` (name), `type`, `displayValue`, `displayOrder`, `category`. **Note**: its table is named `SymptomEntity`, but the unrelated `SymptomEntity` class below uses the table `Symptom`. |
| `SymptomEntity` | `Symptom` | `symptom`, `type`, `cultureValue`, `displayOrder`. |
| `MemberAssessmentHistoryEntity` | `MemberAssessmentHistory` | `memberFhirId`, `memberId`, `visitDate`, `serviceProvided`, `encounterId`, `referralStatus/FacilityType`, `practitionerId`, `observations`, `shasthyaShebikaId`, `localAssessmentId` (local `Assessment` id for rows created at submit; NULL for downloaded rows. Used to stamp the backend encounterId on the row once the upload is confirmed, UHIS-3705; not indexed). Indices: (memberId,visitDate), memberFhirId, practitionerId, (memberId,serviceProvided,visitDate), encounterId (added for sync performance, UHIS-2676). The standalone single-column `memberId`, `visitDate`, and `serviceProvided` indices were dropped in `MIGRATION_12_13` (UHIS-2678) as unused — every real lookup is already served by the leftmost prefix of the two composite indices, or filters through a column-wrapping expression a plain B-tree index can't seek through anyway. |
| `DiagnosisEntity` | `diagnosis` | `diagnosis` (name), `type`, `gender`, `cultureValue`, `displayOrder`. |
| `MentalHealthEntity` | `MentalHealthEntity` | `formInput`, keyed by `formType`. **Currently has zero DAO usage** (flagged in a dead-code audit); kept registered only because `FormGenerator.kt` still casts to it as a plain Kotlin type, independent of Room. |

### Pregnancy & Child Health

| Entity | Table | Key fields |
|---|---|---|
| `PregnancyDetail` | `PregnancyDetail` | `householdMemberLocalId`, `pregnancyEpisodeId` (unique), ANC/PNC visit fields, delivery/outcome fields, `startAt`/`endAt`. A **locally-owned materialized view** — rebuilt from `MemberAssessmentHistoryEntity` rows (`RoomHelper.rebuildPregnancyDetailForMember(s)`), not written directly by callers. |
| `ChildVisitDetail` | `ChildVisitDetail` | `householdMemberLocalId`, `episodeId` (unique), `childVisitNo`, `childCongenitalDefect`, `startAt`/`endAt`. Split out of `PregnancyDetail` in migration 11→12 — a child visit has no pregnancy-episode semantics of its own. Same materialized-view treatment via `rebuildChildVisitDetailForMember(s)`. |

### Reference / Metadata (server-synced lookup data)

| Entity | Table | Purpose |
|---|---|---|
| `MenuEntity` | `MenuEntity` | Menu/role configuration. |
| `UserProfileEntity` | `UserProfileEntity` | Single opaque `profileData` JSON blob for the logged-in user. |
| `VillageEntity` | `VillageEntity` | `chiefdomId`, `districtId`, `healthFacilityId`, `isUserVillage`. |
| `HealthFacilityEntity` | `HealthFacilityEntity` | `tenantId`, `districtId`, `chiefdomId`, `type`, `isUserSite`, `linkedVillageIds`. |
| `ClinicalWorkflowEntity` | `ClinicalWorkflowEntity` | `moduleType`, `workflowName`, `countryId`, `manifest`, `manifestVersion`. |
| `FormEntity` | `FormEntity` | Current form cache: `formInput`, `formType`, `workflowName`, `clinicalWorkflowId`, `version`. |
| `ClinicalWorkflowConditionEntity` | `ClinicalWorkflowConditionEntity` | Gender/age eligibility conditions tied to a `clinicalWorkflowId`. |
| `CulturesEntity` | `CulturesEntity` | Locale/culture list (`name`, `code`). |
| `ChiefDomEntity` | `ChiefDomEntity` | `districtId`. |
| `DistrictEntity` | `DistrictEntity` | `divisionId`, `countryId`. |
| `DivisionEntity` | `DivisionEntity` | `countryId`. Added in migration 8→9. |
| `RiskFactorEntity` | `RiskFactorEntity` | `nonLabEntity` (JSON CVD risk data), `uploadStatus`. |
| `UnitMetricEntity` | `unit_metric_entity` | Lab-unit metadata (`unit`, `displayOrder`, `isDefault`). |
| `DosageFrequency` | `dosage_frequency_entity` | Medication dosage-frequency options. |
| `ShortageReasonEntity` | `shortageReason` | NCD medication shortage reasons. |
| `LinkedVillageEntity` | `LinkedVillageEntity` | Village-to-tenant linkage for multi-tenant scoping. |
| `SubVillageEntity` | `SubVillageEntity` | Indexed `villageId` reference. |
| `ShasthyaShebikaEntity` | `ShasthyaShebikaEntity` | Community health worker (SS) record; `ssId` indexed. |
| `ShasthyaShebikaLinkedVillageEntity` | `ShasthyaShebikaLinkedVillageEntity` | Many-to-many join: composite PK (`shasthyaShebikaId`, `subVillageId`), both indexed. |
| `ShasthyaKormiEntity` | `ShasthyaKormiEntity` | Community worker (SK) record. |
| `ShasthyaKormiLinkedVillageEntity` | `ShasthyaKormiLinkedVillageEntity` | Many-to-many join: composite PK (`shasthyaKormiId`, `villageId`), both indexed. |

`CulturesEntity`, `UnitMetricEntity`, `DosageFrequency`, and
`ShortageReasonEntity` were moved into `db/entity/` from
`org.medtroniclabs.uhis.data` in a recent package-convention cleanup — no
schema change, same tables.

### Follow-up & Sync

| Entity | Table | Key fields |
|---|---|---|
| `FollowUp` | `FollowUp` | PK `referenceId` (autogen). `memberId`, `encounterId`, `type`, `nextVisitDate`, `referredSiteId`, `referralFacilityType`, attempt counters, `txnId`. |
| `FollowUpCall` | `FollowUpCall` | `followUpId`, `callDate`, `duration`, `status`, `callType`, `calledByUserId/Role`. |

### Consent

| Entity | Table | Key fields |
|---|---|---|
| `ConsentForm` | `ConsentForm` | `type`, `content`. |

### Shared base

`BaseEntity` (not itself a registered `@Database` entity) is a field mixin
extended by `HouseholdEntity`, `HouseholdMemberEntity`, and `AssessmentEntity`,
contributing `fhirId`, `sync_status`, `created_by`, `updated_at`, `created_at`.

## Table name constants (`EntitiesName.kt`)

Every entity's `@Entity(tableName = ...)` references a constant on
`EntitiesName` rather than a repeated string literal, so DAOs, migrations,
and tests share one source of truth per table name. When adding a new
entity, add its table name there and reference it from the entity's
`@Entity` annotation rather than hardcoding the string.

A few things worth knowing when reading or extending it:

- **Historical entries kept for migration tests, not live entities.**
  `COMMUNITY_PROFILE`, `RX_BUDDY_DETAILS`, and `RX_BUDDY_FOLLOW_UP_ENTITY`
  back tables dropped in `MIGRATION_12_13` — their entity classes and DAOs
  are gone, but `SpiceDatabaseMigrationTest` still needs the exact table
  names to exercise older schema versions (e.g. `migrate9To10`) where those
  tables existed. Don't remove these without checking that test first.
- **Documented table-name collisions.** `DIAGNOSIS_ENTITY` (`"diagnosis"`,
  lowercase) is intentionally distinct from the capitalized `"DiagnosisEntity"`
  table that used to back the now-removed `DiseaseCategoryItems` entity.
  `SIGNS_AND_SYMPTOMS_ENTITY` (`"SymptomEntity"`) and `SYMPTOM_ENTITY`
  (`"Symptom"`) are two different tables despite the near-identical class
  names — don't assume they're the same table from the name alone.
- **New constants are appended, not alphabetized in.** The file grew
  incrementally and existing entries are left in place rather than
  reordered, so a diff only ever shows additions/removals, not churn.

## DAO catalog

`db/dao/` holds 12 `@Dao` interfaces (each exposed as an abstract method on
`SpiceDataBase`) plus 4 plain helper files.

| DAO | Primary entities | Responsibility |
|---|---|---|
| `HouseholdDAO` | `HouseholdEntity`, `HouseholdMemberEntity`, `AssessmentEntity`, `MemberAssessmentHistoryEntity` | Household CRUD; list/search/sort queries joining member + assessment-history for "last activity." |
| `MemberDAO` | `HouseholdEntity`, `HouseholdMemberEntity`, `MemberAssessmentHistoryEntity` | Member CRUD; service-member list/count queries (delegates SQL building to the helper objects below); FHIR-sync reconciliation. |
| `AssessmentDAO` | `AssessmentEntity`, `SignsAndSymptomsEntity` | Assessment CRUD, symptom lookups, sync-status bookkeeping. |
| `MetaDataDAO` | ~20 reference/lookup entities (geography, workforce, clinical config — see table above) | Catch-all CRUD for server-synced metadata. The largest/broadest DAO by entity count. |
| `FollowUpDao` | `FollowUp` | Follow-up list/search/sort (joins Household/SubVillage/Village), sync reconciliation. |
| `FollowUpCallsDao` | `FollowUpCall` | Call-log CRUD per follow-up. |
| `PregnancyDetailDao` | `PregnancyDetail` | Episode-keyed upsert (`upsertAllByEpisodeId`), ANC/PNC visit-count lookups. |
| `ChildVisitDetailDao` | `ChildVisitDetail` | Same upsert pattern as `PregnancyDetailDao`, for child visits. |
| `ConsentFormDao` | `ConsentForm` | Insert/delete/get-by-type. |
| `RiskFactorDAO` | `RiskFactorEntity` | Insert/get/delete of CVD risk data. |
| `ShortageReasonDao` | `ShortageReasonEntity` | Get/delete/save for NCD shortage reasons. |
| `MemberAssessmentHistoryDao` | `MemberAssessmentHistoryEntity` | Largest single-entity DAO — encounter dedup, dashboard counts, per-member/per-service history queries that feed the Pregnancy/ChildVisit materialized-view rebuild. |

**Non-DAO helpers in the same package** (query-building utilities, not
`@Dao` interfaces):

- `HouseholdSortOrder.kt` — sort-order enum for `HouseholdDAO.getHouseholdsWithLastActivity`.
- `ServiceMemberQueryBuilder.kt` — builds the raw SQL for `MemberDAO.getServiceMembers`.
- `ServiceFilterConditions.kt` — shared SQL condition fragments used by both query builders.
- `ServiceMemberCountQueryBuilder.kt` — builds the combined count query mirroring the list query's cohort rules.

## Type converters

`OfflineStatusTypeConverter` (registered via `@TypeConverters` on
`SpiceDataBase`):

- `OfflineSyncStatus` ↔ `String` (enum name)
- `ReferralStatus` ↔ `String` (enum name)
- `ArrayList<String>` ↔ JSON `String` (plus a nullable-items variant)
- `ArrayList<DiseaseConditionItems>` ↔ JSON `String`
- `FollowUpCallStatus` ↔ `String` (enum name)
- `ArrayList<Long>` ↔ JSON `String`
- `MemberAssessmentObservations` ↔ JSON `String`

## Migration history

| Version | Mechanism | What changed |
|---|---|---|
| 1 → 2 | `AutoMigration` | Room-generated; no custom logic needed. |
| 2 → 3 | `AutoMigration` | Same. |
| 3 → 4 | `MIGRATION_3_4` | No schema change — clears the `SERVER_LAST_SYNCED` pref to force a full resync after a created-at/updated-at timestamp fix. |
| 4 → 5 | `AutoMigration` | Room-generated. |
| 5 → 6 | `MIGRATION_5_6` | Largest early migration: `FollowUpCall` column overhaul; adds practitioner/referral/observation columns + 3 indices to `MemberAssessmentHistoryEntity`; adds referral-facility-type to `FollowUp`; `created_by_role_name` to `HouseholdMember`; `monthly_income_range` to `Household`; an index to `PregnancyDetail`. Clears the last-synced pref again. |
| 6 → 7 | `AutoMigration` | Room-generated. |
| 7 → 8 | `MIGRATION_7_8` | Consolidates `FollowUpCall`'s reject-reason columns into `reason`/`otherReason`; adds `type`/`linkedVillageIds` to `HealthFacilityEntity`. |
| 8 → 9 | `MIGRATION_8_9` | Adds `divisionId` to `DistrictEntity`; creates `DivisionEntity`. |
| 9 → 10 | `MIGRATION_9_10` | Adds `txnId` to all syncable tables and backfills existing rows with generated UUIDs, so sync retries can be deduplicated server-side. |
| 10 → 11 | `MIGRATION_10_11` | Drops the unused `patientId` column from `FollowUp`. |
| 11 → 12 | `MIGRATION_11_12` | Drops 10 unread columns from `PregnancyDetail`; splits childhood-visit fields into the new `ChildVisitDetail` table (with data backfill); adds `shasthyaShebikaId` to `MemberAssessmentHistoryEntity` and `AssessmentEntity`; adds a perf index on `encounterId` (UHIS-2676). |
| 12 → 13 | `MIGRATION_12_13` | Drops ~30 tables for entities found to have zero remaining DAO usage — legacy RxBuddy/NCD-follow-up/examination/screening/community-profile/dosage-duration features whose DAOs and repository call-sites had already been removed. Documents a deliberate table-name collision: the dropped `DiagnosisEntity` table (backing the removed `DiseaseCategoryItems` class) is distinct from the still-active `DiagnosisEntity` class's own table, `diagnosis`. Also drops 3 unused single-column indices on `MemberAssessmentHistoryEntity` (`memberId` alone, `visitDate` alone, `serviceProvided` alone) found by a codebase-wide query audit (UHIS-2678) — each was one extra B-tree write per row on insert for no query benefit. |
| 13 → 14 | `MIGRATION_13_14` | Adds `ancBmi` to `PregnancyDetail`. Existing rows start NULL and fill in on the member's next episode rebuild. |
| 14 → 15 | `MIGRATION_14_15` | Adds `localAssessmentId` to `MemberAssessmentHistoryEntity` (UHIS-3705), linking a row created at submit to its local assessment so the confirmed upload's encounterId can be stamped on it. Existing rows start NULL and keep relying on the visitDate/serviceProvided fallback match. Also adds `manifest` and `manifestVersion` to `ClinicalWorkflowEntity`, `version` to `FormEntity`, the captured form `version` to `Assessment`, and `formVersion` to `Household` and `HouseholdMember` (NULL for existing records). Existing assessments keep a NULL version; the next config pull fills the config columns. `FormEntity` remains the current form cache; no form-history table is created. Existing tables, indexes, IDs and clinical data are preserved without rebuilding tables. Also adds the index `idx_follow_up_call_follow_up_date` on `FollowUpCall` (`followUpId`, `callDate`). |

See `SpiceDatabaseMigration.kt` for the full SQL and `SpiceDatabaseMigrationTest.kt`
for instrumented coverage of migrations 9→10 through 14→15.
