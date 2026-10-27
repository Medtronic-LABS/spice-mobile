# Offline sync: confirmed fhirId stamps are never persisted

Status: **root cause established** from the backend access log — a concurrent
`GetSyncStatusWorker` polling a superseded `requestId` destroyed the live
batch's tracking, so its results were never collected. This is the defect
described in
[`offline_sync_stale_request_id_followup.md`](offline_sync_stale_request_id_followup.md),
now confirmed end to end with a complete trace. An earlier hypothesis
(`@RawQuery` for `UPDATE`) is retracted.

**Fix implemented** on `bugfix/UHIS-3095-prod-offline_sync-1475067-hous…`, ktlint
clean, **not yet compiled or reviewed**. See
[Proposed changes](#proposed-changes) for the design, noting that change 1 was
implemented with a *separate* unique-work lane rather than the shared
`WORKER_UNIQUE_NAME` proposed there — `ScheduledSyncWork` enqueues with `KEEP`,
so a poller in that lane would make WorkManager silently drop background sync.
Change 2 is withdrawn, and change 5 (duplicate repair) is not implemented and
remains gated on open questions.

Written from three upload batches and one status response captured off device
`72ef763c-6870-498f-af04-50ddd072ed7c` between 11-Oct-2026 and 19-Oct-2026,
spanning an upgrade from `uhis-1.8.0` (versionCode 43) to `uhis-1.9.0`
(versionCode 45).

Line references are against **`uhis-1.8.0`** unless stated; `uhis-1.9.0`
differences are called out in [Version comparison](#version-comparison).

## Summary

The backend accepted and persisted an entire sync batch, returned `Success`
with a real `fhirId` for all 21 entities, and the device recorded **none of
them**. Eight days later the same records were re-uploaded verbatim.

| # | Finding | Confidence |
|---|---|---|
| 1 | For batch `2b0d6711` on device `72ef763c…`, no stamp was applied — 19 observable, 0 persisted, 3 entity types | **Measured** |
| 1a | Cause: a concurrent poll of a **stale `requestId`** cleared the live batch's request id and pending record, so its results were never collected | **Confirmed by backend log** |
| 2 | ~~`@RawQuery` for `UPDATE` is the cause~~ | **Retracted** |
| 3 | Assessments have no second path to `Success`, so a missed stamp strands them permanently | **Verified in source** |
| 4 | An unstamped local member makes the download insert a duplicate row, inflating `no_of_people` and dirtying the household | **Measured** |
| 5 | The captured payloads are **not** raw device request bodies — some member fields are added downstream | **Verified in source** |
| 6 | `pregnancyEpisodeId` is re-resolved per send and can be lost between retries | **Measured** |

Findings 1, 3–6 stand on evidence.

> **Finding 2 is retracted.** It was reached by elimination and is contradicted
> by field behaviour: `@RawQuery updateFhirId` is identical on every device and
> unchanged since 1.8.0, so if it were broken, *every* device would strand its
> assessments and duplicate every locally created member. Deployed devices do
> not show that. The backend access log then supplied the actual cause — see
> [Root cause](#root-cause-batch-as-tracking-was-destroyed-by-a-stale-poll).
>
> Recorded rather than deleted because the reasoning that produced it was sound
> and the conclusion was still wrong: elimination across a closed set of code
> paths cannot see a cause that lies outside that set, and here the cause was
> concurrency between two workers, not the write itself.

---

## Evidence

### The batch and the status response match one-to-one

Batch `2b0d6711-ecc3-4d76-bcc2-ec538e61de16`, posted `2026-10-11T13:32:22.542Z`
from 1.8.0, contained exactly 21 syncable entities:

- Households `478`, `979`
- Members `1507`, `2944`, `2945`, `2946`, `2947`
- Assessments `56`–`69` (14)

The status response for that `requestId` returned `totalCount: 29`: those same
21, every one `status: "Success"` with a non-null `fhirId`, plus 8
`HouseholdMemberMap` / `MemberAssessmentFollowUpMap` entries carrying
`fhirId: null`, which `applyEntityStatuses` skips by design
(`OfflineSyncRepository.kt:873`). Nothing was omitted, nothing was `InProgress`,
nothing was `Failed`.

The envelope matches `SyncResponse` exactly — `status`, `message`, `entityList`,
`responseCode`, `totalCount` — so deserialization is not in question.

### None of the assigned fhirIds reached the device

Batch `83723f44-3671-4fcb-8e95-b737d2d16fc0`, posted `2026-10-19T07:33:32Z` from
1.9.0, re-sends **20 of those 21** entities with byte-identical `txnId`s:

| Entity | `fhirId` assigned 11-Oct | Device state 19-Oct |
|---|---|---|
| Household `979` | `900004428639` | no `id` → `fhir_id` still NULL |
| Member `2944` | `900004428680` | no `id` → NULL |
| Member `2945` | `900004428637` | no `id` → NULL |
| Member `2946` | `900004428638` | no `id` → NULL |
| Member `2947` | `900004428682` | no `id` → NULL |
| Assessments `56`–`69` | 14 distinct ids | all re-sent, none stamped |
| Member `1507` | `900001706300` | present — **already held before the batch** |
| Household `478` | `900001706301` | already held; see [Open questions](#open-questions) |

Every entity that did not already possess a `fhir_id` still has none eight days
later. The two that appear correct are no-ops: the server echoed the id they
already had. That is **19 stamps whose effect would have been observable, and
zero applied.**

Identical `txnId`s matter independently: `txnId` is regenerated on every create
and edit (`HouseholdMemberRepository.kt:248`), so unchanged ids prove the
records were never touched between the two sends. This is a verbatim replay, not
a re-upload triggered by local editing.

---

## The stamping path, and why it is not at fault

`applyEntityStatuses` → `updateFhirId` → `roomHelper.updateFhirId` →
`HouseholdDAO.updateFhirId`:

```kotlin
// OfflineSyncRepository.kt:873
OfflineSyncStatus.Success.name -> {
    if (entity.referenceId != null && (entity.type != null && entity.fhirId != null)) {
        updateFhirId(entity.type, entity.referenceId, entity.fhirId, OfflineSyncStatus.Success.name)
    }
}
```

```kotlin
// RoomHelperImpl.kt:322
when (tableName) {
    EntitiesName.HOUSEHOLD_MEMBER, EntitiesName.HOUSEHOLD -> {
        val query = "UPDATE $tableName SET fhir_id = ?, sync_status = CASE WHEN sync_status = 'InProgress' THEN ? WHEN sync_status = 'NetworkError' THEN ? ELSE sync_status END WHERE id = ?"
        householdDAO.updateFhirId(SimpleSQLiteQuery(query, arrayOf(fhirId, status, status, id)))
    }
    else -> { /* same plus updated_at */ }
}
```

```kotlin
// HouseholdDAO.kt:161
@RawQuery
suspend fun updateFhirId(query: SimpleSQLiteQuery): Long
```

### What was ruled out

Each of these was checked against the checked-out source and the exported
schema, and none of them explains the failure:

| Candidate | Why it is not the cause |
|---|---|
| Response not parsing | Envelope matches `SyncResponse` field-for-field |
| Wrong table name | `EntitiesName` gives `Household` / `HouseholdMember` / `Assessment`; all three `@Entity(tableName = …)` agree, and schema 12 confirms each has `fhir_id`, `sync_status`, `updated_at` |
| `sync_status` stored as an ordinal, so the `CASE` never matches | Stored as TEXT — `OfflineStatusTypeConverter.fromOfflineSyncStatus` returns `syncStatus.name` |
| `UNIQUE` index on `HouseholdMember.fhir_id` throwing | `doWork()` order is poll → post → poll → `delay` → `fetchSyncedData()` **last** (`ScheduledSyncWork.kt:37`), so the download had not yet inserted a colliding row when the `UPDATE` ran |
| String `referenceId` vs INTEGER `id` column | SQLite applies NUMERIC affinity to the TEXT operand; `id = '2947'` matches |
| A migration resetting state | `MIGRATION_12_13` drops unused tables and three indices only; it touches no `sync_status` and none of these three tables |

Elimination pointed at the `@RawQuery`-for-`UPDATE` construction, which Room
routes through `db.query()` rather than `execSQL` and which has **no test** in
`app/src/test` or `app/src/androidTest`. That inference has since been
**retracted** — see below.

---

## Root cause: batch A's tracking was destroyed by a stale poll

`@RawQuery updateFhirId` is identical for every device and unchanged since
1.8.0. If it did not work, every device would strand its assessments and
duplicate every locally created member. Deployed devices do not show that, so
`updateFhirId` works in the general case. The real question is why *this*
batch's results were never applied — and the backend access log answers it.

### The trace

Device `72ef763c…`, 2026-10-11, times in IST (= UTC+5:30, so `19:02` = `13:32`):

| Time | Call | `requestId` |
|---|---|---|
| 19:02:22.377 | status | `41339e96` |
| 19:02:22.567 | status | `41339e96` |
| 19:02:23.563 – 23.980 | fetch households / follow-ups / members | — |
| **19:02:25.781** | **create** (returns in **58 ms**) | **`2b0d6711`** |
| 19:02:25.839 | fetch member-assessment-history | — |
| **19:02:36.207** | **status** — the only poll batch A ever gets | **`2b0d6711`** |
| **19:02:43.416** | **status** — stale id, 17.6 s *after* batch A was created | **`41339e96`** |
| 19:02:50.832 – 52.104 | fetch follow-ups / members / households / MAH | — |

Two actors, two complete download cycles, and the superseded `41339e96` polled
*after* `2b0d6711` was created. This is exactly the `Status(old) → Create(new)
→ Status(old)` signature predicted in
[`offline_sync_stale_request_id_followup.md`](offline_sync_stale_request_id_followup.md),
now confirmed end to end.

`GetSyncStatusWorker` captures its ids from `inputData` when enqueued and never
re-reads the preference (`GetSyncStatusWorker.kt:37`), so it was still polling
`41339e96` long after the app had moved on.

### Why two pollers can exist at all

The two status calls at 19:02:22.377 and .567 are **190 ms apart** — far too
short for any retry in the code (`ScheduledSyncWork` waits 10 s between
attempts, `GetSyncStatusWorker` 45 s). They are two different actors, and
nothing in the app prevents that:

| Lane | Worker | Enqueued as | Two at once? |
|---|---|---|---|
| `spicePostWorker` | `ScheduledSyncWork` | `enqueueUniqueWork(…, KEEP)` (`ContextExtension.kt:179`) | No |
| *(anonymous)* | `GetSyncStatusWorker` | `workManager.enqueue(...)` (`OfflineSyncActivity.kt:209`) | **Yes, unlimited** |

`enqueueUniqueWork` dedupes only within its own name, and the
`GetSyncStatusWorker` path uses no name at all. Three consequences, all live:

1. **Unbounded instances.** Each pass through `OfflineSyncActivity` enqueues
   another worker, each with its own `inputData` snapshot of whatever
   `requestId` was current when it was built.
2. **Invisible to every guard.** `LandingActivity.goToOfflineSyncPage()`
   (`:538`) and `OfflineSyncActivity.isManualTriggerBlocked()` (`:111`) both
   watch `WORKER_UNIQUE_NAME`. A running `GetSyncStatusWorker` is not in that
   lane, so neither sees it and `ScheduledSyncWork` starts alongside it.
3. **Not cancellable.** `cancelAllWorker()` calls
   `cancelUniqueWork(WORKER_UNIQUE_NAME)` only (`ContextExtension.kt:101`), so
   it never stops a `GetSyncStatusWorker`.

The significance for this incident: **two pollers were already racing 3.2 s
before `2b0d6711` was created.** The batch was posted into an environment that
already held a stale `requestId` in a second actor, which is why it was
clobbered 17.6 s later. This is not a narrow interleaving — it is the normal
state whenever the sync screen has been used.

(A third lane, `triggerOneTimeWorker()` → `WORKER_UNIQUE_NAME_FOR_NCD`
(`ContextExtension.kt:84-96`), also enqueues `GetSyncStatusWorker` under a
*different* unique name, which would not exclude either of the above. It has no
callers and is dead code — noted so it is not reintroduced.)

### What that poll destroyed

On success, `GetSyncStatusWorker:56-57` removes whatever request id is
**currently stored** — not its own:

```kotlin
if (isAllEntitiesSynced) {
    SecuredPreference.remove(SecuredPreference.EnvironmentKey.OFFLINE_SYNC_REQUEST_ID.name)
```

At 19:02:43.416 that key held `2b0d6711`, saved at create time. And inside
`getSyncStatusForOffline("41339e96")`, `resolveInconclusiveSyncStatus` (`:847`)
reads a pending record stamped `2b0d6711`, mismatches on
`takeIf { it.requestId == requestId }`, returns `null`, falls through to
`applyEntityStatuses` → `true` → `clearPendingSyncBatch()`.

**After 19:02:43.416 the device had no memory of `2b0d6711` — neither the
request id nor the pending record.** Its 21 `Success` results, which the backend
did produce, could never be collected.

### What the empty-list branch actually means

**Confirmed against backend behaviour:** the create endpoint persists every
entity as `InProgress` *before* it responds. A status check for a batch that
reached the server therefore always returns a non-empty list, whatever stage it
has got to.

So an empty `entityList` means exactly one thing — **the create never landed** —
and no amount of waiting changes it. "Still resolving" and "never arrived" are
*not* ambiguous here.

This retires an earlier idea in this document, that the first poll might have
been too early and seen an empty list. It could not have been. It also means
deferring the empty-list handling across retries buys nothing and costs recovery
latency, so that change was reverted: the branch reverts immediately, as before.

### What is still unexplained

The poll at 19:02:36.207 returned `Success` results. `applyEntityStatuses`
stamps every `Success` entry it sees and returns `true`, after which
`ScheduledSyncWork` clears the request id and moves on.

On that sequence the 21 stamps should have persisted. **They did not** — every
entity without a prior `fhir_id` still has none. Nothing in the 1.8.0 path
reverses an applied stamp either: `resolveInconclusiveSyncStatus` only reverts
on an empty list *and* only when the pending record matches the polled id, which
at 19:02:43 it did not; and the download preserves an existing `sync_status` and
`fhir_id`.

The stale-id clear at 19:02:43.416 fully explains why batch A got **no second
chance** — from then on no run could look it up. It does not explain why the
first chance failed to take. That step is open, and the candidates are narrow
enough to be worth listing rather than guessing between:

1. The 29-entity response quoted here is a later retrieval of the backend's
   record, and what the device received at 19:02:36 was something else.
2. `applyEntityStatuses` began applying and then threw partway, with
   `getSyncStatusForOffline`'s silent `catch` hiding it — though no entity type
   in that response has a missing table or column, so there is no identified
   candidate for the throw.
3. The stamps were written and later undone by a path not yet identified.

Resolving this needs the response body as the *device* received it, which is why
the logging added in this change set matters more than any single fix in it.

This also explains the downstream cascade without any further mechanism: the 21
rows stay resendable, and the download at 19:02:50–52 inserts the backend's
copies of the five unstamped entities as **new** rows, which is what drove
household `478`'s head count to 4 at 19:02:51.838 (= `updated_at`
`1791725571838` in batch `34657a5d`) — inside that very download window.

---

## Why it looks different per entity type

One unapplied stamp produces three different symptoms, which is why this has
been hard to see:

- **Assessments** are never downloaded back — there is no `AssessmentEntity`
  write anywhere in the download path. `updateFhirId` is their *only* route out
  of `InProgress`, so they re-upload forever. This is the shape reported as
  `UHIS-3046-mobile-app-re-uploads`.
- **Members and households that already had a `fhir_id`** are masked: the
  download re-stamps them via `insertOrUpdateFromBE`
  (`MemberDAO.kt:172`, `HouseholdDAO.kt:44`), so the field looks correct even
  though the status path did nothing.
- **Locally created members** (`fhir_id` NULL) cannot be matched by the
  download, so the server's copy is inserted as a **new row**. The record now
  exists twice locally. This is Problem B in
  [`household_member_batch_dedupe_proposal.md`](household_member_batch_dedupe_proposal.md),
  reached here through the broken stamp rather than a lost batch.

### The cascade, observed end to end

Child `2947` (Sadia Jannad) is the worked example:

| Time | Event |
|---|---|
| `13:32:22.542` | Batch `2b0d6711` posted; `478`, `979`, 5 members, 14 assessments → `InProgress` |
| `~13:32:25` | Server finishes — household `478`'s `lastUpdated` is `2026-10-11T13:32:25` |
| `~13:32:32` | Status poll returns 21 × `Success`; **no stamp persists** |
| `~13:32:42` | `fetchSyncedData()` runs; child's server copy (`900004428682`) cannot match local row `2947` (`fhir_id` NULL) and is inserted as a 4th member row |
| `13:32:51.838` | `updateUndercountedHouseholds()` (`OfflineSyncRepository.kt:487`) sees 4 rows vs `no_of_people = 3` and runs `updateHeadCountIfUnderCounted` (`HouseholdDAO.kt:108`), which sets `no_of_people = 4`, `sync_status = NotSynced` (clobbering `InProgress`), `updated_at = now`, `txnId = TxnIds.new()` |
| **12-Oct** | Household `478` alone goes out as batch `34657a5d` with `noOfPeople: 4` and a fresh `txnId`. Members and assessments are still `InProgress` from batch A, so neither query picks them up — hence `householdMembers: []` and `assessments: []` |

So a single unpersisted stamp produces a duplicate person record, a head count
that is wrong by one, and a spurious household upload — and the inflated count
is pushed to the backend. The household really has 3 people.

Note the dirty write (`13:32:51.838`, 11-Oct) and the post that carried it
(12-Oct) are a day apart: `updateHeadCountIfUnderCounted` runs inside
`fetchSyncedData()`, which is the **last** step of a `ScheduledSyncWork` run
(`ScheduledSyncWork.kt:37`), so the resulting `NotSynced` row is not picked up
until the *next* run's `postLocalChanges()`.

**This matters for interpreting batch A.** Batch A's own status poll runs ~10 s
after its post, within the same run (`ScheduledSyncWork.kt:93`), so no *second
batch* had been created when it ran. What was in flight was a second **poller** —
`GetSyncStatusWorker`, already running 3.2 s before the create and still holding
`41339e96`. That is what cleared batch A's tracking at 19:02:43.416, and it needed
no competing batch to do it.

(For completeness: 1.8.0's `savePendingSyncBatch` wrote to
`PENDING_OFFLINE_SYNC_BATCH`, a single preference key, so a second post before
the first batch's poll resolved would destroy the first's tracking. That did not
happen here, and the whole mechanism was **removed in 1.9.0** by UHIS-2818
(`45c1d82c8`) — it is absent from `uhis-dev`. Noted only because
[`offline_sync_stale_request_id_followup.md`](offline_sync_stale_request_id_followup.md)
analyses the 1.8.0 behaviour; it is not a live defect.)

---

## Version comparison

Compared across `uhis-1.8.0`, `uhis-1.9.0` and `uhis-dev` (`31e921d52`).

### The failing write is unchanged in all three

| | 1.8.0 | 1.9.0 | `uhis-dev` |
|---|---|---|---|
| `@RawQuery updateFhirId` | `HouseholdDAO.kt:161` | `:187` | `:187` |
| raw `UPDATE $tableName` in `RoomHelperImpl` | 2 occurrences | 2 | 2 |
| `RoomHelperImpl.updateFhirId` body | — | **byte-identical to 1.8.0** | **byte-identical to 1.9.0** |
| `getSyncStatusForOffline` | — | — | **byte-identical to 1.9.0** |
| `SyncResponse` | — | unchanged | unchanged |
| `HouseHoldMember` DTO (incl. `createdByRoleName` mapping) | — | **byte-identical to 1.8.0** | present |

**This defect is live on current dev, not historical.** Nothing in the
stamping path has been touched since 1.8.0.

### What did change: the empty-`entityList` branch

| | 1.8.0 | 1.9.0 and `uhis-dev` |
|---|---|---|
| Handler | `resolveInconclusiveSyncStatus(requestId)` (`:847`) | `revertAllInProgressToNetworkError()` |
| Scope | Only the ids in that batch's `PendingOfflineSyncBatch` | **Every** `InProgress` row in the DB |
| If the pending record is missing | Returns `null`, falls through to `applyEntityStatuses(null)` → returns `true` → `clearPendingSyncBatch()`; rows stay `InProgress`, silently abandoned | n/a — mechanism removed |

UHIS-2818 (`45c1d82c8`) replaced the batch-scoped revert with the global one and
deleted `PendingOfflineSyncBatch` entirely. Neither branch applies to this
incident, since these responses are not empty. The residual concern on current
code is that the global revert sweeps unrelated in-flight batches.

DB version 12 → 13 between the tags; `MIGRATION_12_13` drops unused tables and
three indices only, touching none of `Household`, `HouseholdMember`,
`Assessment` or any `sync_status`.

---

## Secondary findings

### The captured payloads are not raw device request bodies

This matters for reading every payload quoted in this document: some member
fields are added somewhere between the device and the log, so their presence or
absence says nothing about what the device holds or sent.

The proof is internal to the payloads. `ProvenanceDto` is a **single class**
used for household, member and encounter provenance alike, with exactly four
fields (`userId`, `organizationId`, `modifiedDate`, `spiceUserId`). Yet within
one JSON document:

| Block | Fields |
|---|---|
| `households[0].provenance` | the 4 above |
| `assessments[].encounter.provenance` | the 4 above |
| `householdMembers[].provenance` | the 4 above **plus `spiceRole`** |

Gson emits the same shape for every instance of a type, so one class cannot
produce four fields in two places and five in a third. `spiceRole` is added
downstream. The same holds for `createdBySpiceUserId`, which appears only on
member objects and is declared by no version of `HouseHoldMember`; neither
identifier has a single occurrence anywhere in `app/src/main/java/`.

Consistent with this, `createdByRoleName` cannot be sent by the device either:
`HouseholdMemberEntity` declares `@ColumnInfo("created_by_role_name")`
(`:83`), but the upload DTO (`HouseHoldMember.kt:74`) carries no annotation, so
Room's field-name matching never binds the column through `SELECT hhm.*`. The
sibling DTO `HouseholdMemberWithTb.kt:49` *does* annotate it, which is what the
binding is supposed to look like. Identical in both tags, and neither tag's
upload query aliases the column.

**Not proposed as a change.** Adding the annotation would start sending a field
the device has never sent, into a path whose enrichment rules are not
understood — note that on 11-Oct members `2944`–`2947` were enriched despite
carrying no `fhir_id`, while on 19-Oct the same members were not. Worth asking
the owners of that log whether the column stores the raw inbound body or the
mapped request object; if it is genuinely the raw body, this section needs
revisiting.

### Encounter timestamps are rewritten on every send

```kotlin
// AssessmentEncounter.kt:16-17
val startTime: String = System.currentTimeMillis().convertToUtcDateTime(),
val endTime: String = System.currentTimeMillis().convertToUtcDateTime(),
```

Assessment `66` reports `startTime 2026-10-11T13:32:22.542Z` in the first batch
and `2026-10-19T07:33:32.135Z` in the second, with an unchanged `updatedAt`. A
visit conducted on 11-Oct is now claimed to have happened on 19-Oct. If the
backend treats the later arrival as an update, the wrong time wins.

### `pregnancyEpisodeId` can be lost between retries

Resolved per send from live state (`OfflineSyncRepository.kt:107`), not stored
on the assessment. Two records lost it between the batches:

| Assessment | 11-Oct | 19-Oct |
|---|---|---|
| `66` (CHILDHOOD_VISIT, member `2947`) | `7dd275f1-fdaf-4304-867c-5c698016fefc` | absent |
| `59` (PWPROFILE, member `2944`) | `2774e55f-4e69-485e-b9c5-7073096fc897` | absent |

Both will land unlinked from any pregnancy episode. Note `66`'s id never matched
the mother's `d47e1f88-…` even on 11-Oct — the orphan-episode pattern described
in `pregnancy_episode_orphan_rca_fix_proposal.md`.

### `updateFhirId` accepts types with no backing table

`tableName` comes straight from `entity.type`. The response carries
`HouseholdMemberMap` and `MemberAssessmentFollowUpMap`, neither of which is a
table. They are safe **only** because their `fhirId` is null and the guard skips
them. If the backend ever returns one with an id, the `UPDATE` throws
`no such table` and aborts the whole loop — and
`getSyncStatusForOffline`'s `catch (_: Exception) { return false }` (`:906`)
swallows it with no logging at all.

`FollowUp` is worse, and it is not a hypothetical: the device uploads follow-ups
in every batch and marks them `InProgress` via `changeFollowUpStatus`, so the
backend returns them in the status response. The table has **none** of the three
column names the raw statement assumed - the backend id lives in `id` (a Long),
the status column is `syncStatus` and the timestamp is `updatedAt` - so
`updateFhirId("FollowUp", …)` threw on every occurrence, aborting the rest of
that response's entities. Follow-ups could therefore never reach a terminal
state, exactly as assessments could not.

Addressed by the typed dispatch: `FollowUpDao.updateFollowUpSyncStatus` settles
only `syncStatus`, so there is no id to blank and no way to orphan that
follow-up's call history, which joins on `id`. Which column the incoming
`referenceId` names depends on the result — the backend seeds the status row's
`referenceId` from the device's local one and swaps in its own id only once the
create/update succeeds, so the query keys a `Success` on `FollowUp.id` and a
`Failed` on `FollowUp.referenceId` (confirmed against backend behaviour).

---

## Open questions

1. **Why did the first poll's results not persist?** The poll at 19:02:36.207
   returned `Success` results, and `applyEntityStatuses` stamps every `Success`
   entry it sees — yet nothing landed, and nothing in the 1.8.0 path reverses an
   applied stamp. Empty is ruled out: the backend persists entities as
   `InProgress` before the create responds, so an empty list could only mean the
   create never landed. Needs the response body as the *device* received it; the
   candidates are listed under
   [What is still unexplained](#what-is-still-unexplained).
   **This is the only question still bearing on the root cause.**
2. **How often does the two-actor overlap occur fleet-wide?** The race needs a
   `GetSyncStatusWorker` still polling while `ScheduledSyncWork` posts a new
   batch. Counting `Status(old) → Create(new) → Status(old)` sequences across
   devices in the access log sizes the blast radius, and is a log query rather
   than a code change.
3. **Why were the other 20 not re-posted on 12-Oct alongside `478`?** Consistent
   with the entities having stayed `InProgress`: `478` is distinguished by having
   been *separately* dirtied to `NotSynced` by `updateHeadCountIfUnderCounted` at
   19:02:51.838, which is the only thing that made it eligible. That leaves the
   other 20 stuck `InProgress` until something later freed them — and what freed
   them before 19-Oct is still unidentified. The complete list of `requestId`s
   this device posted between 11-Oct and 19-Oct would likely settle it alongside
   question 1.
4. ~~Household `478`'s absence from the 19-Oct batch.~~ **Resolved.** Dirtied by
   the undercount repair on 11-Oct, posted 12-Oct as `34657a5d`, and marked
   `InProgress` by that post. No stamp was ever attempted against it (the root
   cause above), so it stayed `InProgress`, and `getAllUnSyncedHouseHolds`
   matches only `NotSynced`/`NetworkError`. Its exclusion from 19-Oct is the
   expected behaviour of a stuck row, not a separate anomaly.
5. **How many duplicate member rows already exist on deployed devices?** Scope
   depends on question 2. Sizing this decides whether a repair migration is
   needed at all.
6. **Has the backend created duplicate person records?** Child `2947` kept her
   `txnId` across both sends so dedupe should hold, but member `1507`'s `txnId`
   changed (`552de8cc…` → `bb2a7f3b…`) after the download replaced her row and
   `ensureMemberTxnId` minted a new one. Each download/resend cycle erodes
   dedupe protection further.

---

## Proposed changes

Ordered by dependency. Changes 1 and 2 address the root cause; the rest are
hardening and cleanup.

### 1. A poller must only ever act on its own `requestId`

This is the fix. Two places let one actor's poll destroy another batch's
tracking:

```kotlin
// GetSyncStatusWorker.kt:56-57 - removes whatever is stored, not its own id
if (isAllEntitiesSynced) {
    SecuredPreference.remove(SecuredPreference.EnvironmentKey.OFFLINE_SYNC_REQUEST_ID.name)
```

```kotlin
// OfflineSyncRepository.kt:847 - a mismatched pending record falls through
// to applyEntityStatuses -> true -> clearPendingSyncBatch(), clearing the
// record belonging to the *current* batch
val pending = getPendingSyncBatch(requestId) ?: return null
```

Both must be conditional on the stored id matching the one being polled.
`GetSyncStatusWorker` should compare its `inputData` id against the preference
before removing it, and `clearPendingSyncBatch()` should take the `requestId`
it believes it is clearing and no-op on mismatch.

**Serialise the pollers as well.** Ownership checks stop the damage; they do not
stop two workers duplicating each other's work (this incident ran two full
`fetchSyncedData` cycles in 30 seconds). `GetSyncStatusWorker` should be
enqueued with `enqueueUniqueWork` under `WORKER_UNIQUE_NAME` — the same lane as
`ScheduledSyncWork` — so the existing `syncingHolder` / `isManualTriggerBlocked`
guards actually see it and `cancelAllWorker()` can stop it. Delete the dead
`triggerOneTimeWorker()` while there, so a third lane cannot be revived.

**This applies to current code.** `GetSyncStatusWorker:56-57` is unchanged on
`uhis-dev`. The 1.9.0 replacement for `resolveInconclusiveSyncStatus` is
`revertAllInProgressToNetworkError()`, which is *global* — so on current code a
stale poll returning an empty list reverts **every** `InProgress` row in the
database, not just one batch's. The race is the same; its blast radius is
larger.

### 2. ~~Treat an empty `entityList` as "not resolved yet"~~ — withdrawn

Proposed on the assumption that the create resolves asynchronously, so an early
poll could see an empty list for a batch that had in fact arrived. **The backend
persists every entity as `InProgress` before the create responds**, so that
state is unreachable: an empty list means the create never landed.

Deferring the teardown across retries would therefore wait on something that can
never appear, delaying recovery by 3 × 10 s in `ScheduledSyncWork` and up to
15 × 45 s ≈ 11 minutes in `GetSyncStatusWorker`. Implemented, then reverted. The
existing immediate revert is correct.

Kept here because the reasoning was plausible from the client side alone and
would otherwise be re-proposed: it is the backend's write ordering, not anything
visible in this codebase, that rules it out.

### 3. Replace the raw `UPDATE` with typed `@Query` methods

Not the cause — `updateFhirId` works in the general case — but worth doing as
hardening: it makes the no-such-table / no-such-column classes unrepresentable
(see secondary findings) and lets each method return the affected row count so a
silent no-op becomes detectable and loggable. Give each table its own DAO method
instead of interpolating `tableName` into a `@RawQuery`:

```kotlin
@Query(
    """
    UPDATE HouseholdMember
    SET fhir_id = :fhirId,
        sync_status = CASE
            WHEN sync_status IN ('InProgress', 'NetworkError') THEN :status
            ELSE sync_status
        END
    WHERE id = :id
    """,
)
suspend fun updateMemberFhirId(id: Long, fhirId: String?, status: String): Int
```

`id` becomes a `Long` at the boundary, removing the TEXT/INTEGER comparison
entirely. `applyEntityStatuses` dispatches on `entity.type` to the right method
and treats an unknown type as a logged no-op rather than a thrown statement.

### 4. Stop swallowing failures in the status path

`getSyncStatusForOffline`'s bare `catch (_: Exception) { return false }` (`:906`)
is why this incident left no trace on the device. Log the exception with the
`requestId`, log which `requestId` each poll is acting on, and emit an analytics
event when a stamp reports 0 rows affected. Had any of this existed, the
root cause would have been visible on the device instead of requiring a
backend access log.

### 5. Repair existing duplicates

Gated on open questions 2 and 5. The `created_at` reconciliation
already proposed in
[`household_member_batch_dedupe_proposal.md`](household_member_batch_dedupe_proposal.md)
(Part B) is the right instrument: match an incoming row against unstamped local
rows with the same device-generated `created_at` and adopt the local id rather
than inserting a second one.

---

## Testing

### For the root cause (change 1)

A concurrency defect, so it is testable without a device:

- **Stale-id ownership.** Store `requestId` B in `OFFLINE_SYNC_REQUEST_ID`, then
  run `GetSyncStatusWorker` with `requestId` A in its `inputData` and a terminal
  response for A. Assert `OFFLINE_SYNC_REQUEST_ID` still holds B afterwards.
  Against the pre-fix code this fails, and that failure *is* the incident.
- **No id, no clear.** Run `GetSyncStatusWorker` with an empty `inputData` array
  (the "nothing to post" path) while B is stored, and assert B survives.
- **Regression against the real trace.** Replay the 11-Oct sequence —
  `status(A)`, `create(B)`, `status(B)`, `status(A)` terminal — and assert B's
  tracking is still intact afterwards, so a later poll can still collect it.

### Secondary: confirm `updateFhirId` works

Written when `@RawQuery` was the lead hypothesis; now a cheap sanity check that
formally closes finding 2 rather than a decisive step.

It must be instrumented, not a JVM unit test: `BaseEntity.createdBy` calls
`SecuredPreference.getUserId()`, which throws outside an Android context — the
same constraint already noted on `HouseholdMemberBulkInsertSql` and
`TxnIdSerializationTest`.

1. Seed one `HouseholdMember`, one `Household` and one `Assessment` with
   `sync_status = InProgress` and `fhir_id = NULL`.
2. Call `roomHelper.updateFhirId("HouseholdMember", "<localId>", "900004428682", "Success")`
   and the `Household` / `Assessment` equivalents.
3. Assert `fhir_id` is set and `sync_status == Success` on all three.

The control is already in the same codebase: `AssessmentDAO.kt:57` and `:70`
perform equivalent writes through plain `@Query` and demonstrably work. Seed,
run both, compare. The expectation is now that **both** succeed.

In the same pass, help settle open question 3: call
`changeHouseholdMemberStatus(ids, "InProgress")` and
`changeAssessmentStatus(ids, "InProgress")` on seeded rows and assert the status
actually moved.

Then:

- **Regression:** feed `applyEntityStatuses` a `SyncEntityList` containing a type
  with no backing table (`HouseholdMemberMap`) carrying a non-null `fhirId`, and
  assert the remaining entities are still applied.
- **Duplicate repair:** seed an unstamped local member, run the download with a
  server copy carrying a real `fhirId`, assert one row survives with the local id
  retained and `fhir_id` stamped.
- **Device:** on a device with a known backlog, confirm after one sync cycle that
  `SELECT COUNT(*) FROM Assessment WHERE sync_status != 'Success'` falls to zero
  and the next batch is empty. That is the end-to-end proof that the re-upload
  loop is closed.

---

## Ticket summary

Condensed version of the above, for pasting into a ticket. Everything here is
expanded on earlier in this document.

> **Offline sync: a stale-`requestId` poll destroys a live batch's tracking, so its results are never collected**
>
> **What happens**
>
> The backend accepts and persists a sync batch and returns `Success` with a real `fhirId` for every entity. A second worker, still polling a *superseded* `requestId`, then clears the live batch's request id and pending record. The device can never collect that batch's results, and re-uploads the same records on later syncs.
>
> **Evidence**
>
> Device `72ef763c…`, batch `2b0d6711-ecc3-4d76-bcc2-ec538e61de16`, posted 2026-10-11 13:32:22 UTC from 1.8.0 (code 43).
>
> - The batch contained exactly 21 syncable entities: households `478`, `979`; members `1507`, `2944`, `2945`, `2946`, `2947`; assessments `56`–`69`.
> - The status response for that `requestId` returned all 21 as `Success` with a non-null `fhirId` (plus 8 `*Map` entries with null `fhirId`, skipped by design). Nothing omitted, nothing `InProgress`, nothing `Failed`. The envelope matches `SyncResponse` exactly, so parsing is not a factor.
> - Batch `83723f44-…`, posted 2026-10-19 from 1.9.0 (code 45), re-sends **20 of those 21** with byte-identical `txnId`s — proving no local edit occurred.
> - **Every entity that did not already hold a `fhir_id` still has none 8 days later.** 19 stamps whose effect would be observable; 0 applied. (`1507` and `478` are no-ops — the server echoed ids they already had.)
>
> **Root cause**
>
> Backend access log for this device, 2026-10-11 (IST):
>
> | Time | Call | `requestId` |
> |---|---|---|
> | 19:02:22.377 / .567 | status | `41339e96` |
> | **19:02:25.781** | **create** (returns in 58 ms) | **`2b0d6711`** |
> | **19:02:36.207** | **status** — the only poll batch A ever gets | **`2b0d6711`** |
> | **19:02:43.416** | **status** — stale id, 17.6 s *after* batch A was created | **`41339e96`** |
>
> `GetSyncStatusWorker` captures its ids from `inputData` when enqueued and never re-reads the preference (`:37`), so it was still polling `41339e96`. On success it runs `SecuredPreference.remove(OFFLINE_SYNC_REQUEST_ID)` (`:56-57`) — removing whatever is *currently stored*, which at 19:02:43 was `2b0d6711`. In the same call, `resolveInconclusiveSyncStatus` (`OfflineSyncRepository.kt:847`) reads a pending record stamped `2b0d6711`, mismatches, returns `null`, falls through and calls `clearPendingSyncBatch()`.
>
> **Why two pollers exist:** the status calls at 19:02:22.377 and .567 are 190 ms apart — too short for any retry in the code (10 s / 45 s). `ScheduledSyncWork` is enqueued uniquely as `spicePostWorker`, but `GetSyncStatusWorker` is enqueued with a plain `workManager.enqueue(...)` (`OfflineSyncActivity.kt:209`) under **no unique name**. So instances are unbounded, invisible to the `WORKER_UNIQUE_NAME` guards in `LandingActivity:538` and `OfflineSyncActivity:111`, and not stopped by `cancelAllWorker()`. Two pollers were already racing 3.2 s *before* the batch was created — this is the normal state once the sync screen has been used, not a narrow interleaving.
>
> **After 19:02:43.416 the device had no memory of `2b0d6711`** — neither the request id nor the pending record — so it was never polled again. It got exactly one poll, at 19:02:36.207. See item 3 below: that poll's `Success` results did not persist either, and why is still open.
>
> This is the defect in `docs/offline_sync_stale_request_id_followup.md`, now confirmed end to end. An earlier hypothesis (`@RawQuery` for `UPDATE`) is retracted — that code is identical on every device and works in the field.
>
> **Applies to current code.** `GetSyncStatusWorker:56-57` is unchanged on `uhis-dev`. 1.9.0 replaced `resolveInconclusiveSyncStatus` with `revertAllInProgressToNetworkError()`, which is *global* — so on current code a stale poll returning an empty list reverts **every** `InProgress` row in the database. Same race, larger blast radius.
>
> **Impact**
>
> - Assessments are never downloaded back, so a missed stamp strands them permanently and they re-upload every cycle thereafter. Possibly related to UHIS-3046 — confirm before linking.
> - Members/households with an existing `fhir_id` are masked by the download path, so the symptom is invisible on them.
> - **Locally created members can't be matched on download**, so the server copy inserts as a *duplicate row*. Observed: child `2947` duplicated → household `478` head count inflated 3→4 → `updateHeadCountIfUnderCounted` dirties the household → spurious upload the next day (`34657a5d`, 12-Oct), pushing the wrong `noOfPeople` to the backend.
>
> **What needs to be done**
>
> *Decisions needed:*
>
> 1. ~~Should a `Failed` result carrying a null `fhirId` still null the local `fhir_id` for Household/HouseholdMember/Assessment?~~ **Decided: no.** All three now `SET fhir_id = COALESCE(:fhirId, fhir_id)`, so a failed edit of an already-synced row keeps its id instead of re-uploading as a create and duplicating the record on the server. A `Success` always carries an id (`applyEntityStatuses` requires one for these three), so the guard only ever applies to `Failed`.
> 2. Is UHIS-3046 the same defect? Confirm before linking.
>
> *From the backend / access logs:*
>
> 3. **Why did the first poll's results not persist?** The poll at 19:02:36.207 returned `Success` results, and `applyEntityStatuses` stamps every `Success` entry it sees — yet no stamp landed, and nothing in the 1.8.0 path reverses an applied one. The stale-id clear at 19:02:43.416 explains why there was no *second* chance; it does not explain the first. Needs the response body as the device received it. (Empty is ruled out: the backend persists entities as `InProgress` before the create responds, so an empty list can only mean the create never landed.)
> 4. Every `requestId` this device posted 11-Oct → 19-Oct. Needed to explain why the other 20 entities were not re-posted on 12-Oct alongside household `478`, which no code path accounts for. Failing that, `478`'s and `979`'s on-device `sync_status` side by side.
> 5. How often does the two-actor overlap occur fleet-wide? Countable as `Status(old) → Create(new) → Status(old)` sequences — this sizes the blast radius.
> 6. Does that log column hold the raw inbound body or the mapped request object? Member blocks carry fields the app cannot produce (`spiceRole`, `createdBySpiceUserId`), so it is currently unsafe to read field presence on members as saying anything about the device.
>
> *Separate tickets:*
>
> 7. How many duplicate member rows already exist on deployed devices — sizes whether a repair migration is needed.
> 8. `AssessmentEncounter.startTime/endTime` are regenerated per send, so a visit done 11-Oct is reported as 19-Oct on retry.
> 9. `pregnancyEpisodeId` is re-resolved per send and was lost between retries on assessments `66` and `59` — those visits will land unlinked from any episode.
>
> Full analysis: `docs/offline_sync_fhirid_stamp_rca.md`
