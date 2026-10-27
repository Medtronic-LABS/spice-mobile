# Guaranteeing the two sync workers never run concurrently

Status: **implemented**. `OfflineSyncGate`
(`data/offlinesync/utils/OfflineSyncGate.kt`) plus the two worker call sites.
The hazards and open questions below still stand — in particular
`GetSyncStatusWorker`'s polling budget.

Requirement: `ScheduledSyncWork` must **never** execute while
`GetSyncStatusWorker` is executing — a guarantee, not a probability.

Companion to
[`offline_sync_worker_concurrency_options.md`](offline_sync_worker_concurrency_options.md),
where options 1B/1C/1D are weighed and rejected or deferred.

## What this buys

No duplicated `fetchSyncedData` cycle, no two pollers against two request ids,
and a deterministic order between the download and the undercount repair. The
goals are efficiency and predictability; after the ownership guards, overlap
was no longer losing data.

---

## Why not WorkManager

### Why not a state check (1B)

`getWorkInfosForUniqueWork(...).get()` is a snapshot. The other worker can start
immediately after it returns. This is best-effort by construction and cannot
deliver the guarantee being asked for.

### Why not one unique lane (1C)

Putting both into `WORKER_UNIQUE_NAME` does give real serialisation, but the
policies fight:

- `GetSyncStatusWorker` uses `APPEND_OR_REPLACE` because `OfflineSyncActivity`
  observes its specific request id. Appended behind a running
  `ScheduledSyncWork`, it waits — and `ScheduledSyncWork` can run ~2 minutes
  (40 s status poll + 10 s + 40 s post-poll + 10 s fetch delay + download).
  The sync screen's progress timer is seeded with `getStatusStartTimer` = 30 s
  (`OfflineSyncActivity.kt:35`), so the UI would sit on a finished progress bar
  waiting for a worker that has not started.
- `ScheduledSyncWork` uses `KEEP`, which is the behaviour we want (drop the
  trigger, another will come), but `APPEND` semantics mean a `FAILED`
  predecessor marks appended work failed without running it — and
  `ScheduledSyncWork` returns `Result.failure()` on *every* failure path.

Workable only with a deliberate policy and UI redesign. Not proportionate.

---

## Proposed: a process-wide gate

Both workers run in the app's single process, so an in-memory lock is a genuine
guarantee, not an approximation.

### The gate

```kotlin
/**
 * Serialises the two offline-sync workers against each other.
 *
 * Distinct from OfflineSyncRepository's own posting mutex (:85). The lock
 * ordering is always gate -> posting mutex, never the reverse:
 * ScheduledSyncWork holds this gate and then calls
 * postOfflineUnSyncedChangesWithMutex(), while GetSyncStatusWorker never posts.
 * Acquiring them in the opposite order anywhere would deadlock.
 */
@Singleton
class OfflineSyncGate @Inject constructor() {
    private val mutex = Mutex()

    /**
     * Runs [block] only if the gate is free, returning null when it is not.
     */
    suspend fun <T> tryRun(block: suspend () -> T): T? {
        if (!mutex.tryLock()) return null
        return try {
            block()
        } finally {
            mutex.unlock()
        }
    }

    /**
     * Waits for the gate, giving up after [timeout] rather than risking
     * WorkManager's execution limit.
     */
    suspend fun <T> runWhenFree(
        timeout: Duration,
        block: suspend () -> T,
    ): T? =
        withTimeoutOrNull(timeout) { mutex.withLock { block() } }
}
```

Provided `@Singleton` from `AppModule` and constructor-injected into both
`@HiltWorker`s.

### Asymmetric policy — the important part

The requirement is one-directional, and the two workers should behave
differently:

| Worker | Policy | Why |
|---|---|---|
| `ScheduledSyncWork` | `tryRun` — **skip** if busy, return `Result.success()` | Satisfies the requirement directly. Must not wait: waiting keeps it `RUNNING` in a `KEEP` lane, which drops all eight triggers, and risks WorkManager's 10-minute execution limit. |
| `GetSyncStatusWorker` | `runWhenFree(timeout)` — **wait** briefly | `OfflineSyncActivity` observes this worker's id to drive the progress view and completion state; skipping it would strand the UI. `ScheduledSyncWork` is bounded (~2 min), so the wait is bounded. |

Skipping is safe for `ScheduledSyncWork` specifically because
`startBackgroundOfflineSync()` has eight call sites — the next user action
re-enqueues it. A skipped run is deferred work, not lost work.

### Call sites

`ScheduledSyncWork.doWork()`:

```kotlin
override suspend fun doWork(): Result =
    gate.tryRun { runSync() } ?: run {
        analyticsRepository.logEvent(
            eventName = AnalyticsDefinedParams.SCHEDULED_SYNC_SKIPPED_STATUS_ACTIVE,
            isCompleted = false,
        )
        Result.success()
    }
```

The existing body moves into `runSync()` unchanged. `Result.success()`, not
`retry()` — nothing should occupy the lane.

`GetSyncStatusWorker.doWork()` wraps its existing body in
`gate.runWhenFree(...)`, treating a null (timed out) as the current
retries-exhausted path.

New analytics constant goes in `AnalyticsDefinedParams` as `internal`, per the
module's convention.

---

## Dry run

| # | Actor | Gate | Behaviour |
|---|---|---|---|
| 1 | user opens sync screen | free | `GetSyncStatusWorker` enqueued, 30 s delay |
| 2 | assessment submitted → `ScheduledSyncWork` | free | `tryRun` succeeds; runs sync; holds gate |
| 3 | `GetSyncStatusWorker` starts | held | `runWhenFree` suspends — no second `fetchSyncedData` |
| 4 | `ScheduledSyncWork` finishes | released | status worker proceeds, polls, downloads once |
| 5 | registration saved → `ScheduledSyncWork` | held by status worker | `tryRun` returns null → logs skip → `Result.success()`; lane terminal immediately |
| 6 | next trigger (one of eight) | free | runs normally |

No point has both workers past the gate. No point has `ScheduledSyncWork`
sitting `RUNNING` while waiting.

---

## Hazards

Flagging these because they bear on the design, and two are pre-existing.

1. **`GetSyncStatusWorker` already exceeds WorkManager's execution limit.**
   `retryCount` 15 × `timeDelayForPolling` 45 s ≈ **11 min 15 s**
   (`GetSyncStatusWorker.kt:34-35`), against WorkManager's ~10-minute cap
   before a worker is stopped. The last retries may never happen today. Adding
   any wait in front of that polling loop makes it worse, which is why the wait
   needs an explicit timeout and why the polling budget should be re-examined
   in the same change.
2. **Two mutexes now exist in this path.** `OfflineSyncRepository:85` guards
   posting; the gate guards worker overlap. The ordering invariant (gate →
   posting mutex) is currently satisfied only because `GetSyncStatusWorker`
   never posts. If a status-worker path ever gains a post, that becomes a
   deadlock. Worth a comment on both locks.
3. **Process-scoped by assumption.** The guarantee holds because WorkManager
   runs both workers in the app process. It would silently degrade to
   best-effort if the app ever adopted a multi-process WorkManager
   configuration.
4. **Skipping defers an upload.** If a user saves a record while the sync
   screen is polling and then backgrounds the app, that record waits for the
   next trigger — typically the next launch's `LandingActivity`. Acceptable
   for an offline-first app, but it is a real behaviour change from today,
   where the sync would have run concurrently.

---

## Testing

- Start `ScheduledSyncWork`, then `GetSyncStatusWorker`; assert exactly one
  `fetchSyncedData` and that the status worker ran after, not during.
- Start `GetSyncStatusWorker`, then trigger `ScheduledSyncWork`; assert it
  returns `success` without posting or downloading, logs the skip event, and
  leaves `WORKER_UNIQUE_NAME` in a terminal state immediately.
- Hold the gate past the status worker's timeout; assert it takes the
  retries-exhausted path rather than hanging.
- Assert `ScheduledSyncWork` can still acquire the repository posting mutex
  while holding the gate (ordering sanity).
- Regression: the RCA replay — `status(A)`, `create(B)`, `status(B)` empty,
  `status(A)` terminal — must still pass.

---

## Open questions

1. Timeout value for `runWhenFree`. It should be shorter than what is left of
   the status worker's own budget; hazard 1 means that budget needs settling
   first.
2. Should `ScheduledSyncWork` skipping also schedule a short delayed re-enqueue,
   or is relying on the eight triggers sufficient? Relying on the triggers is
   assumed above.
3. Does the gate also belong around the non-worker posters
   (`OfflineSyncViewModel`, `ResourceLoadingViewModel:54`), which post outside
   either lane? Out of scope for the stated requirement, but they are the
   remaining way a second batch can appear.
