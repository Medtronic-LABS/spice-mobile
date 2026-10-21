# Analytics uploads re-send every event ever recorded — RCA & fix proposal

Context: UHIS-3045 (in-app analytics loader) reported that each `*_analytics.json`
upload is a superset of the device's previous uploads (~83% duplicate rows in the
prod bucket). This documents what the `:analytics` module actually does, the root
cause, and the fix. **Status: implemented** (see "What was changed" below).

## Scope of the investigation

Only `analytics/` was examined, as requested. Two of the findings below point at
call sites that live in `:app`; those are flagged but not verified.

## How the upload actually works today

`analytics/.../upload/UploadWorker.kt`, per run:

1. `repository.getAllAnalytics()` — reads the **entire** `analytics` table
   (`SELECT * FROM analytics ORDER BY id ASC`, no `LIMIT`, no "uploaded" flag).
2. Serializes all of it to `analytics_reports/<ts>_<userId>_analytics.json`.
3. `repository.deleteAnalyticsByIds(ids)` — deletes exactly the rows it wrote.
4. Uploads every file in `analytics_reports/`, deleting each file on HTTP success;
   stops at the first failure and returns `Result.retry()`.

So the design *is* incremental: there is no "send everything" path by intent, and
the local store is meant to be drained on every successful run. Steps 2 and 3 are
inside one `try`/`catch (e: Exception)` that only logs (`UploadWorker.kt:106-121`).

## Root cause: the delete silently fails above 999 rows

`AnalyticsDao.kt:17`

```kotlin
@Query("DELETE FROM analytics WHERE id IN (:ids)")
suspend fun deleteAnalyticsByIds(ids: List<Long>)
```

Room expands a collection parameter into one bind placeholder per element — it does
**not** chunk. SQLite's `SQLITE_MAX_VARIABLE_NUMBER` defaults to **999** before
SQLite 3.32; Android ships 3.32+ only from API 31. So on API ≤ 30 any run that
collects more than 999 events throws `SQLiteException: too many SQL variables`.

That exception lands in the `catch` at `UploadWorker.kt:119`, which logs and
continues. The consequences, in order:

- the JSON file has already been written, so it is still uploaded (step 4) and the
  backend sees the events;
- **not one row is deleted** — `IN` with too many variables fails as a whole
  statement, so it is all-or-nothing;
- the table is now permanently above 999 rows, so **every subsequent run fails the
  same way**. There is no other prune path in the module.

This is a one-way latch: once a device crosses 999 undeleted events, it uploads its
full history forever, and the file grows with device age. That matches every symptom
in the report — byte-identical repeats, file B a strict superset of file A, oldest
`createdAt` pinned at install, growth over time.

It also explains why the duplication is *partial* (83% prod / 77% staging rather than
100%): devices on API 31+ get a 32766-variable limit and drain normally. The reported
device is a SM-T295 on **API 28**. Worth confirming against the bucket — if the
theory holds, the duplicate-heavy files should be the ones with
`deviceDetails.apiVersion <= 30`. I have not checked the bucket, so treat that as a
prediction to test, not evidence.

One open point: file A's oldest event is the device's install date, which means the
latch tripped on that device's *first* upload — i.e. >999 events accumulated before
the first run that had connectivity (the worker is `NetworkType.CONNECTED`, 15-min
periodic, so an initial offline stretch in the field would do it). Plausible, not
proven from the code alone.

### Why the pre-UHIS-2018 code did not show this

Before `33c9f4dfa` (2026-08-24) the worker called `deleteAllAnalytics()` — a
parameterless `DELETE FROM analytics`, no variable limit, so it always succeeded.
The UHIS-2018 change narrowed the delete to the serialized ids to close a data-loss
window (events logged *during* a sync were being dropped). That fix was correct in
intent; it just introduced the variable-count ceiling. The prod evidence (events from
2026-09-19 onward) is from app builds carrying the new code, which is consistent.

## Proposed fix

**1. Chunk the delete (required).** Keep the id-scoped semantics that UHIS-2018
added, but never exceed the bind limit:

```kotlin
// AnalyticsRepository
suspend fun deleteAnalyticsByIds(ids: List<Long>) =
    ids.chunked(DELETE_CHUNK_SIZE).forEach { dao.deleteAnalyticsByIds(it) }
```

with `DELETE_CHUNK_SIZE = 500` (comfortably under 999). Better still, wrap the whole
loop in a `@Transaction` DAO method so a partial failure cannot leave half the batch
deleted and half re-uploaded.

An alternative was considered and rejected: `DELETE FROM analytics WHERE id <= :maxId`,
a single bind, no chunking, cheaper. It is equally safe on paper (ids are a monotonic
autoincrement `PRIMARY KEY` and we read `ORDER BY id ASC`), but the explicit id list is
what guarantees the delete is scoped to exactly the rows that were serialized — the
property UHIS-2018 introduced the id-scoped delete for. Chunking keeps it.

**2. Do not swallow the delete failure.** The current `catch` treats "report written
but store not drained" as success. The delete should either propagate so the run
returns `Result.retry()`, or at minimum be logged at error level with the row count
so this is visible in Timber instead of silent for two months.

**3. Add a safety valve.** Cap `getAllAnalytics()` with a `LIMIT` (e.g. 5000) so a
single run can neither OOM on a backlogged device nor produce a 6k-event file, and
consider a hard prune of events older than N days. Today the table is unbounded: the
read loads every row into memory and Gson serializes the lot.

**4. Backfill is not needed.** `eventId` is stable (`Analytics.kt:12`, UUID at insert)
and the backend de-duplicates on it, so rolling this out gradually is safe — affected
devices drain on their next successful run after update.

## Secondary findings from the report

**`deviceDetails.appVersion` empty in ~75% of uploads.** `DeviceDetail.appVersion`
(`AnalyticsData.kt:29`) defaults to `AppAnalyticDetail.appVersion`, a plain in-memory
`var` on an `object` (`AppAnalyticDetail.kt:5`) that the module itself never
populates — `:app` sets it via `AnalyticsUtils.getAppVersion(versionName)`, per
`README.md:49`. `UploadWorker` is a `CoroutineWorker`: WorkManager routinely starts
the process in the background without any UI running, so whichever `:app` code sets
that field has not executed and the field serializes as `""`. `deviceName` and
`apiVersion` read `android.os.Build` directly, which is why only `appVersion` is
blank. Fix: keep the global, but populate it from `Application.onCreate`, which runs on
every process start — including the background ones WorkManager triggers — instead of
from an Activity that a background start never reaches.

**`userAnalytics.pregnancyInfoLastSyncDate` present in A, absent in B.** Expected,
not a bug: `AnalyticsDetail` (`AnalyticsData.kt:10-18`) carries no such field in
current `main`; it was removed by `cba1638ee` (UHIS-2451, 2026-09-21), between the
two uploads. File A was written by the older build (`appVersion 1.7.0`), file B after
the device updated — which independently corroborates that B's empty `appVersion`
comes from a later build, not from corruption.

## Maintenance hazards worth flagging

- **The two writes are not atomic.** "File written" and "rows deleted" are separate
  operations under one best-effort `catch`. Any failure of the second — not just the
  variable limit — produces exactly this duplication, silently. Whatever shape the
  fix takes, the success of the drain should gate the run's result.
- **`AppAnalyticDetail` is cross-module mutable global state.** `userId`,
  `sessionId`, `startDateTime` and `appVersion` all have the same
  background-process-initialization hazard as `appVersion`; `appVersion` is just the
  one visible in the uploads because it is serialized. Worth auditing the other three
  for the same empty-string failure mode.
- **No schema change is involved**, so no Room migration or `analytics/schemas/`
  export update is needed for the proposed fix.

## What was changed

- `AnalyticsDao.kt` — `getAllAnalytics(limit)` now carries `LIMIT :limit`; added
  `deleteAnalyticsByIdsInBatches(ids)`, a `@Transaction` method that chunks the id
  list at `DELETE_BATCH_SIZE` and calls the existing `IN (:ids)` query per batch.
  The id-scoped semantics UHIS-2018 added are kept intact.
- `AnalyticsDefinedParams.kt` — `internal const val MAX_EVENTS_PER_UPLOAD = 5000`
  and `internal const val DELETE_BATCH_SIZE = 500`.
- `AnalyticsRepository.kt` — `getAllAnalytics` defaults to `MAX_EVENTS_PER_UPLOAD`;
  `deleteAnalyticsByIds` delegates to the batched DAO method and still does not
  catch, so the failure reaches the worker.
- `UploadWorker.kt` — tracks a `drained` flag; the run now returns
  `allUploaded && drained`, so a failed drain yields `Result.retry()` instead of a
  silent success. The error log carries the event count.
- `SpiceBaseApplication.kt` — `AppAnalyticDetail.setAppVersion(BuildConfig.VERSION_NAME)`
  in `Application.onCreate`, which runs on every process start including the background
  ones WorkManager triggers.
- `AnalyticsUtils.kt` — the extension is renamed `getAppVersion` → `setAppVersion`; it
  assigns, so the old name read backwards.
- `LandingActivity.kt` / `LoginActivity.kt` — the two Activity-side call sites that set
  `appVersion` are removed, now that `Application.onCreate` covers every process start.

No schema change, so no Room migration or `analytics/schemas/` update.
`:analytics` and `:app` (dev flavor) both compile.

## Acceptance mapping

| Report acceptance criterion | Addressed by |
| --- | --- |
| Consecutive uploads share no event ids (outside retries) | Fix 1 + 2 |
| Upload size no longer grows with device age | Fix 1 + 3 |
| `appVersion` populated on every upload | Secondary finding 1 |
