# Rebuild `PregnancyDetail` locally from `MemberAssessmentHistoryEntity`

## Context

`PregnancyDetail` used to be written from two places: local assessment saves in `AssessmentViewModel`, and the backend's `pregnancyInfos` sync channel via `PregnancyDetailDao.insertOrUpdateFromBE()`, which did a blind `REPLACE`-by-episode-id insert. A sync could wipe out local-only progress the app computed since the last sync — that was the bug this work fixes.

Per `docs/pregnancyinfo-local-rebuild-approach.md`, the fix treats `PregnancyDetail` (and, since the Child Visit split below, `ChildVisitDetail`) as **locally-owned materialized views** over `MemberAssessmentHistoryEntity`, rebuilt in one place whenever the history that feeds them changes. Every existing reader of `PregnancyDetail`/`ChildVisitDetail` (menu gating, worklist SQL, the UI screens, `HouseHoldSummaryViewModel`) keeps reading them unchanged — only the write side changed. `docs/pregnancy_detail_field_usage_analysis.md` had already trimmed the entity down to its actually-used fields (migration `MIGRATION_11_12`, DB version 12) and listed exactly which fields needed to reach the rebuilder via `MemberAssessmentObservations`.

Exploration of the pre-change code confirmed:
- `AssessmentViewModel` had 4 separate ad-hoc `PregnancyDetail` mutation paths (`savePregnancyDetails`, `saveAncPregnancyDetails`, `savePregnancyOutcomeDetails`, `getClinicalDateAndVisitCount`/`savePatientClinicalInformation`), and for PNC/Child Visit the `PregnancyDetail` write and the `MemberAssessmentHistoryEntity` write ran in two independent, un-joined coroutines (a latent race).
- `MemberAssessmentObservations`/`AssessmentObservationUtils.buildMemberAssessmentObservations()` was missing most of the fields the rebuilder needs (LMP, EDD, ageOfLastChild, illness/risk/gap fields, typeOfAbortion, dateOfDelivery) and had **no branch at all** for Child Visit.
- Every insert/update of `MemberAssessmentHistoryEntity`, from both local saves and sync, funnels through exactly two `RoomHelperImpl` methods (`insertMemberAssessmentHistory` — list and single-entity overloads) and one `updateMemberAssessmentHistory` — this is the one true chokepoint in the whole codebase, making it the ideal place to guarantee rebuild-completeness.
- `pregnancyEpisodeId` was previously only put into `observations` for the Pregnancy Outcome branch; it now needs to be in all 5 branches, and its *resolution* (new-episode vs. continue-existing-episode) had to move off of `PregnancyDetail` and onto `MemberAssessmentHistoryEntity` so the write path no longer depends on the thing being rebuilt.
- No DB schema changes were required for `PregnancyDetail`'s original shape or for `MemberAssessmentObservations` (it's a single JSON-serialized column via a `Converters` type, so adding fields to that Kotlin data class needs no migration). The Child Visit split below did require a schema change, folded into the still-unshipped `MIGRATION_11_12`.

## Design decisions

1. **Keep all episodes** — one `PregnancyDetail` row per `pregnancyEpisodeId` ever seen, and (since the Child Visit split) one `ChildVisitDetail` row per child's own `episodeId` ever seen (matches what `RoomHelperImpl.getMemberWithAssessmentHistory()`'s `memberPregnancyDetails` list already expects).
2. **Episode-id resolution** lives in a small helper in `AssessmentViewModel` that resolves the id to stamp into `observations` at save time —
   - PW Profile → always a new `UUID` (always starts a new episode, as before).
   - ANC / PNC → reuse the episode id from that member's most recent PW Profile/ANC/PNC/Pregnancy Outcome history row (query `MemberAssessmentHistoryEntity`, not `PregnancyDetail`) — no other check, matching the pre-change `saveAncPregnancyDetails()`/`getClinicalDateAndVisitCount()`, which always continued whatever the latest `PregnancyDetail` record was.
   - Pregnancy Outcome → **not** a plain "continue the latest episode" (caught in review — the original `savePregnancyOutcomeDetails()` had a deliberate, recently-added reuse-vs-new-episode check, UHIS-2182, that a first pass here had dropped). Reuses the member's current episode only if it (a) has no outcome already recorded (`dateOfDelivery`/`typeOfAbortion` both blank) and (b) the submitted delivery date plausibly belongs to it (checked against that episode's own LMP/EDD, falling back to `PregnancyCohortRules.isRelevantForRmnchMenus`'s "as of today" check when no date was submitted) — otherwise a fresh episode id is generated. This one check reads the already-rebuilt `PregnancyDetail` (not raw history), since the decision needs the *episode's* folded LMP/EDD/recorded-outcome state, which is exactly what the rebuild computes; by the time the next visit is saved, `PregnancyDetail` is already up to date (rebuilt synchronously after the previous history write), so this narrow read is safe and doesn't reintroduce the sync-clobbering bug this whole change is fixing.
   - Child Visit → its own independent single-episode-per-child id: reuse the child's own most recent Child Visit row's episode id if one exists, else generate new. (Same shape as the pre-change behavior, just resolved from history instead of from an existing `PregnancyDetail` row.)
3. **Rebuilder location and shape**: a pure-Kotlin `PregnancyDetailRebuilder` object in `db/local/`, with no Room/Android dependencies (unit-testable). It exposes two fully independent entry points rather than one combined function, since mother-side and child-side rebuilding have no reason to touch each other's table:
   - `rebuildMotherEpisodes(householdMemberLocalId, householdMemberId, history)` → `List<PregnancyDetail>`, folding only rows whose `serviceProvided` is in `MOTHER_SERVICE_TYPES` (PW Profile, ANC, PNC, Pregnancy Outcome).
   - `rebuildChildEpisodes(householdMemberLocalId, history)` → `List<ChildVisitDetail>`, folding only rows in `CHILD_SERVICE_TYPES` (= `{RMNCH.CHILD_MENU}`).
   - `RoomHelperImpl` queries the relevant history, calls the matching function, then upserts each result via the matching DAO (`PregnancyDetailDao`/`ChildVisitDetailDao`).
4. **Upsert-by-episode**: `PregnancyDetailDao`/`ChildVisitDetailDao` each have a method that looks up an existing row by its episode id, copies its `id` over if found, then persists — replacing the old blind `REPLACE`-by-autogen-id insert for this path.
5. **Trigger point, scoped per service type**: `RoomHelperImpl.insertMemberAssessmentHistory()` (both overloads) and `updateMemberAssessmentHistory()` — the sole chokepoint for every current and future write to `MemberAssessmentHistoryEntity` — route through a private `rebuildPregnancyAndChildDetailForHistory(historyList)`. It partitions the just-written rows by `serviceProvided` against `MOTHER_SERVICE_TYPES`/`CHILD_SERVICE_TYPES` and only invokes the rebuild(s) whose service type was actually present in that write, instead of always rebuilding both sides on every write. A Child Visit save has no reason to touch `PregnancyDetail`, and a PW Profile/ANC/PNC/Pregnancy Outcome save has no reason to touch `ChildVisitDetail`.
6. **Backend `pregnancyInfos`**: stopped applying it, then removed the sync channel outright once nothing local consumed it anymore — see the `OfflineSyncRepository` entry under "Files changed" below.

## Child Visit split out of `PregnancyDetail` into its own table

This was picked up in the same dev cycle, while `PregnancyDetail`'s DB version (12) was still unreleased/unshipped — so it was folded directly into `MIGRATION_11_12` rather than adding a new `MIGRATION_12_13`, matching the precedent already set by that migration (10 columns dropped "since none had shipped yet").

- New entity `ChildVisitDetail` (`householdMemberLocalId`, `episodeId` — deliberately *not* `pregnancyEpisodeId`, since it's not a pregnancy episode — `childVisitNo`, `childCongenitalDefect`, `startAt`, `endAt`) and `ChildVisitDetailDao` (upsert-by-`episodeId`, mirroring `PregnancyDetailDao`).
- `PregnancyDetail.childVisitNo`/`childCongenitalDefect` removed from the entity.
- `MIGRATION_11_12` extended: creates `ChildVisitDetail`, backfills it from any `PregnancyDetail` row where either dropped column was non-null, then drops both columns from `PregnancyDetail`. DB version stays 12 (schema for that version was amended pre-release, not migrated again).
- `RoomHelperImpl` gains `childVisitDetailDao`; `getPatientVisitCountByType`'s Child Visit branch and `deleteAllPregnancyDetails()` (now also clears `ChildVisitDetail`) route to it.
- **All three consumers flagged at design time did need to move**, confirming the blast-radius estimate:
  1. `AssessmentRMNCHFragment` — new `childVisitDetailLiveData` (mirrors `pregnancyDetailLiveData`), its own observer/`isInitialized` guard, `getChildVisitNumber()` and `manageChildFormBasedOnPregnancyDetail(details: ChildVisitDetail?)` repointed to it.
  2. `PregnancyDetailDao.getChildhoodVisitDetail()` removed; `ChildVisitDetailDao.getChildVisitDetail()` added and wired into `RoomHelperImpl.getPatientVisitCountByType` (still reaches `BioDataFragment` via the same `MemberClinicalEntity.visitCount` path, no fragment change needed there). `BioDataFragment` also now calls the new `viewModel.getChildVisitDetailInformation()` alongside its existing `getPregnancyDetailInformation()` fetch trigger.
  3. `OfflineSyncRepository.getPregnancyEpisodeId()` — the `CHILD_MENU` case now reads `roomHelper.getChildVisitDetailByPatientId(...)?.episodeId` instead of `PregnancyDetail`, so the outbound `AssessmentEncounter.pregnancyEpisodeId` wire field is unaffected by the split.
- `SpiceDatabaseMigrationTest`'s `migrate11To12_...` test renamed and extended to also assert the two columns are dropped and that `ChildVisitDetail` is correctly backfilled.

## Files changed

**`app/src/main/java/org/medtroniclabs/uhis/db/local/PregnancyDetailRebuilder.kt`** (new)
- `MOTHER_SERVICE_TYPES` (PW Profile, ANC, PNC, Pregnancy Outcome) and `CHILD_SERVICE_TYPES` (`{RMNCH.CHILD_MENU}`) constants.
- `rebuildMotherEpisodes(householdMemberLocalId, householdMemberId, history)`: filters history to `MOTHER_SERVICE_TYPES`, groups by `observations.pregnancyEpisodeId`, folds each group into a `PregnancyDetail` via `foldMotherEpisode` —
  - PW Profile row → LMP, EDD, gravida, parity, numberOfLivingChildren, ageOfLastChild. `parity`/`numberOfLivingChildren` prefer PW Profile's capture; when the episode has no PW Profile row (the woman was already pregnant at first registration), they fall back to the episode's first PNC visit's own capture instead of staying null.
  - Count of ANC/PNC rows in the episode → `ancVisitNo`/`pncVisitNo` (a count of matching rows, not the latest row's own stamped visit number — self-corrects against dedup/backdating, a stamped number doesn't).
  - Latest ANC row → `pregnantWomanExistingIllness`, `highRiskPregnantWoman`, `gapsInAnc`, `ancWeight`, `ancVisitDate` (sourced from the row's own `visitDate`).
  - Latest PNC row → `pncIllness`, `highRiskMother`, `gapsInPnc`.
  - Pregnancy Outcome row (if present) → `dateOfDelivery`, `complicationsDuringDelivery`, `typeOfAbortion`.
  - Always sets `householdMemberLocalId`/`householdMemberId`/`pregnancyEpisodeId`/`startAt`(earliest visit)/`endAt`(latest visit).
- `rebuildChildEpisodes(householdMemberLocalId, history)`: filters history to `CHILD_SERVICE_TYPES`, groups by `observations.pregnancyEpisodeId`, folds each group into a `ChildVisitDetail` via `foldChildEpisode` — count of rows → `childVisitNo`, latest row → `childCongenitalDefect`, plus `householdMemberLocalId`/`episodeId`/`startAt`/`endAt`.
- Rows without an `observations.pregnancyEpisodeId` are ignored by both functions.
- Covered by `PregnancyDetailRebuilderTest` (pure Kotlin unit tests): one-episode folding across PW Profile → ANC → outcome, parity/living-children preferring PW Profile over PNC, those fields falling back to the first PNC visit's own capture when no PW Profile is in the episode, multiple episodes kept as separate rows, Child Visit folding independent of mother episodes, rows without an episode id ignored, and empty history.

**`app/src/main/java/org/medtroniclabs/uhis/db/entity/MemberAssessmentObservations.kt`**
- Added fields: `lastMenstrualPeriod`, `estimatedDeliveryDate`, `ageOfLastChild`, `pregnantWomanExistingIllness`, `highRiskPregnantWoman`, `gapsInAnc`, `pncIllness`, `highRiskMother`, `gapsInPnc`, `dateOfDelivery`, `typeOfAbortion`, `childVisitNo`, `childCongenitalDefect`. (Reused existing `weight`/`numberOfLivingChildren`/`complicationsDuringDelivery`/`pregnancyEpisodeId` rather than duplicating.)

**`app/src/main/java/org/medtroniclabs/uhis/ui/assessment/utils/AssessmentObservationUtils.kt`**
- Populates the new fields in `buildPregnantWomenProfileObservations` (also now falls through to setting `pregnancyEpisodeId` even when the pregnancy-history section itself is blank, since PW Profile always anchors a new episode), `buildAncObservations`, `buildPncObservations`, `buildPregnancyOutcomeObservations` (previously missing them).
- Adds a `buildChildVisitObservations()` branch to `buildMemberAssessmentObservations()` (menu id `MenuConstants.CHILDHOOD_VISIT`) — previously fell through to `null`. Its `childVisitNo` (the form's own stamped visit number) and `ancVisitNumber`/`pncVisitNumber` on the mother-side builders are display-only, read by `MemberAssessmentHistoryAdapterUtil` for history summaries — `PregnancyDetailRebuilder` ignores these stamped numbers and derives `ancVisitNo`/`pncVisitNo`/`childVisitNo` on `PregnancyDetail`/`ChildVisitDetail` by counting matching rows instead (see the rebuilder bullet below).
- `pregnancyEpisodeId` is now set in every branch (previously only Pregnancy Outcome did), sourced from the resolved id passed in from `AssessmentViewModel`.

**`app/src/main/java/org/medtroniclabs/uhis/ui/assessment/viewmodel/AssessmentViewModel.kt`**
- Removed `savePregnancyDetails()`, `saveAncPregnancyDetails()`, `savePregnancyOutcomeDetails()`'s `PregnancyDetail` field mutations, `getClinicalDateAndVisitCount()`'s `PregnancyDetail` mutations, `savePatientClinicalInformation()`, `ensurePregnancyEpisodeIdAndTimestamps()`, and the `pregnancyEpisodeId` VM field.
- Kept the non-`PregnancyDetail` side effects that were bundled into those methods: baby `HouseholdMember` registration and `updateMemberDeceasedStatus()` in `savePregnancyOutcomeDetails()`; `updatePregnantStatus()` in the PNC branch of `getClinicalDateAndVisitCount()`.
- Added the episode-id resolution helper described in Design Decision 2, called before building `observations` for each of the 5 menu ids.
- No explicit call to a rebuild function is needed here — the rebuild happens inside `RoomHelperImpl.insertMemberAssessmentHistory()`/`updateMemberAssessmentHistory()`, which every one of these save paths already calls via `assessmentRepository.saveAssessmentHistory(...)`.

**`app/src/main/java/org/medtroniclabs/uhis/db/dao/PregnancyDetailDao.kt`**
- Removed `insertOrUpdateFromBE` (single + batch), `getHHMLocalID`, `getHHMLocalIdsByFhirIds` (dead once the BE-apply call sites were gone), and `getChildhoodVisitDetail()` (moved to `ChildVisitDetailDao`).
- Added `getByPregnancyEpisodeIds(episodeIds: List<String>): List<PregnancyDetail>` and a `@Transaction upsertAllByEpisodeId(details: List<PregnancyDetail>)`: one lookup query for the existing rows behind every episode id in the batch (so their `id`s can be preserved), then one batch insert (`insertPregnancyDetails`, `@Insert REPLACE` on a `List`) — batched regardless of how many episodes are being rebuilt at once, not a select-then-insert pair per episode.

**`app/src/main/java/org/medtroniclabs/uhis/db/dao/ChildVisitDetailDao.kt`** (new)
- Mirrors `PregnancyDetailDao`'s upsert shape: `getByEpisodeIds(episodeIds: List<String>)`, `saveAll(details: List<ChildVisitDetail>)`, `@Transaction upsertAllByEpisodeId(details: List<ChildVisitDetail>)`.

**`app/src/main/java/org/medtroniclabs/uhis/db/dao/MemberAssessmentHistoryDao.kt`**
- `getMemberAssessmentHistoryByMemberLocalIdAndTypes(memberLocalId, types)`: all rows for one member matching a given set of service types.
- `getMemberAssessmentHistoryByMemberLocalIdsAndTypes(memberLocalIds, types)`: the same, batched across a whole list of members in one query (`memberId IN (...)`) — this is what the batch rebuild below queries instead of looping per member.

**`app/src/main/java/org/medtroniclabs/uhis/db/dao/MemberDAO.kt`**
- `getMemberFhirIdsByLocalIds(hhmIds: List<Long>): Map<Long, String?>`: batch form of `getMemberFhirIdByLocalId`, one query for every id in the batch keyed by local id.

**`app/src/main/java/org/medtroniclabs/uhis/db/local/RoomHelper.kt` / `RoomHelperImpl.kt`**
- `rebuildPregnancyDetailForMembers(memberLocalIds: List<Long>)` is the real implementation; `rebuildPregnancyDetailForMember(memberLocalId)` is a one-element-list call to it. For the whole batch of `memberLocalIds` it does: one query for all their `MOTHER_SERVICE_TYPES` history (`getMemberAssessmentHistoryByMemberLocalIdsAndTypes`), one query for all their fhir ids (`getMemberFhirIdsByLocalIds`), groups the history rows by `memberId` in Kotlin and folds each member's group via `PregnancyDetailRebuilder.rebuildMotherEpisodes`, then one `PregnancyDetailDao.upsertAllByEpisodeId` call for every resulting row across every member. `rebuildChildVisitDetailForMembers`/`rebuildChildVisitDetailForMember` mirror this exactly for the child side.
- A private `rebuildPregnancyAndChildDetailForHistory(historyList)` partitions the just-written rows by `serviceProvided` against `MOTHER_SERVICE_TYPES`/`CHILD_SERVICE_TYPES` and calls only the rebuild(s) whose service type was actually present, then is called from `insertMemberAssessmentHistory(historyList)`, `insertMemberAssessmentHistory(assessmentHistory)`, and `updateMemberAssessmentHistory(...)` — the three call sites that write `MemberAssessmentHistoryEntity`.
- `getPatientVisitCountByType`'s Child Visit branch and `deleteAllPregnancyDetails()` route to `ChildVisitDetailDao` as described in the Child Visit split section above.

**Why batched, not per-member:** the initial/full sync download (`OfflineSyncRepository.saveRequestInitialDownload()`) calls `insertMemberAssessmentHistory(historyList)` once with the *entire* downloaded batch — potentially thousands of rows across hundreds/thousands of distinct members in one call. A per-member loop (one history query + one fhir-id query + one select-then-insert per episode, *for every distinct member*) turns that single sync into thousands of individual DB round trips on an encrypted (SQLCipher) database, which is what made a ~5,600-row sync visibly slow. Batching collapses that to a handful of queries total regardless of member count: one history query, one fhir-id query, one existing-row lookup, one insert — per rebuild call, not per member. The fold logic in `PregnancyDetailRebuilder` (`rebuildMotherEpisodes`/`rebuildChildEpisodes`) is unchanged; only how `RoomHelperImpl`/the DAOs feed it and persist its output changed. Left out of this pass, deliberately: wrapping the write + rebuild in one cross-DAO transaction (would need injecting `SpiceDataBase` into `RoomHelperImpl` to call `withTransaction`) — kept transactional behavior scoped to each DAO's own `@Transaction` methods instead, per-DAO batching already removes the N+1 cost without that.

**`app/src/main/java/org/medtroniclabs/uhis/repo/OfflineSyncRepository.kt`**
- Removed the two `roomHelper.insertUpdatePregnancyDetailFromBE(...)` call sites (initial/full sync path and single-member path) — stopped *applying* the payload.
- The `pregnancy-info` endpoint itself was then removed entirely (not just left unapplied), per a follow-up decision, since nothing local consumed it anymore — see below.
- `getPregnancyEpisodeId()`'s `CHILD_MENU` case reads `roomHelper.getChildVisitDetailByPatientId(...)?.episodeId` per the Child Visit split above.

**Removed the `pregnancy-info` sync channel outright**, and the analytics-diagnostic watermark that tracked it, since nothing local reads either back:
- `ApiService.fetchSyncedPregnancyInfo()` + its `@POST("/offline-service/offline-sync/pregnancy-info")` endpoint.
- `ApiHelper`/`ApiHelperImpl.fetchSyncedPregnancyInfo(...)`.
- `ResponseSyncedPregnancyInfo` data class and `pregnancyInfos` fields on `ResponseInitialDownload`/`ResponseMemberDetails`.
- The `pregnancyInfoDeferred` parallel call, `pregnancyInfoBody`, and `pregnancyInfoLastSynced` in `OfflineSyncRepository.getSyncedEntities()`/`SyncedEntityDownload`/`persistEntityLastSyncTimes()`/`entityLastSyncKeys` — the four-way parallel download is now three-way (households/members/follow-ups).
- `SecuredPreference.EnvironmentKey.PREGNANCY_INFO_LAST_SYNCED` (enum value + its two `clear()` backup/restore lines).
- `SecuredPreferenceLastSyncDateProvider.getPregnancyInfoLastSyncDate()` (the `app`-module implementation).
- The `:analytics` module's `LastSyncDateProvider.getPregnancyInfoLastSyncDate()` interface method, `UploadWorker`'s read of it, and the `AnalyticsDetail.pregnancyInfoLastSyncDate` field it populated — this changes the shape of the JSON payload `UploadWorker` uploads (one fewer field), a cross-module, wire-format change worth being aware of even though nothing local reads it back.
- Still needs the backend-side conversation noted below (the `pregnancy-info` endpoint itself still exists server-side; the app just stops calling it) — and separately, whoever owns the analytics/ops dashboard that displayed this watermark should know it will stop appearing in future uploads.

**One-time bootstrap for existing installs — deferred**
- Not implemented in this pass; revisit later. When picked up: a one-time WorkManager job (consistent with the existing `offlinesync` conventions — `ScheduledSyncWork`, `GetSyncStatusWorker`, enqueued via `Context` extension functions in `ContextExtension.kt` following the `triggerOneTimeWorker()`/`WORKER_UNIQUE_NAME*` pattern), enqueued once on next app start, guarded by a persisted flag (add it as its own key, not piggybacked on unrelated in-flight preference changes). The job would call `rebuildPregnancyDetailForMembers()`/`rebuildChildVisitDetailForMembers()` for every member with any pregnancy-related history locally.
- Until this ships, existing installs keep whatever `PregnancyDetail`/`ChildVisitDetail` rows they already have; those rows only get corrected once that member's pregnancy-related history is next touched (a new visit, or a sync that inserts/updates a relevant `MemberAssessmentHistoryEntity` row for them).

**No `SpiceDatabaseMigration.kt` changes beyond the Child Visit split above** — `PregnancyDetail`'s original shape and `MemberAssessmentObservations` (a JSON-serialized column) needed no migration for the rebuild itself; the only schema change in this whole effort was the `ChildVisitDetail` table creation/backfill folded into `MIGRATION_11_12`.

## Verification

- `./gradlew :app:compileDevDebugKotlin` after each major file group, then `./gradlew :app:assembleDevDebug`.
- `./gradlew :app:testDevDebugUnitTest --tests "org.medtroniclabs.uhis.*Pregnancy*"`, including `PregnancyDetailRebuilderTest` (pure Kotlin, covers multi-episode folding, PW-Profile-absent PNC-parity-fallback rule, Child Visit's independent episode, "sync between two visits doesn't change unrelated fields").
- Manual/instrumented check: ran a PW Profile → ANC → PNC flow locally, confirmed `PregnancyDetail` matches expected values (regression check against existing UI screens: `PregnancyDetailsRMNCHFragment`, `BioDataFragment`, `MemberDetailsFragment`).
- Ran `connectedAndroidTest` for `SpiceDatabaseMigrationTest` on a device (`SM-E156B`) to verify the `MIGRATION_11_12` extension (3/3 instrumented tests passed).
- `./gradlew ktlintCheck` before considering any file group done.
- Re-verified the acceptance criteria from the design doc: sync between two visits doesn't touch `PregnancyDetail`/`ChildVisitDetail` unless it brought a relevant new visit of the matching type; repeated rebuilds update the same row, not duplicates.
