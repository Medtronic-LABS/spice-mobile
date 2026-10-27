# Offline sync: two worker-concurrency design questions

Status: options paper. Nothing here is implemented. Follow-up to
[`offline_sync_fhirid_stamp_rca.md`](offline_sync_fhirid_stamp_rca.md), which
established that a stale-`requestId` poll destroyed a live batch's tracking, and
whose fix added ownership guards rather than preventing the overlap itself.

Two questions, both worth answering deliberately:

1. Should `ScheduledSyncWork` refuse to run while `GetSyncStatusWorker` is running?
2. Should `GetSyncStatusWorker` read the `requestId` from preferences instead of
   receiving it as `inputData`?

They interact: question 2 is much less interesting if question 1 is answered with
true mutual exclusion, because the staleness window closes. They are presented
separately, then reconciled at the end.

---

## Background: who touches the shared state

`OFFLINE_SYNC_REQUEST_ID` is a **single-slot** preference holding the id of the
one batch currently awaiting resolution. The actors that touch it:

| Actor | Reads | Writes | Clears |
|---|---|---|---|
| `OfflineSyncRepository.postOfflineUnSyncedChanges` (`:809`) | — | yes, per post | — |
| `ScheduledSyncWork.getSyncStatus` (`:81`) | yes | — | via ownership guard |
| `GetSyncStatusWorker` (`inputData`) | indirectly | — | via ownership guard |
| `OfflineSyncViewModel` (`:63`), `OfflineSyncActivity` (`:79`) | yes | — | — |

Scheduling, as it stands after the RCA fix:

| Worker | Lane | Policy | Triggered from |
|---|---|---|---|
| `ScheduledSyncWork` | `WORKER_UNIQUE_NAME` | `KEEP` | `Context.startBackgroundOfflineSync()` — 8 call sites (below) |
| `GetSyncStatusWorker` | `WORKER_UNIQUE_NAME_GET_STATUS` | `APPEND_OR_REPLACE` | `OfflineSyncActivity:191`, `:163`, `:165` |

`ScheduledSyncWork` is **not periodic** — it is a one-time request, enqueued
through `ContextExtension.startBackgroundOfflineSync()` (`:160`). That helper is
called from eight places, not just Landing:

| Call site | Trigger |
|---|---|
| `LandingActivity:393` (via `startSyncWorker`, `:149`) | Landing appears, offline users only |
| `HouseholdActivity:213` | household update succeeded |
| `MemberRegistrationFragment:272` | leaving member registration for summary/assessment |
| `ExternalMemberRegistrationFragment:901` | leaving external member registration |
| `AssessmentActivity:215` | exiting summary without submitting; draft promoted to ready-to-sync |
| `AssessmentActivity:437` | assessment update succeeded |
| `MemberDeceasedDialogFragment:442` | deceased reason submitted |
| `FollowUpMyPatientActivity:229` | follow-up call history saved |

So an upload attempt is kicked off after essentially every data-producing
action, not once per Landing visit. Two consequences for question 1:

- **Deferral is less costly than a once-per-session model suggests.** With
  `KEEP`, a trigger arriving while a run is already queued is dropped, and the
  next user action supplies another one shortly after. A skipped or deferred run
  is not the loss of the app's only upload opportunity.
- **Overlap is correspondingly more likely.** A user who opens the sync screen
  (starting `GetSyncStatusWorker`) while registrations and assessments are still
  being saved produces exactly the interleaving question 1 is about, and does so
  routinely rather than rarely.

---

# Question 1 — should `ScheduledSyncWork` check whether `GetSyncStatusWorker` is running?

## What overlap actually costs now

Worth being precise, because the answer changed when the ownership guards
landed. Before them, overlap caused **data loss** — a batch's tracking was
destroyed and its results never collected. After them, the residual costs are:

- **Duplicated downloads.** The 11-Oct trace shows two complete `fetchSyncedData`
  cycles in 30 seconds — eight redundant API calls, plus the Room writes and the
  `updateUndercountedHouseholds` pass that follows each one.
- **Redundant status polling** against two different ids.
- **Unpredictable interleaving** of the download with the undercount repair,
  which is what produced the spurious household upload on 12-Oct.

So the case for blocking is now **efficiency and predictability, not
correctness**. That matters: it means the fix should not be allowed to introduce
an availability risk, because it is no longer preventing data loss.

## Option 1A — do nothing

Keep the ownership guards; accept overlap.

**Pros**
- Zero risk to the upload path. Nothing can starve `ScheduledSyncWork`.
- Simplest to reason about; no new failure mode.

**Cons**
- Keeps paying the duplicated-download cost on every manual sync.
- Leaves the interleaving that caused the 12-Oct spurious upload.
- Any *future* shared-state bug has two concurrent actors to go wrong between —
  the ownership guards are specific to one preference key.

## Option 1B — check WorkManager state and defer (bounded)

At the top of `doWork()`, query `WORKER_UNIQUE_NAME_GET_STATUS`; if anything is
`RUNNING` or `ENQUEUED`, defer via `Result.retry()`.

The naive form of this has a genuine starvation problem (below), so the option
is specified here with the three constraints that bound it. They are part of the
option, not optional hardening:

1. **Cap the deferral on `runAttemptCount`** (≈4 attempts). On exhaustion the
   worker **proceeds with the sync anyway**, it does not fail. The worst case
   then degrades to 1A — an overlapping run — rather than to "no upload".
2. **`setBackoffCriteria(LINEAR, 30s)`** on the request built in
   `startBackgroundOfflineSync()` (`ContextExtension:170`). Without this the
   default is `EXPONENTIAL` from 30 s, which doubles into the minutes and makes
   lane occupancy unpredictable.
3. **Fail open.** Check only `RUNNING`/`ENQUEUED`; if the WorkManager query
   throws or times out, proceed. The check is best-effort by design.

**Pros**
- Small, local change; no scheduling redesign.
- **Catches the window 1D cannot see.** `GetSyncStatusWorker` is enqueued with
  `setInitialDelay(getStatusStartTimer)` — 30 s (`OfflineSyncActivity:35`) — and
  `APPEND_OR_REPLACE` can leave further instances queued behind it. During all
  of that it is `ENQUEUED`, holding no in-process lock. The common ordering
  (user opens the sync screen; a registration completes 10 s later and fires
  `startBackgroundOfflineSync()`) is plainly visible to a WorkManager state
  query and completely invisible to a mutex.
- Because of that 30 s delay, the window to catch is mostly wide and
  `ENQUEUED`, not an instantaneous race.
- Fails open, so it is never worse than 1A.

**Cons**
- **Racy by construction, and must be documented as best-effort.**
  `getWorkInfosForUniqueWork(...).get()` is a snapshot; a status worker can
  start just after the check returns empty. The residual race is real — it is
  acceptable only because missing it costs no more than 1A, never because the
  check is a guarantee.
- **Introduces the first `Result.retry()` in this lane.** Today
  `ScheduledSyncWork` returns `Result.failure()` on every failure path, so
  `WORKER_UNIQUE_NAME` always reaches a terminal state promptly. A retrying
  worker sits there non-terminal, and under `KEEP` every one of the eight
  trigger points is silently dropped while it waits. Constraints 1 and 2 bound
  that hold to roughly 4 × 30 s; without them, covering
  `GetSyncStatusWorker`'s 15 × 45 s ≈ 11 minutes on the default exponential
  backoff means ~15 minutes of suppressed triggers.
- Adds retry-attempt state to a worker that currently has none.

## Option 1C — put both workers in one unique lane

Single lane, so WorkManager serialises them.

**Pros**
- Genuine mutual exclusion, no TOCTOU.
- One lane for the guards (`isSyncWorkerAlreadyRunning`) and for
  `cancelAllWorker()` to reason about.

**Cons**
- **The policies conflict.** `ScheduledSyncWork` uses `KEEP`: with a status
  worker sitting in the lane, a sync trigger is silently *dropped*, not queued.
  This is exactly why the RCA fix gave the status worker its own lane.
- Switching the sync worker to `APPEND_OR_REPLACE` fixes the drop but removes
  `KEEP`'s de-duplication, so repeated Landing visits can queue a chain of sync
  runs.
- Cancellation becomes coarse: `cancelUniqueWork` cancels the whole chain.

Viable only with a careful policy redesign; not a one-line change.

## Option 1D — in-process try-lock

Both workers run in the same process, so a `Mutex` in a singleton (the
repository already holds one for posting) can gate them. Each worker
`tryLock()`s; whoever loses defers or skips.

**Pros**
- No TOCTOU — the lock *is* the decision.
- Independent of WorkManager scheduling semantics; nothing about lanes,
  policies or cancellation changes.
- Cheap to implement and to reason about.

**Cons**
- Process-scoped only. It does not survive process death — though neither does
  the overlap, since both workers are in-process.
- A long-held lock reintroduces a starvation risk unless it is a `tryLock` that
  *skips* rather than waits. Skipping is cheap here: the eight trigger points
  mean the next user action re-enqueues shortly, so a skipped run is deferred
  work, not lost work.
- **Blind to enqueued-but-not-started work.** A mutex is only held while a
  worker runs. `GetSyncStatusWorker`'s 30 s initial delay, and anything queued
  behind it by `APPEND_OR_REPLACE`, hold no lock — so 1D does nothing for the
  most common overlap ordering. This is the case 1B covers and 1D does not,
  which is why they compose rather than compete.
- Invisible to the UI guards, which query WorkManager state, so
  `isSyncWorkerAlreadyRunning()` would still not see a running status worker.

## Recommendation for question 1

**1A — do nothing.**

The reasoning turns on what an overlap actually costs. After the ownership
guards, it costs a duplicated `fetchSyncedData` and some redundant polling. It
does not lose a batch's tracking and it does not lose data. That is a bounded,
self-limiting waste — not something worth buying a new failure mode to avoid.

Each blocking option, measured against that:

- **1B** would mean introducing the first `Result.retry()` into a lane where
  both workers are currently failure-terminal, plus an attempt cap, a backoff
  override, and a proceed-anyway escape hatch — all to suppress a duplicate
  download. It also still leaves a race, so the cost buys a narrower window
  rather than a guarantee.
- **1C** needs a deliberate `KEEP`/`APPEND_OR_REPLACE` policy redesign.
- **1D** is the cheapest of the three, but it is blind to the enqueued window
  that dominates in practice, so it buys less than it appears to.

What would change this recommendation:

- **Measurement** showing the duplicated downloads are material — battery, data
  volume, or the download/undercount-repair interleaving. That argues for 1D
  (`tryLock` that *skips*), optionally with 1B's state check layered on to
  cover the enqueued window.
- **Evidence that overlap still produces incorrect data** after the ownership
  guards. That would move this back from efficiency to correctness, make any
  best-effort check indefensible, and justify 1C's redesign.

Neither is in hand today, which is the case for 1A.

---

# Question 2 — should `GetSyncStatusWorker` read the `requestId` from preferences?

## Why it takes `inputData` today

`OfflineSyncActivity` enqueues it from three call sites, and one of them carries
information the preference cannot express:

| Call site | Argument | Means |
|---|---|---|
| `:191` (`initiateGetStatus`) | old request ids | "resolve this leftover batch" |
| `:163` | ids just posted | "resolve the batch I just created" |
| `:165` | **`arrayOf()`** | "nothing was posted — skip status, just download" |

That third case is why a naive switch to preferences is not equivalent: with an
empty array the worker deliberately skips polling. Reading the preference
instead would find a leftover id and start polling it.

## Option 2A — keep `inputData`, validate before clearing (current state)

**Pros**
- Already implemented and closes the data-loss path: a stale id can no longer
  clear a live batch's tracking.
- Preserves the three distinct call-site intents, including the empty case.
- The worker's contract stays precise: "resolve batch X".

**Cons**
- The id can still be stale *for polling*. The worker may spend its whole run
  polling a superseded batch while the current one goes unpolled.
- Staleness window is large: `setInitialDelay` plus up to 11 minutes of retries.

## Option 2B — read the preference once at `doWork()` start

**Pros**
- Closes the enqueue→run staleness gap, which can be minutes.
- Removes one way for the id to be wrong.

**Cons**
- Does **not** close the gap across the retry loop — a batch posted at minute 3
  is still missed.
- Breaks the `arrayOf()` intent unless an explicit flag replaces it.
- Half a fix: it removes the easy case while leaving the long one.

## Option 2C — re-read the preference on every attempt

The worker's job becomes "resolve whatever batch is currently outstanding"
rather than "resolve batch X".

**Pros**
- No staleness at any point in the run.
- Self-correcting: if a new batch supersedes the old mid-run, the worker simply
  follows it.
- Makes the ownership guard trivially satisfied — you always hold the current id.
- The empty case falls out naturally: no id stored ⇒ nothing to poll ⇒ proceed
  to download. The `arrayOf()` call site stops being a special case.

**Cons**
- **Changes the worker's contract**, and the UI observes this worker to decide
  "sync complete". If it switches targets mid-run, what `SUCCEEDED` means to
  `OfflineSyncActivity` becomes less precise.
- The superseded batch is abandoned — but see below: that loss is already
  inherent, not introduced here.
- Two concurrent pollers would now poll the *same* id and both proceed to
  download, so it makes question 1's duplication slightly more likely.

## The constraint underneath both options

`OFFLINE_SYNC_REQUEST_ID` holds **one** id. The moment
`postOfflineUnSyncedChanges` stores a new one, the previous batch's tracking is
gone regardless of which option is chosen — no actor can ever poll it again.
Option 2C does not cause that loss; it makes it visible.

The real fix for that is to make the key hold a **set of outstanding request
ids**, resolving and removing each as it completes. That subsumes question 2
entirely: with a queue, a worker polls everything outstanding and staleness
stops being a concept. It is the larger change, and it is the one that would
have prevented the 11-Oct incident at the design level rather than by guard.

## Recommendation for question 2

**2C, if the UI contract is addressed; otherwise stay on 2A.**

2B is not worth doing on its own — it fixes the convenient half of the problem
and leaves the half that actually bit us.

2C is the better design, but it is not free: `OfflineSyncActivity` observes this
worker by id to drive the progress view and the completion state. Before
switching, decide what "this worker succeeded" should mean when the batch it
started on is not the batch it finished on. If that question has no clean
answer, 2A is a reasonable resting point — it is safe, and the data-loss path is
already closed.

The multi-id key is the recommendation if there is appetite for a slightly
larger change, because it dissolves the problem rather than guarding it.

---

## Summary

| Question | Options | Recommended | Why |
|---|---|---|---|
| 1. Block sync while status runs? | 1A do nothing · 1B state check · 1C one lane · 1D try-lock | **1A**; 1D only if duplication is measured | Overlap costs a bounded duplicate download, not worth a new failure mode |
| 2. Read id from preference? | 2A inputData+guard · 2B read once · 2C re-read each attempt | **2C** if the UI contract is settled, else **2A** | 2B is half a fix; 2C needs a contract decision |
| (underneath) | single-slot vs. multi-id key | **multi-id key** if scope allows | Dissolves question 2 and the original incident |

## What would need testing

1A changes no behaviour, so it needs no new test of its own. The rest apply
only if an option here is later taken:

- **1B, if taken:** enqueue `GetSyncStatusWorker` with its 30 s initial delay,
  then trigger `ScheduledSyncWork` and assert it defers; drive `runAttemptCount`
  past the cap and assert the sync **runs** rather than failing and the lane
  reaches a terminal state; assert the deferral window stays bounded (≈4 × 30 s),
  since that is how long all eight triggers are dropped by `KEEP`; make the
  WorkManager query throw and assert the worker proceeds.
- **1D, if taken:** two workers started together; assert exactly one download
  cycle runs and the other skips rather than blocks.
- **2C, if taken:** post batch A, start the worker, post batch B mid-run, assert
  the worker resolves B and that the UI's completion signal still fires exactly
  once.
- **Either way:** the regression test from the RCA — replay `status(A)`,
  `create(B)`, `status(B)` empty, `status(A)` terminal — must still pass, since
  it encodes the behaviour that incident turned on.
