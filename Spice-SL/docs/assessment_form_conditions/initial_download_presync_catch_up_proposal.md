# Initial download from presync files: catch-up round

Status: implemented for SK users (`uhis-dev-presyncn-data-issue`). FO / PO /
CHCP users get no catch-up round (see Design, section 6).
The backend cannot change, so the whole fix is on the app side.

## Summary

A full download (`lastSyncTime = null`) is served from **presync files** the
backend generates on a schedule (monthly) and separately per entity. That causes
two problems:

| # | Problem | Effect |
|---|---|---|
| 1 | The files for each entity are generated at different times | Children ahead of their parents are dropped on save, and never come back |
| 2 | Files can be up to a month old | The user reaches Landing with stale data, and the rest only arrives with the background sync |

Fix: for every entity requested with `null`, make a **second, incremental call
since the time the first call returned**. Merge both rounds in memory with round 2
winning, and save once. The user stays on `ResourceLoadingScreen` until both
rounds are saved.

---

## Problem 1: entity files out of step

Example file times:

| Entity | File generated |
| --- | --- |
| Households | 30 Oct 12:00 |
| Members | 1 Nov 12:00 |
| Assessment history | 2 Nov 12:00 |

On a first sync (`getInsertOrUpdateLocalData` → `fetchSyncedData(villageIds, null, …)`):

- **Members ahead of households.** A member whose household was created between
  30 Oct and 1 Nov is in the members file, but its household is not in the
  households file. `insertHouseholdMembers` skips any member whose `householdId`
  doesn't resolve locally (`OfflineSyncRepository.kt`, the
  `member.householdId != null && householdId == null` branch).
- **History ahead of members.** History for members created between 1 and 2 Nov
  can't be linked to a member and is not inserted.

**Why it never recovers:** `persistEntityLastSyncTimes` then saves each entity's
own file time. The next sync asks for households since 30 Oct, which brings the
missing households, but asks for members only since **1 Nov**. The skipped
members are never sent again, and their history has nothing to link to.

## Problem 2: monthly files are stale

A user logging in fresh on 20 Nov gets data up to 1 Nov. `fetchSyncedData`
returns `true`, `getInsertOrUpdateLocalData` posts success, and the user reaches
Landing. Everything from 1 to 20 Nov only arrives with the background sync, while
the user is already working with the data.

`applyResync` behaves the same way for the entities in its scope.

---

## Backend behaviour this relies on

Confirmed with BE:

| Question | Answer |
| --- | --- |
| Which requests are served from a file? | Only `lastSyncTime = null` |
| Are non-null requests served from the live DB, with no paging? | Yes, so one incremental call brings a type fully up to date |
| What time does a file response return? | The same semantics as a live call's `lastSyncTime`, so round 2 starts exactly where the file stops |
| Are deletions reported? | There is no delete path; deactivation is `isActive = false`, an ordinary update |
| Does an incremental follow-up carry its complete `followUpDetails`? | Yes, all calls, not only new ones |
| Does the history API return a `lastSyncTime`? | No. It returns a bare `List<MemberAssessmentHistoryEntity>` |

---

## Design

### 1. Two rounds in `getSyncedEntities`

For households, members and follow-ups, inside each type's existing `async`:

1. **Round 1**: the call as today, with that type's watermark.
2. **Round 2**: only when round 1 was requested with `null` **and** returned a
   non-blank `lastSyncTime`. It is the same call, with `lastSyncTime` = round 1's
   returned time.

Chaining inside each type's own `async` keeps the gap between a type's two calls
as short as possible. Types that were already incremental (a kept watermark in a
resync scope) make no round 2: round 1 was already current.

`getSyncedEntities` returns both rounds, plus **`M`**: the earliest round 1
`lastSyncTime` across the types that were requested with `null`. History needs it
(see 3).

### 2. Merge right after `getSyncedEntities` (`fetchSyncedData`, `syncedEntities` line)

Merge both rounds into the one `SyncedEntityDownload` that the rest of
`fetchSyncedData` already uses, per type:

```kotlin
val merged = round2 + round1
val (withId, withoutId) = merged.partition { !it.id.isNullOrBlank() }
withId.distinctBy { it.id } + withoutId
```

**Why duplicates exist.** Round 2 returns everything created **or updated** since
the file time. A record edited after the file was generated is in both: the old
version in the file, the new one in round 2. Deactivations (`isActive = false`)
arrive the same way.

**Why round 2 goes first.** `distinctBy` keeps the first item per key and
preserves order, so round 2's copy wins and round 1 items not in round 2 are kept.

**Why rows without an id are excluded.** `distinctBy { it.id }` treats every
`null` as the same key and would collapse them into one row.

**Why the merge is needed at all.** Without it, one save holds two copies of the
same record:

- follow-up calls: `saveFollowUpCallDetails` checks the DB via `getFollowupCall`,
  which holds neither copy yet, so both are inserted;
- households / members: which copy wins depends on how `insertOrUpdateHHFromBE`
  and the bulk `INSERT OR REPLACE` handle one FHIR id twice in one batch.

Merging into one list (not two saves) also fixes problem 1: `insertHouseholds`
writes every household from both rounds before `insertHouseholdMembers` runs, so
no member is dropped for a household that only arrived in round 2.

Follow-ups need no merging of their calls: round 2 carries the complete
`followUpDetails`, so keeping the round 2 follow-up keeps all its calls.

The merged object's `householdsLastSynced` / `membersLastSynced` /
`followUpsLastSynced` are **round 2's** times, or round 1's when a type had no
round 2. `M` gets its own field (e.g. `historyCatchUpFrom`), because round 1's
times are not otherwise kept.

A useful side effect: `extractSyncedMemberIds(responseInitialDownload.members)`
in the FO/PO/CHCP branch reads the merged members, so it covers both rounds
without extra code.

### 3. History: two calls, merged

The history API returns no `lastSyncTime`, so round 2 for history uses `M`:

| User | Calls |
| --- | --- |
| SK | `fetchMemberAssessmentHistory(villageList, null)` and `(villageList, M)` |
| FO / PO / CHCP | practitioner request and member-id request, one call each, as before (no `M`) |

Merge as `round2 + round1`. `saveAssessmentHistory` already runs
`distinctBy(::assessmentHistoryDedupKey)`, which keeps the first copy, so putting
round 2 first is all that's needed: no extra `distinctBy`.

Today both history requests take the single `serverLastSyncedAt` parameter, so
the history block needs the two values separately.

When there is no `M` (no entity was requested with `null`, i.e. an
`ASSESSMENT_HISTORY`-only resync), history keeps today's behaviour: one call.

### 4. Save once

`saveRequestInitialDownload` is called once with the merged data, unchanged, with
`isFirstTimeSync = true` as today. The tables were emptied and the merged history
is complete, so the pregnancy/child rebuild can still fold it from memory.

Because everything is saved in one transaction and watermarks are written only
after it commits, a failure in any call leaves no watermark. The next attempt
starts the full download again, and the user never reaches Landing on partial
data.

### 5. Watermarks

`persistEntityLastSyncTimes` is **unchanged**: each type saves its own time (now
round 2's), and `SERVER_LAST_SYNCED` stays the earliest of the three.

### 6. Roles without catch-up (FO / PO / CHCP)

`getSyncedEntities` sets `catchUpEnabled = !CommonUtils.isFoPoOrChcp()`. For
these roles no entity makes a round 2, so there is no `M`, and the history block
in `fetchSyncedData` keeps its single practitioner call and single member-id call.

Problems 1 and 2 are therefore **not fixed for these roles**: a first sync from
out-of-step or stale presync files behaves as before.

**Keep both places in step.** The flag in `getSyncedEntities` and the FO/PO/CHCP
history branch in `fetchSyncedData` must change together. If catch-up were
enabled for entities only, the entity watermarks would move to round 2's time
while history was fetched only up to its file, leaving a gap no later sync
re-requests. Both places carry a comment pointing at the other.

### 7. Progress steps

Two steps were added to `ResourceLoadingSyncProgress`, so the bar keeps moving
during the catch-up calls without firing the existing steps twice:

| Value | Constant | When |
| --- | --- | --- |
| 65 | `INITIAL_DOWNLOAD_START` | unchanged |
| 72 | `SYNCED_FIRST_ROUND_RECEIVED` | every entity type's round 1 is back |
| 78 | `SYNCED_PAYLOAD_RECEIVED` | entities complete, round 2 included |
| 84 | `ASSESSMENT_HISTORY_FIRST_ROUND_RECEIVED` | first history response is back |
| 88 | `ASSESSMENT_HISTORY_RECEIVED` | history complete, round 2 included |
| 100 | `LOCAL_PERSIST_COMPLETE` | unchanged |

---

## Edge cases

| Case | Handling |
| --- | --- |
| Type already incremental (resync scope kept its watermark) | No round 2; leave it out of `M` |
| Round 1 returns blank `lastSyncTime` for a type | No round 2 for that type; leave it out of `M` |
| No type requested with `null` | No `M`; history makes one call as today |
| Follow-ups skipped (SK, non-NCD360 facility) | No follow-up rounds; leave out of `M` |
| FO / PO / CHCP user | No round 2 for any type, no `M`; history makes its two calls once each |
| A row with no `id` | Appended unchanged, not deduplicated |
| A record deactivated after the file | Arrives in round 2 with `isActive = false`; round 2 wins the merge |
| Progress bar | The extra calls must fit into the existing `ResourceLoadingSyncProgress` range, not fire the same steps again |

## Accepted as-is (unchanged from today)

- **History file older than `M`.** If the history file is from 28 Oct and `M` is
  30 Oct, history between them is not fetched. Today's `SERVER_LAST_SYNCED` (the
  earliest of the three) has the same gap.
- **Households/members race in round 2.** They are fetched in parallel; a
  household created between the two responses drops its member, and the members
  watermark moves past it. The same race exists in every incremental sync today.

## Costs

- **Retry re-downloads the file.** A failure in any call means the next attempt
  downloads the presync file again. This is the price of the single transaction.
- **Memory.** Both entity rounds and both history payloads are held in memory
  before saving: the file plus up to a month of changes. Worth checking on a
  low-RAM device late in the month.
- **First login takes longer**, by one incremental round, but the user lands on
  current data.

## Changes

| File | Change |
| --- | --- |
| `repo/OfflineSyncRepository.kt` | `getSyncedEntities`: chained round 2 per type (off for FO/PO/CHCP), return both rounds and `M` |
| `repo/OfflineSyncRepository.kt` | `fetchSyncedData`: merge after `getSyncedEntities`; history block takes `null` and `M` separately and merges |
| `repo/OfflineSyncRepository.kt` | `SyncedEntityDownload`: field for `M` |
| `ui/boarding/…` (`ResourceLoadingSyncProgress`) | Progress steps for the extra calls |

No Room schema, network layer (`ApiService` / `ApiHelper`) or response model
changes. `persistEntityLastSyncTimes`, `saveRequestInitialDownload` and
`applyResync` keep their current shape.

## Testing

- First sync with entity files at different times (households oldest): every
  member and its history is saved.
- First sync on a stale file: records created and edited after the file time are
  on the device before Landing, with round 2's version.
- A record deactivated after the file shows as inactive.
- Follow-up edited after the file: its calls appear once each.
- Failure in round 2: no watermark saved, user stays on `ResourceLoadingScreen`,
  retry runs the full download.
- Each resync scope: round 2 only for the entities requested with `null`;
  `ASSESSMENT_HISTORY`-only makes one history call.
- FO/PO/CHCP: no catch-up calls for any entity; each history request runs once.

### Verified on device (dev backend, SK user `kakina_sk`, NCD-360 facility)

- Round 1 for households, members and follow-ups sent with no `lastSyncTime`;
  each type's round 2 sent with round 1's returned time, chained in its own call.
- History: round 1 with no `lastSyncTime`, round 2 with `M`.
- Follow-ups: round 2 returned the same 26 records as round 1; 26 saved, not 52.
- The next background sync used round 2's watermarks and made no catch-up calls.
- Not reproduced: the dev backend returned file times equal to the current
  time, so out-of-step and stale files (problems 1 and 2) were not exercised.
  Round 2 failure, resync scopes and the progress steps on screen were also not
  checked.

### Verified on device (dev backend, SK user `kakina_sk`, newly added village)

Simulated by a temporary, uncommitted line that dropped village 147 from the
saved `VILLAGE_IDS`, so the second login saw it as newly added
(`checkAndProceedVillageChange` → `fetchSyncedData(..., isNewVillageSync = true)`).

- Every request was scoped to `villageIds = [147]`.
- Households, members and follow-ups: round 1 with no `lastSyncTime` (1, 8 and
  7 records), round 2 from round 1's time (0, 0 and the same 7 follow-ups); 7
  follow-ups saved, not 14.
- History: round 1 with no `lastSyncTime` (23 rows), round 2 from `M`.
- Watermarks were not moved: the next background sync for all villages started
  from the previous full sync's time (`14:37:14`), not the new-village call's
  (`14:38:45`).

### Verified on device (dev backend, PO user `testpo`)

- Households, members and follow-ups: one call each with no `lastSyncTime`, no
  round 2 (this user has 0 of each, so the entity side has no data to show).
- History: practitioner request (49 rows) and member-id request (14 member ids,
  53 rows), each once with no `lastSyncTime`; 102 rows saved.
- The next background sync sent every request from the returned time
  (`14:33:02`).
