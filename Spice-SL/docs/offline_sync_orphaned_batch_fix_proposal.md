# Offline sync: records permanently stranded at `InProgress` after a failed create

Status: confirmed root cause, fix not yet implemented.

## Summary

On 28-Sep-2026, a CHW's device (user id 29, app 1.7.0) created a new
household and an ANC assessment (for an already-synced member). Neither
record ever reached the backend — not on 28-Sep, and not on any later day
either, despite the same device successfully syncing other data on
29-Sep/30-Sep/1-Oct. The device was reinstalled a few days later,
permanently destroying the only local copy.

**Root cause (confirmed via server logs):** the sync batch containing
these records was built and marked in-progress locally, but its create
request never reached the server. The app's own recovery mechanism for
exactly this situation — "the request never went through, make the
records retryable again" — failed to run correctly, because the local
bookkeeping needed to know *which* records to revert had itself gone
missing, most likely due to the same device condition (low memory)
suspected to have caused the original request to fail. The records were
left marked as "in progress" forever: invisible to every future sync
attempt, with no error raised on either side.

## How a sync batch is normally tracked

`OfflineSyncRepository.postOfflineUnSyncedChanges()`
(`app/src/main/java/org/medtroniclabs/uhis/repo/OfflineSyncRepository.kt:689-852`)
builds a batch from every household/member/assessment/follow-up currently
marked `NotSynced`/`NetworkError`. Before calling the server, it:

1. Marks every entity in the batch `InProgress` (so it's excluded from the
   next batch build — no double-submission while this one's outcome is
   still unknown).
2. Saves the batch's own id lists (`PendingOfflineSyncBatch`, in
   `SecuredPreference` under `PENDING_OFFLINE_SYNC_BATCH`) and the
   request's id (`OFFLINE_SYNC_REQUEST_ID`) — **before** attempting the
   network call, specifically so this tracking survives even if the app
   process dies mid-request.
3. Calls the server. If that call throws, the exception is swallowed —
   by design, the plan is for the *next* sync pass's status-check to
   figure out what really happened, not this call's own result.

The next sync pass checks on any pending `requestId`
(`ScheduledSyncWork.getSyncStatus()`,
`app/src/main/java/org/medtroniclabs/uhis/offlinesync/ScheduledSyncWork.kt:73-91`,
calling `OfflineSyncRepository.getSyncStatusForOffline()`, lines 938-964).
If the server reports no evidence of the batch (empty response — i.e. "I
never got a create for this"), the intended recovery is
`resolveInconclusiveSyncStatus()` (lines 878-897): look up the batch's own
id lists by `requestId`, and revert exactly those records to
`NetworkError` so they're retryable again on the next pass.

## What actually happened (confirmed from logs)

- A status-check GET went out on 29-Sep morning for
  `requestId=373e7d4f-4dd5-4f1c-b27e-e1632768d7b1`.
- The server has **no matching `/create` call for that id at all** — the
  original request never reached it. (No successful push happened for
  this user between 28-Sep and 29-Sep, ruling out any interference from a
  different, later batch.)
- The server's response body was `{"data": [], "totalCount": 0}` — an
  empty result, confirming the app's "no evidence either way" branch ran
  (`entityList.isNullOrEmpty()` was `true`,
  `OfflineSyncRepository.kt:945-952`).
- The household and assessment **never flipped to `NetworkError`** despite
  that branch running — meaning `resolveInconclusiveSyncStatus()` must
  have returned `null`: its own lookup, `getPendingSyncBatch(requestId)`
  (lines 861-869), found no locally-saved batch matching this `requestId`.

The caller's handling of that `null` result is itself a bug: it only
short-circuits when a revert *actually happened*
(`if (inconclusiveSyncStatus != null) return ...`,
`OfflineSyncRepository.kt:948-951`). When the lookup instead returns `null`,
execution falls through to `applyEntityStatuses(entityList)` with the same
already-known-empty list, which does nothing and leaves
`isAllEntitiesSynced` at its default value of `true`. The caller sees
`true`, clears the tracking, and reports the whole thing as cleanly
resolved — while the household and assessment are left at `InProgress`
with nothing left anywhere pointing back to them.

## Why the lookup failed (most likely explanation)

`PENDING_OFFLINE_SYNC_BATCH` (via `SecuredPreference.putString()`) and
`OFFLINE_SYNC_REQUEST_ID` (via `SecuredPreference.saveStringArray()`) are
saved as two separate calls, back to back, right before the network call.
Both go through Android's `SharedPreferences.edit { ... }`, which defaults
to **`apply()`** — an asynchronous write: the call returns immediately,
while the actual disk write happens on a background thread with no
durability guarantee if the process dies before it completes.

If the device was killed for low memory in the narrow window after both
`apply()` calls were issued but before both had actually flushed to disk,
there's no guarantee which one wins. Getting `OFFLINE_SYNC_REQUEST_ID`
durably saved while `PENDING_OFFLINE_SYNC_BATCH` was not is exactly
consistent with what was observed: a `requestId` that the next sync pass
dutifully checks on, pointing at batch details that were never actually
written to disk. Android's `SharedPreferences` writes a new file via
atomic rename, so the more likely failure shape is "the new value never
landed, the previous value remains" (`null`/empty here) rather than a
corrupted partial write — consistent with `getPendingSyncBatch()`
returning `null` at its very first check
(`SecuredPreference.getString(...) ?: return null`), before even reaching
JSON parsing.

This matches a symptom seen before for a different member, suspected at
the time to be tied to device low memory — this isn't assumed to be a
one-off.

## Fix plan

### Decision: blanket revert, drop per-batch tracking entirely

Two designs were weighed:

- **Per-batch tracking (keep `PendingOfflineSyncBatch`, fix its bugs):**
  precise — only reverts the ids that were actually in the orphaned
  batch — but requires fixing the `null`-fallthrough bug, making the
  batch write durable before the request-id write, and ideally
  redesigning the storage to support more than one outstanding batch at a
  time (confirmed possible: `postOfflineUnSyncedChangesWithMutex()` is
  called from three independent entry points — `ScheduledSyncWork`,
  `OfflineSyncViewModel`'s manual sync, and `ResourceLoadingViewModel` —
  and the mutex only serializes the post itself, not the full
  post-until-status-resolved lifecycle, so two genuinely-unresolved
  batches can coexist today).
- **Blanket revert (drop the tracking):** on any empty status response,
  revert every currently-`InProgress` record to `NetworkError` directly,
  with no lookup at all. Simpler and eliminates this whole failure class
  structurally, at the cost of also reverting entities from a different,
  genuinely-still-unresolved batch if one happens to be outstanding at the
  same moment — relying on backend dedupe to make any resulting
  resubmission harmless rather than a duplicate.

**Decision: blanket revert.** Backend `txnId`-based dedupe is confirmed
reliable, which removes the main risk of the simpler approach — a
premature revert-and-resubmit lands as a safe no-op server-side rather
than creating duplicate data. Given that, the simpler design is the
better trade: it removes an entire class of bug (not just this incident's
specific trigger) rather than hardening a mechanism that has more than
one way to go wrong.

### What changes

- In `getSyncStatusForOffline()`, when `entityList` is null/empty, revert
  every currently-`InProgress` household, member, assessment, and
  follow-up to `NetworkError` directly (a new broad
  "revert-all-InProgress" DB call), instead of looking up and reverting
  only `getPendingSyncBatch(requestId)`'s specific id lists.
- Remove `PendingOfflineSyncBatch`, `savePendingSyncBatch()`,
  `getPendingSyncBatch()`, `clearPendingSyncBatch()`, and the
  `PENDING_OFFLINE_SYNC_BATCH` preference key — nothing else in the
  codebase reads them.
- `resolveInconclusiveSyncStatus()` is replaced by this direct revert;
  `OFFLINE_SYNC_REQUEST_ID` itself is unaffected — it's still needed to
  know a status-check is due at all.

### `FollowUpCall` is handled differently: no `InProgress` state at all

`FollowUpCall.isSynced` is a plain boolean, not a tri-state `sync_status`
like the other four entities, and it's never sent or reported on as its
own entity — it only ever rides embedded inside its parent `FollowUp`'s
payload (`followUp.followUpDetails`), and never appears in the
`SyncEntityList` response handling. The server has no mechanism to
confirm an individual call's outcome, so there's no event that could ever
drive a real `Success` transition for it — a schema change to add a
tri-state here wouldn't have anything to trigger it.

Today's behavior is actually worse than that gap suggests: at upload time
(`postOfflineUnSyncedChanges()`), `changeFollowUpCallStatus(followUpCallIds)`
optimistically marks every embedded call `isSynced = true` *before* the
request is even sent, with no confirmation at all — the only place that
ever got reverted back was `resolveInconclusiveSyncStatus()`'s per-batch
lookup, the exact mechanism being removed. A real confirmation signal
already exists elsewhere: `saveFollowUpCallDetails()`, called from
`fetchSyncedData()` on every sync pass, matches each call against what the
server actually returned and only then marks it synced.

So `FollowUpCall` is dropped from the InProgress/NetworkError machinery
entirely rather than folded into the blanket revert:

- Remove the optimistic `changeFollowUpCallStatus(followUpCallIds)` call
  from `postOfflineUnSyncedChanges()` — don't mark calls synced just
  because they were bundled into a payload.
- `isSynced` is set solely by `saveFollowUpCallDetails()` during
  `fetchSyncedData()`, driven by confirmed downloaded data.
- A call stays `isSynced = false` (and keeps getting re-bundled into every
  outbound batch) until that download confirms it landed — harmless
  given the same backend `txnId` dedupe the rest of this fix relies on.
