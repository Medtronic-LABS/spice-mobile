# OfflineSyncActivity Flow

Scope: this doc covers only `OfflineSyncActivity`, `OfflineSyncViewModel`, and `OfflineSyncRepository`. It does not describe `GetSyncStatusWorker`, `ScheduledSyncWork`, or `RoomHelper` internals beyond what those three files call. (`OfflineUtils.clearSyncRequestIdIfOwned`, used by both workers, is mentioned where it explains who may clear the request id.)

## What this screen is

`OfflineSyncActivity` is the manual "sync now" screen a user opens to push local (device) changes to the server and see progress/result. It shows:
- Before-sync view: unsynced entity counts + last-synced timestamp + Start/Cancel buttons.
- In-progress view: a progress bar.
- After-sync view: success/failure message + Okay/Retry button.

Back press is disabled while this screen is up (`overrideBackPress()` swallows the event, no `finish()`), so the user can't dismiss it with the back button — only via Cancel/Okay/Retry.

## Screen setup (`onCreate`)

1. Inflates `FragmentOfflineSyncBinding`.
2. Disables back press.
3. `setListener()` — wires the RecyclerView (unsynced entity list) and the three buttons.
4. `initObserver()` — subscribes to all `OfflineSyncViewModel` LiveData.

## ViewModel initialization (`OfflineSyncViewModel.init`)

As soon as the ViewModel is created (i.e., as soon as the Activity is created):
1. `getLastSyncedAt()` — reads `SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED`, converts it from UTC to the device's local zone, formats it, and posts to `lastSyncedAtLiveData`. If unset, posts `"--"`.
2. Seeds `unSyncedCountLiveData` with a zeroed list (Households, Household Members, Assessments, Follow-ups), then `getUnSyncedCount()` asynchronously fills in real counts from `houseHoldRepository`, `assessmentRepository`, and `followUpRepository` one at a time (each update re-posts the whole list).
3. Reads any previously-saved `SecuredPreference.EnvironmentKey.OFFLINE_SYNC_REQUEST_ID` array and, if present, posts it to `oldRequestIdsLiveData`.

Point 3 means: if the user left this screen (or the app died) while a previous sync's request ID was still pending resolution, reopening this screen will automatically resume checking that old request's status (see "Resuming an old request" below) — independent of whatever the user does with the Start button.

## Starting a manual sync (Start button)

`binding.btnStart` click:
1. Logs an analytics event (`OFFLINE_SYNC_SCREEN` + `START_BUTTON_TRIGGERED`).
2. Checks `isManualTriggerBlocked()` — true if either:
   - A worker is `RUNNING` under **either** unique name — `WORKER_UNIQUE_NAME` (`spicePostWorker`, the `ScheduledSyncWork` lane) or `WORKER_UNIQUE_NAME_GET_STATUS` (`spiceGetSyncStatusWorker`, the status-poller lane). Both lanes are checked because a running poller used to be invisible here, which let a manual trigger start a second actor against the same request id.
   - `OfflineSyncRepository.isPostOfflineSyncAlreadyRunning()` — i.e., the repository's internal mutex is currently locked by another in-flight post.
   - If blocked, shows a non-dismissible "background sync in progress" dialog that finishes the activity on OK.
3. Otherwise `initiateUpload()`:
   - If no network, shows a no-network dialog (no-op on dismiss, doesn't finish).
   - If network is available: re-checks `isManualTriggerBlocked()` (same conditions) and bails to the same popup if now blocked; otherwise shows the progress view and calls `viewModel.startUploadingData()`.

### `startUploadingData()` (ViewModel)

- Re-checks `isPostOfflineSyncAlreadyRunning()` and returns early if true (defense-in-depth against races — the Activity already checked, but this closes the gap between that check and actually launching the coroutine).
- Starts the fake progress animation (`startProgress`, default 3 minutes: 90 ticks over the first `minutes/90` intervals, then 10 slower ticks).
- Calls `offlineSyncRepository.postOfflineUnSyncedChangesWithMutex(SYNC_MODE_MANUAL)`, which:
  - Acquires the repository's `mutex` (this is what `isPostOfflineSyncAlreadyRunning()` reports on) and runs `postOfflineUnSyncedChanges`.
- Posts the returned request-ID list to `postRequestIdsLiveData`. It does **not** save `OFFLINE_SYNC_REQUEST_ID` itself — the repository already did, before the post.

### What `postOfflineUnSyncedChanges` actually does

1. Gathers every locally unsynced record via `RoomHelper`:
   - Unsynced households (and recursively their members, formatted via `formatMemberForPnc` which nests PNC children under mothers).
   - Other unsynced household members not already attached to a household above.
   - Other unsynced assessments not already attached to a member above.
   - All follow-up requests, each with their follow-up calls attached.
2. If literally nothing is unsynced across all four categories, returns an empty list immediately — no API call, no status tracking.
3. Otherwise logs a `POST_OFFLINE_SYNC_TRIGGERED` analytics event with per-entity counts and the sync mode.
4. Ensures every outbound household/member/assessment/follow-up has a `txnId` (generating and persisting one if missing) — required for server-side dedupe.
5. Builds the request payload, whose `requestId` comes from `OfflineUtils.getRequestObject()`.
6. **Before calling the API**: marks every gathered household, household member, assessment and follow-up request as `InProgress` in Room, and saves the `requestId` to `OFFLINE_SYNC_REQUEST_ID` with `commit = true` (synchronously). This ordering is deliberate — see "Why state is saved before the call" below. `FollowUpCall` rows are deliberately *not* marked: their `isSynced` flag is set only once `fetchSyncedData()` downloads confirmed data back from the server.
7. Calls `apiHelper.postOfflineSync(request)`. If this throws (timeout, connection failure), the exception is swallowed — logged via Timber plus a `POST_OFFLINE_SYNC_API_EXCEPTION` analytics event — because the InProgress state and saved request id from step 6 are what carry this forward, not the API call's outcome.
8. Returns `listOf(requestId)` — always, once execution reaches this point, regardless of whether step 7 succeeded, failed, or threw. (The only non-single-element return is the early empty-list return in step 2.)

**Why state is saved before the call**: this endpoint always responds HTTP 200 regardless of outcome, and the body's own `status` flag is not a reliable success/failure signal either. So there is no way to branch on this call's result at all — the real outcome is only ever determined later, by the separate get-sync-status poll. Persisting the InProgress markers and request id *before* the call means that even if the process dies between sending the request and getting a response, the next run can still resolve what happened.

## After the post: driving `GetSyncStatusWorker`

Back in the Activity, `postRequestIdsLiveData` observer fires with the `requestId` list:
- If no network now, shows a no-network dialog that **finishes the activity** this time.
- If there's a network and the list is non-empty, calls `startGetSyncStatusWorkManager(requestIds, 30s delay)`.
- If the list came back empty (nothing to sync), calls `startGetSyncStatusWorkManager(emptyArray, 0s delay)` — this still runs the worker with no IDs, to drive the worker's own completion/UI path immediately (worker internals are out of scope here; with no ids it resolves at once and leaves the request-id preference alone).

`startGetSyncStatusWorkManager`:
- Builds a `GetSyncStatusWorker` one-time work request with the request IDs as input data and the given initial delay (constraints are built but empty — the network constraint is commented out).
- Enqueues it with `enqueueUniqueWork(WORKER_UNIQUE_NAME_GET_STATUS, ExistingWorkPolicy.APPEND_OR_REPLACE, …)`. `APPEND_OR_REPLACE` rather than `KEEP` because the UI below observes this specific request's `WorkInfo`: `KEEP` would silently discard the new request whenever one was already in the lane, leaving the progress view waiting on a worker that never runs. Appending still bounds how many pollers run at once, which a plain `enqueue()` did not.
- Observes that work request's `WorkInfo` live data:
  - `SUCCEEDED` → sets the Okay button text to "Okay" and calls `viewModel.syncCompleted(true)`.
  - `FAILED` with a `failureReason` in output data → sets the button text to "Retry" and calls `viewModel.syncCompleted(message = "no network" string)`.
  - `FAILED` without a `failureReason` → `viewModel.syncCompleted()` (defaults: `isSuccess = false`, no message → generic failure text).

`syncCompleted()` (ViewModel): refreshes the last-synced-at display, forces the progress bar to 100, cancels the fake-progress coroutine, and posts `(isSuccess, message)` to `statusLiveData`, which the Activity's observer renders via `showCompletionView` (success icon/text or failure icon/text).

## Resuming an old request (`oldRequestIdsLiveData`)

Separately from the Start-button flow, if the ViewModel's `init` found a leftover `OFFLINE_SYNC_REQUEST_ID` (meaning a previous sync attempt's outcome was never confirmed), the Activity's observer on `oldRequestIdsLiveData` fires:
- If no network, shows a no-network dialog that finishes the activity.
- If network is available, calls `initiateGetStatus(requestIds)`:
  - Shows the progress view, starts the fake-progress animation (30s), and immediately calls `startGetSyncStatusWorkManager(requestIds, 0 delay)` (no additional delay, since this is a resume, not a fresh post).

This means the screen can enter the "checking status" state two different ways: a brand-new Start-button sync, or automatically resuming a stale request left over from a prior session — both converge on the same `startGetSyncStatusWorkManager` path.

## Retry button

If the completion view's button currently reads "Retry" (set only in the `FAILED` + `failureReason` branch above), tapping it:
- Logs a `RETRY_BUTTON_TRIGGERED` analytics event.
- Re-reads `OFFLINE_SYNC_REQUEST_ID` from `SecuredPreference` and, if present, calls `initiateGetStatus` on it again — i.e., retry re-polls the **same** request ID's status rather than posting a new batch of local changes.

If the button instead reads "Okay" (the default/success case), tapping it just logs `OKAY_BUTTON_TRIGGERED` and finishes the activity.

## Cancel button

Logs `CANCEL_BUTTON_TRIGGERED` and finishes the activity unconditionally — no check for whether a sync is in progress. (Whether an in-flight `postOfflineSync` call or worker continues running after `finish()` is outside what these three files show; the mutex/WorkManager state they manage is process-level, not tied to the activity lifecycle.)

## Concurrency guard, end to end

Two independent guards combine to block overlapping manual syncs:
1. `OfflineSyncRepository`'s `Mutex` — held only for the duration of `postOfflineUnSyncedChanges` (gathering local data + the post call). `isPostOfflineSyncAlreadyRunning()` just checks `mutex.isLocked`.
2. A running worker under either `WORKER_UNIQUE_NAME` (scheduled post lane) or `WORKER_UNIQUE_NAME_GET_STATUS` (status-poll lane) — the latter covers the longer window *after* the post, while status is still being polled.

The Activity checks both (via `isManualTriggerBlocked()`) at two points: when Start is tapped, and again right before actually calling `startUploadingData()` — closing the race where network-availability-check time lets another sync start in between.

A third guard sits one level down: because the poller launched from this screen captures its request id in `inputData` at enqueue time and never re-reads it, it clears `OFFLINE_SYNC_REQUEST_ID` through `OfflineUtils.clearSyncRequestIdIfOwned(id)`, which refuses when the preference has since moved on to a newer batch. Without it, a poller finishing late could delete the tracking for a batch posted after it started.

## Open question

`OfflineSyncRepository` also contains a large amount of code unrelated to this screen (`getInsertOrUpdateLocalData`, `fetchSyncedData`, member-detail fetch/save, assessment-history resolution, etc.) — this is the download/initial-sync side of the repository, not exercised by anything in `OfflineSyncActivity`/`OfflineSyncViewModel`. It's omitted here since it's out of scope per your instructions; let me know if you'd like a separate doc covering that path (would need to pull in `RoomHelper`, `GetSyncStatusWorker`, and/or `ScheduledSyncWork`).
