# PregnancyDetail — Field Usage Analysis

Source entity: `app/src/main/java/org/medtroniclabs/uhis/db/entity/PregnancyDetail.kt`

This documents, for every field in the `PregnancyDetail` Room entity, where it is written and where it is read in the app codebase. Table verified by direct grep/read of the source (not just filename matching).

| Field | Written (where) | Read (where) | Notes |
|---|---|---|---|
| `id`, `householdMemberLocalId` | Room autogen / FK on insert | All DAOs, joins everywhere | Structural PK/FK |
| `patientId` *(since removed — see below)* | `AssessmentViewModel` on create | `PregnancyDetailDao.getAncDetail/getPncDetail/getChildhoodVisitDetail` projections into `MemberClinicalEntity` | Only ever read into a DTO field (`MemberClinicalEntity.patientId`) that `BioDataFragment` never consumed — same "queried but not surfaced to UI" pattern as `noOfNeonates`/`isDeliveryAtHome` |
| `householdMemberId` | `AssessmentViewModel` on create | `PregnancyDetailDao` queries, `AssessmentDAO` joins | Carried identifier |
| `pregnancyEpisodeId` | `AssessmentViewModel.ensurePregnancyEpisodeIdAndTimestamps()` (UUID gen) | `MemberDetailsFragment`, `MemberAssessmentHistoryAdapterUtil`, `AssessmentObservationUtils`, `OfflineSyncRepository` | Groups all rows of one pregnancy episode |
| `tbContactTraceStatus` | **Never** | **Never** | **Confirmed dead** — declared only, no read/write anywhere |
| `startAt` / `endAt` | `ensurePregnancyEpisodeIdAndTimestamps()` | `ServiceFilterConditions`, `PregnancyCohortRules` (index/query only) | Episode lifetime bounds |
| `lastMenstrualPeriod` | `AssessmentViewModel` (registration) | `MemberDetailsFragment`, `BioDataFragment`, `PregnancyDetailsRMNCHFragment`, `AssessmentRMNCHFragment` (gestational age), `PregnancyCohortRules`, `MetaRepository`, `ServiceFilterConditions`/`MemberAssessmentHistoryDao` (SQL) | Actively used for GA calc & cohort gating |
| `estimatedDeliveryDate` | `AssessmentViewModel` (registration) | `MemberDetailsFragment`, `PregnancyDetailsRMNCHFragment`, `AssessmentPregnancyOutcomeFragment`/`SummaryFragment` (preterm calc), `PregnancyCohortRules`, `MetaRepository`, `ServiceFilterConditions` (SQL) | Actively used |
| `pregnancyTest` | `AssessmentViewModel` (registration) | **Never read back** | Write-only |
| `gravida` | `AssessmentViewModel` | `MemberAssessmentHistoryAdapterUtil` (display), `PregnancyDetailsRMNCHFragment` (display + gating parity display) | Display + gating |
| `parity` | `AssessmentViewModel` (registration + updated again on PNC) | `ANCAssessmentEvaluator.isHighRiskPregnancy` (multipara risk), `PregnancyDetailsRMNCHFragment`, `MemberAssessmentHistoryAdapterUtil` | Feeds referral logic |
| `numberOfLivingChildren` | `AssessmentViewModel` | `MemberDetailsFragment`, `MemberAssessmentHistoryAdapterUtil`, `PregnancyDetailsRMNCHFragment` (gates Age-of-Last-Child display) | Display + gating |
| `ageOfLastChild` | `AssessmentViewModel` (registration + PNC update) | `ANCAssessmentEvaluator.calculateBirthSpacing` (referral risk), `PregnancyDetailsRMNCHFragment` | Feeds referral logic |
| `ancVisitNo` | `AssessmentViewModel.savePNC/ANCDetails` (incremented) | `BioDataFragment`, `PregnancyDetailsRMNCHFragment`, `AssessmentRMNCHFragment` (visit gating for PNC autopopulation), `ANCAssessmentEvaluator` (ANC-gap check), `MemberAssessmentHistoryAdapterUtil` | Actively used |
| `previousPregnancyComplications` | `AssessmentViewModel` | **Never read back** (only via BE round-trip presumably) | Write-only in app |
| `pregnantWomanExistingIllness` | `AssessmentViewModel` | `AssessmentRMNCHFragment` (PNC autopopulate HTN/Eclampsia/DM/GDM flags, ANC prefill) | Actively used |
| `pregnantWomanOnTreatment` | `AssessmentViewModel` | **Never read back** | Write-only |
| `highRiskPregnantWoman` | `AssessmentViewModel` | `PregnancyDetailsRMNCHFragment` (display), `AssessmentRMNCHFragment` (mandatory-Hb gating for PNC), `ServiceFilterConditions` (SQL filter) | Actively used |
| `gapsInAnc` | `AssessmentViewModel` | `PregnancyDetailsRMNCHFragment` (display) | Display only |
| `ancWeight` | `AssessmentViewModel` | `ANCAssessmentEvaluator` (trimester weight-gain referral check) | Feeds referral logic |
| `ancVisitDate` | `AssessmentViewModel` | `ANCAssessmentEvaluator` (paired with `ancWeight` for weight-gain calc) | Feeds referral logic |
| `pncVisitNo` | `AssessmentViewModel` (incremented) | `AssessmentRMNCHFragment` (visit gating), `PregnancyDetailsRMNCHFragment`, `PregnancyDetailDao` query | Actively used |
| `pncIllness` | `AssessmentViewModel` | `AssessmentRMNCHFragment` — parsed as JSON to autopopulate/mark-mandatory DM/GDM/HTN/Eclampsia/anemia fields on subsequent PNC visits | Actively used |
| `highRiskMother` | `AssessmentViewModel` | `PregnancyDetailsRMNCHFragment` (display) | Display only |
| `gapsInPnc` | `AssessmentViewModel` | `PregnancyDetailsRMNCHFragment` (display) | Display only |
| `dateOfDelivery` | `AssessmentViewModel` (outcome submission) | `MemberDetailsFragment`, `PregnancyCohortRules` (postnatal/active-pregnancy gating), `AssessmentPregnancyOutcomeFragment`/`SummaryFragment` (preterm calc), `MemberDeceasedDialogFragment`, `MetaRepository`, `ServiceFilterConditions` (SQL) | Heavily used |
| `complicationsDuringDelivery` | `AssessmentViewModel` | `AssessmentRMNCHFragment` — checked for "Excessive bleeding" to force mandatory Hb on first PNC visit | Actively used |
| `typeOfAbortion` | `AssessmentViewModel` | `MemberDetailsFragment`, `PregnancyCohortRules` (closes episode), `AssessmentPregnancyOutcomeSummaryFragment`, `ServiceFilterConditions` (SQL) | Actively used |
| `noOfNeonates` | `AssessmentViewModel` | `PregnancyDetailDao` query only (fetched into `MemberClinicalEntity` but **not displayed** — `BioDataFragment.showPatientOtherInformation` only uses `visitCount`) | Queried but not surfaced to UI |
| `neonatePatientId` *(since removed — see below)* | **BE-populated only** (not set by app UI code) | `PregnancyDetailDao` (resolved to `neonateHouseholdMemberLocalId`), `AssessmentDAO` joins | BE consistently sends this as `null` — never carried a real value in practice |
| `isDeliveryAtHome` | `AssessmentViewModel` (derived from placeOfDelivery) | `PregnancyDetailDao` query only — fetched but not displayed | Queried but not surfaced to UI |
| `neonateHouseholdMemberLocalId` *(since removed — see below)* | `AssessmentViewModel` (when app creates baby's household-member record), `PregnancyDetailDao.insertOrUpdateFromBE` (resolved from BE's `neonatePatientId`) | `PregnancyDetailDao`/`AssessmentDAO` joins for neonate lookups | Depended entirely on `neonatePatientId`, which was always null from BE — the resolved local id was never populated either |
| `isNeonateDeathRecordedByPHU` | **Never set by app** (BE-only) | `PregnancyDetailDao` query only — fetched but not displayed anywhere (confirmed via `BioDataFragment`) | Queried but not surfaced to UI |
| `childVisitNo` | `AssessmentViewModel` (incremented) | `AssessmentRMNCHFragment` (visit gating), `PregnancyDetailDao` query | Actively used |
| `childCongenitalDefect` | `AssessmentViewModel` | `AssessmentRMNCHFragment` — disables/pre-fills the congenital-defect radio group on subsequent childhood visits | Actively used |

## Summary

- **Genuinely dead field:** `tbContactTraceStatus` — declared, never read or written anywhere in app code.
- **Write-only fields (no local read, likely BE reporting only):** `pregnancyTest`, `previousPregnancyComplications`, `pregnantWomanOnTreatment`.
- **Queried but not surfaced to UI:** `noOfNeonates`, `isDeliveryAtHome`, `isNeonateDeathRecordedByPHU` — pulled by `PregnancyDetailDao` into `MemberClinicalEntity`, but `BioDataFragment` only consumes `visitCount` from that result.
- **BE-populated fields:** `neonatePatientId`, `isNeonateDeathRecordedByPHU` — the app never sets these; they arrive via sync and are only read back.

## Sync architecture note

`PregnancyDetail` is itself the wire format for a dedicated pregnancy-info sync channel (`POST /offline-service/offline-sync/pregnancy-info`) — `ResponseInitialDownload`/`ResponseMemberDetails` deserialize directly into `List<PregnancyDetail>` via Gson, so every field above is exactly what's sent to and received from BE on that channel.

Separately, the raw per-question assessment answers (vitals, illness checklists, danger signs — everything referral logic touches) travel as a generic form-config-driven JSON blob (`assessmentDetails`) via `POST /offline-service/offline-sync/member-assessment-history`, not fixed DTOs. `AssessmentViewModel` extracts specific fields out of that blob per assessment type (ANC/PNC/Outcome/Childhood visit) and rolls them into `PregnancyDetail` for local reuse — that rollup is what syncs on the first channel.

## Fields removed from the entity (review)

The following 10 fields were removed from `PregnancyDetail.kt`:

| Removed field | Was it safe to remove? | Reasoning |
|---|---|---|
| `tbContactTraceStatus` | **Yes** | Confirmed dead in the original analysis — never read or written anywhere in app code. |
| `pregnancyTest` | **Yes** | Write-only (set at registration, never read back by any screen or referral logic). |
| `previousPregnancyComplications` | **Yes** | Write-only. The assignment line in `AssessmentViewModel.saveAncPregnancyDetails()` was also removed — only a stale comment ("Extract and save previousPregnancyComplications") remains at line ~515; no dangling reference to the removed field. |
| `pregnantWomanOnTreatment` | **Yes** | Write-only in the entity. The "on treatment" referral checks in `ANCAssessmentEvaluator` (`hasChronicIllnessNotOnTreatment`, `hasChronicIllnessWithTreatment`, `isIllnessOnTreatment`) operate on the **current form submission's `resultMap`**, not on this persisted field, so referral logic for the active visit is unaffected. |
| `noOfNeonates` | **Yes** | Was queried by `PregnancyDetailDao.getPncDetail()` into `MemberClinicalEntity` but never actually displayed (`BioDataFragment` only consumes `visitCount`). The `AssessmentViewModel` assignment (`pregnancyDetail.noOfNeonates = ...`) and the DAO's `SELECT` column were both already updated/commented out in tandem — consistent removal, no orphaned reference. |
| `isDeliveryAtHome` | **Yes**, same reasoning as `noOfNeonates` — queried but never displayed; assignment in `AssessmentViewModel` is commented out and the DAO query column was dropped to match. | |
| `isNeonateDeathRecordedByPHU` | **Yes** | Never set by app code (BE-only field); was only surfaced through the same unused `PregnancyDetailDao` query. Query column already dropped. |
| `patientId` | **Yes** | Only ever read back into `MemberClinicalEntity.patientId` via the three `PregnancyDetailDao` visit-count projections (`getAncDetail`/`getPncDetail`/`getChildhoodVisitDetail`); `BioDataFragment.showPatientOtherInformation` — the sole consumer of that DTO — only ever used `visitCount`, so the value was carried through three query paths and never displayed or branched on. All three `SELECT` projections and the `MemberClinicalEntity` field were removed in tandem — no dangling reference. |
| `neonatePatientId` | **Yes** | BE was observed to consistently send this as `null`, so the app-side resolution logic (`PregnancyDetailDao.insertOrUpdateFromBE`, both single-entity and batch variants) never had a real value to resolve. Removed along with the `getHHMLocalIDByPatientId`/`getHHMLocalIdsByPatientIds` lookup queries and the now-unused `HouseholdMemberPatientIdToLocalId` response class (deleted), and the `pd.neonatePatientId`/`neonatePatientReferenceId` columns/joins in `AssessmentDAO`'s two sync queries and `AssessmentDetails`/`AssessmentEncounter` DTOs. |
| `neonateHouseholdMemberLocalId` | **Yes** | Existed solely to carry the locally-created first-baby household-member id, resolved either from the app's own baby registration (`AssessmentViewModel.savePregnancyOutcomeDetails`) or from BE's `neonatePatientId` (always null, see above) — so the BE-sync path never populated it, and the locally-set value was only ever read back through the same dead `neonatePatientId`-driven query paths. The `firstBabyMemberId` tracking variable in `AssessmentViewModel` (which existed only to feed this field) was removed along with it; baby household-member registration itself is unaffected. |

**Verdict: nothing was mistakenly removed.** All 10 fields match exactly the set flagged as dead/write-only/queried-but-unused (or, for the neonate fields, confirmed always-null from BE) in the original analysis above, and the call sites that referenced them (`AssessmentViewModel`, `PregnancyDetailDao`, `AssessmentDAO`, `MemberClinicalEntity`, `AssessmentDetails`, `AssessmentEncounter`) were updated consistently — no compile-time dangling references found; confirmed by a successful `compileDevDebugKotlin` and `compileDevDebugAndroidTestKotlin`.

### Loose ends found during this pass (not related to correctness of the removal, but worth cleaning up)

- **Stale KDoc:** `PregnancyDetail.kt`'s class-level doc comment still documents `@param pregnancyTest : Test result stored from pregnant women registration` even though the field no longer exists.

### Migration

All rounds of column removal are covered by a single `MIGRATION_11_12` in `SpiceDatabaseMigration.kt` (DB version bumped 11 → 12), since none had shipped yet — it drops all 10 columns (`tbContactTraceStatus`, `pregnancyTest`, `previousPregnancyComplications`, `pregnantWomanOnTreatment`, `noOfNeonates`, `isDeliveryAtHome`, `isNeonateDeathRecordedByPHU`, `patientId`, `neonatePatientId`, `neonateHouseholdMemberLocalId`) from the `PregnancyDetail` table. Covered by `SpiceDatabaseMigrationTest.migrate11To12_dropsUnusedPregnancyDetailColumns`, which seeds a v11 row with all columns populated, runs the migration, asserts the 10 dropped columns are gone, and asserts the surviving columns (`householdMemberId`, `pregnancyEpisodeId`, `gravida`, `dateOfDelivery`) still hold their values. Confirmed via `compileDevDebugAndroidTestKotlin`; re-run `connectedDevDebugAndroidTest` to verify on-device before merging.

## PregnancyDetail fields not yet in MemberAssessmentObservations, by assessment type

`MemberAssessmentObservations` (`db/entity/MemberAssessmentObservations.kt`) is built per assessment by `AssessmentObservationUtils.buildMemberAssessmentObservations()` and stored on each assessment-history row. Some `PregnancyDetail` fields already have a counterpart there (PW Profile's `gravida`/`parity`; ANC's `ancVisitNo`/`ancWeight` via `ancVisitNumber`/`weight`; PNC's `pncVisitNo` via `pncVisitNumber`; Pregnancy Outcome's `complicationsDuringDelivery` and `pregnancyEpisodeId`). The table below lists the remaining `PregnancyDetail` fields for each assessment type — the risk/illness/gap data that is not currently surfaced in `MemberAssessmentObservations`:

| Assessment type | PregnancyDetail field to include in observations |
|---|---|
| PW Profile | `lastMenstrualPeriod`, `estimatedDeliveryDate`, `ageOfLastChild` |
| ANC | `pregnantWomanExistingIllness`, `highRiskPregnantWoman`, `gapsInAnc` |
| PNC | `pncIllness`, `highRiskMother`, `gapsInPnc` |
| Pregnancy Outcome | `typeOfAbortion`, `dateOfDelivery` |
| Childhood Visit | `visitNo`, `childCongenitalDefect` |

Note: Childhood Visit assessments have no branch at all in `buildMemberAssessmentObservations()` today — no observations are captured for that menu currently.
