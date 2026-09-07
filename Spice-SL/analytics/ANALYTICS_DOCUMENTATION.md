# Spice Analytics Module

## 1. Purpose

The `analytics` module is an offline-first Android library used by Spice Mobile to record application events and user journeys. Data is written to a local Room database, assembled into JSON report files, and uploaded to the analytics backend by WorkManager.

The module supports two related kinds of tracking, both stored in the **same** `analytics` table:

1. **Business events** — completed or abandoned workflows such as registrations, assessments, medical reviews, searches, calls, and API-related actions.
2. **Session/journey steps** — individual screen and UI-action entries (opening a screen, pressing a button, applying a filter, navigating home, logging out), each recorded as its own `sessionTracking` event the moment it happens.

There is no separate journey table and no batching/finalization step: every call to log an event or a journey step inserts one row directly.

The module is included in the project through:

```kotlin
// settings.gradle.kts
include(":analytics")

// app/build.gradle.kts
implementation(project(":analytics"))
```

## 2. High-level architecture

```text
Activity / Fragment / ViewModel / Worker / Repository
             |                        |
             v                        v
       BaseViewModel        AnalyticsRepository.logEvent()
       /           \        (convenience overload for callers
      v             v        outside ViewModel scope)
setAnalyticsData  setUserJourney
      |             |
      v             v
      +---- analytics Room table ----+
                    |
                    v
     UploadWorker (Hilt-injected, WorkManager)
        - Periodic: every 15 minutes
        - Flush: on app backgrounded (SpiceBaseApplication),
          or manual (non-prod upload-log button)
        - Fetches the auth token from AuthTokenProvider at
          execution time (never persisted in WorkManager's Data)
                    |
                    v
      JSON report file (analytics_reports/ subdirectory)
                    |
                    v
      Multipart analytics API
```

### Main components

| Component | Responsibility |
|---|---|
| `BaseViewModel` | Main application-facing API for logging events and journey steps, from ViewModel scope |
| `AnalyticsRepository.logEvent()` (convenience overload) | Same event-logging capability for callers with no `BaseViewModel` (Workers, plain `@Singleton` Repositories) |
| `UserDetail` | Process-wide mutable analytics context: user, role, session, version, timing |
| `AnalyticsUtils` | Builds standard payloads, WorkManager scheduling helpers, JSON/timestamp helpers |
| `AnalyticsRepository` | Suspend functions for Room reads, inserts (crash-safe), and deletes |
| `AnalyticsDao` | Defines database operations |
| `AnalyticsDatabase` | Creates the standalone `mdt_analytics_db` Room database (version 2) |
| `AuthTokenProvider` | Interface (analytics module) letting `UploadWorker` fetch the current auth token at execution time, without the token ever being copied into WorkManager's `Data` |
| `SecuredPreferenceAuthTokenProvider` | `app`-module implementation of `AuthTokenProvider`, backed by encrypted `SecuredPreference`; bound via Hilt in `AppModule` |
| `AnalyticsInputDataFactory` | `app`-module helper building the WorkManager `Data` (base URL, build type, userId, role) shared by the periodic schedule and the background-flush trigger |
| `SpiceBaseApplication` | Starts the journey session on process start; runs one-time legacy-file cleanup; triggers a background-flush upload whenever the app is backgrounded |
| `LandingActivity` | Triggers periodic scheduling and the manual (non-prod) one-time upload, both via `AnalyticsInputDataFactory`/`AnalyticsUtils` |
| `UploadWorker` | `@HiltWorker` - builds report files, uploads them, manages uploaded/failed files |
| `RetrofitHelper` / `ApiService` | Configures and invokes the analytics upload endpoint |
| `AnalyticsDefinedParams` | Central catalog of event names, payload keys, network keys, and WorkManager identifiers |

## 3. Dependencies

The module uses:

- Room for local persistence
- Gson for parameter and report serialization
- WorkManager for periodic and manual uploads
- Retrofit and OkHttp for networking
- Kotlin coroutines for asynchronous database and upload operations

The current minimum Android SDK is 23.

## 4. Initialization

### 4.1 Repository injection

The application provides `AnalyticsRepository` as a Hilt singleton:

```kotlin
@Singleton
@Provides
fun provideAnalyticsRepo(
    @ApplicationContext context: Context,
): AnalyticsRepository = AnalyticsRepository(context)
```

`BaseViewModel` uses field injection for this repository. `UploadWorker` directly constructs its own repository from the Worker's context (WorkManager passes an application-level `Context` into every `Worker`/`CoroutineWorker`) - only `AuthTokenProvider` is Hilt-injected into `UploadWorker`'s constructor (via `@HiltWorker`/`@AssistedInject`), not `AnalyticsRepository` itself.

Outside `BaseViewModel`, callers (Workers, plain `@Singleton` Repositories such as `OfflineSyncRepository`) get `AnalyticsRepository` through ordinary Hilt constructor injection and call its `logEvent(eventName, isCompleted, additionalParams, lastSyncDate)` convenience overload - see section 12.4.

### 4.2 User and application context

`UserDetail` contains the current in-memory analytics context:

| Field | Meaning |
|---|---|
| `userId` | Logged-in user identifier |
| `role` | Logged-in user's role |
| `appVersion` | Application version included in reports |
| `startDateTime` | Start time used by the current screen or workflow |
| `sessionId` | UUID identifying the current journey/app session |
| `userJourney` | Legacy in-memory list; not used by the current persistence path |

`SpiceBaseApplication.onCreate()` generates a fresh `sessionId` and refreshes `role` on every process start (`startUserJourneySession()`). `BaseViewModel.setUserJourney()` also rotates `sessionId` after logging a `LOGOUT` step, so the next session starts under a new id. Before logging an event, `BaseViewModel` refreshes `userId`/`role`/`startDateTime` from `SecuredPreference`.

## 5. Business-event flow

The common entry point is `BaseViewModel.setAnalyticsData()`:

```kotlin
viewModel.setAnalyticsData(
    startDate = UserDetail.startDateTime,
    eventType = AnalyticsDefinedParams.RMNCH_ASSESSMENT,
    eventName = AnalyticsDefinedParams.ASSESSMENT_CREATION,
    exitReason = null,
    isCompleted = true,
)
```

Runtime sequence:

1. The screen captures a workflow start time.
2. The screen or ViewModel calls `setAnalyticsData()`.
3. `BaseViewModel` refreshes `UserDetail.userId`, `role`, and `startDateTime`.
4. `AnalyticsUtils.createEventParameter()` builds a standard parameter map, merged with any `additionalParams`.
5. `AnalyticsRepository.logEvent()` serializes the parameter map with Gson and inserts an `Analytics` row.
6. The insert goes through `insertAnalyticsSafely()`, which catches any exception, logs it, and returns `-1L` instead of propagating — a DB failure here can never crash the calling screen.

### Standard business-event payload

```json
{
  "startTime": "2026-08-11 10:00:00",
  "endTime": "2026-08-11 10:02:15",
  "eventType": "rmnchAssessment",
  "isCompleted": "true",
  "exitReason": null,
  "apiId": null,
  "sessionId": "45aec0cf-6b26-4d56-a546-e69dfd9bfe0c",
  "userJourney": null
}
```

Notes:

- Date/time strings use `yyyy-MM-dd HH:mm:ss`.
- `startTime` and `endTime` use device local time inside the payload.
- The entity's `createdAt`/`updateAt` columns use UTC.
- `isCompleted` is stored as a string (`"true"`/`"false"`), not a JSON boolean.
- Optional keys are retained with `null` values so the payload shape stays stable.
- The method's `eventName` becomes the row's `eventType` column — the grouping key used in the report.
- The optional payload-level `eventType` field describes a sub-flow/workflow category and is independent of the entity column of the same name.

## 6. Session/journey flow

> There is no separate journey table and no session-finalization step. Each call to `setUserJourney()` inserts one `sessionTracking` `Analytics` row immediately, so every journey step already flows through the same report pipeline as business events.

```kotlin
viewModel.setUserJourney(AnalyticsDefinedParams.HOUSEHOLDS)
viewModel.setUserJourney(AnalyticsDefinedParams.HOUSEHOLD_LIST_SEARCH_TRIGGERED)
viewModel.setUserJourney(AnalyticsDefinedParams.SUBMIT_BUTTON_TRIGGERED)
```

`setUserJourney()` performs the following on the ViewModel's I/O dispatcher:

1. Refreshes `userId`, `role`, and `startDateTime`.
2. Calls `AnalyticsRepository.insertUserJourney(userJourney)`, which builds one `Analytics` row with `eventType = AnalyticsDefinedParams.SESSION_TRACKING` and a payload carrying the step name directly under `userJourney`.
3. If the step name is `AnalyticsDefinedParams.LOGOUT`, generates a new `UserDetail.sessionId` afterward so later steps belong to a new session.

Every journey row's payload carries:

- `sessionId` — the session UUID active when the step was recorded.
- The step name as a plain string under `userJourney` (user id/role aren't repeated per step - the app has one logged-in user at a time, so that's already covered by the batch-level `userAnalytics.userId`/`role` in the upload payload - see section 8).

### Example journey-step payload

```json
{
  "startTime": "2026-08-12 12:21:46",
  "endTime": "2026-08-12 12:21:46",
  "eventType": null,
  "isCompleted": null,
  "exitReason": null,
  "apiId": null,
  "sessionId": "cc780534-7736-427c-b4f9-200f2fcdfb3a",
  "userJourney": "HOME"
}
```

Because each step is its own row, reconstructing an ordered journey means grouping the uploaded events by `sessionId` and sorting by `createdAt` (or `eventId` insertion order) on the receiving side — the mobile app no longer pre-groups steps into one array before upload.

## 7. Local persistence

Analytics uses a standalone Room database:

```text
Database name: mdt_analytics_db
Schema version: 2
```

### 7.1 `analytics` table (the only table)

| Column | Type/behavior | Description |
|---|---|---|
| `id` | Auto-generated `Long` primary key | Local row identity; used only for `deleteAnalyticsByIds()` |
| `eventId` | `String`, defaults to `UUID.randomUUID()` at construction | Stable per-event identifier generated once, at insert time — intended as a future backend dedup key |
| `eventType` | String | Top-level event name (report grouping key) |
| `parameter` | JSON string | Event-specific payload |
| `sessionId` | Nullable string | Groups events/steps by app session; also carried into the uploaded payload |
| `lastSyncDate` | Nullable string | Last known server synchronization date |
| `createdAt` | UTC string | Row creation time |
| `updateAt` | UTC string | Row update time |

Room inserts use `OnConflictStrategy.REPLACE`. Since `id` auto-generates, ordinary logging always produces new rows. `getAllAnalytics()` reads with `ORDER BY id ASC`, so report generation always processes events in the order they were inserted.

There is no `userId`/`role` column on this table. The app has exactly one logged-in user at a time, so per-row attribution would just duplicate the same value on every event; `userId`/`role` are instead attached once, at the batch level, in the upload payload (`userAnalytics.userId`/`role` — see section 8) sourced from the WorkManager input `Data` rather than from stored rows.

### 7.2 Schema history

- **Version 1**: original schema, plus a separate `userJourneyAnalytics` table for journey steps and a `referenceId` column on `analytics`.
- **Version 2** (`MIGRATION_1_2`): drops `userJourneyAnalytics` entirely and **drops and recreates** `analytics` with the current column set (`eventId` added, `referenceId` renamed to `sessionId`, and no `userId`/`role` columns - removed for the same single-logged-in-user reasoning above). Existing rows are **not preserved** across this migration — acceptable because the table holds no PII and tracking simply restarts clean after the update. Because schema version 2 has not shipped yet, its migration is amended in place rather than adding a new version - once version 2 ships, any further schema change must add its own migration before bumping the version.

## 8. Report-generation flow

`UploadWorker.getAllAnalyticsData(userId, role)` builds the export model for whatever is currently in the table:

1. Reads all rows via `AnalyticsRepository.getAllAnalytics()` (ordered by `id`).
2. Returns `null` if there are no rows — the caller then skips straight to uploading any already-written files.
3. Otherwise, maps every row to a flat `AnalyticsEvent` (`eventId`, `eventType`, `parameter` parsed back into a `JsonElement`, `createdAt`, `sessionId`).
4. Uses the `userId`/`role` passed in from `doWork()`'s `inputData` (see section 9 - refreshed from `SecuredPreference` at schedule/flush time, not read from the DB rows), plus last-sync timestamps from `LastSyncDateProvider` at upload time (not from stored analytics rows). Empty timestamps are sent as `"--"`.
5. Wraps everything into one `AnalyticsDetail`, plus the list of local row `id`s that need deleting once the file is safely written.

The export model is:

```text
AnalyticsData
|- deviceDetails
|  |- appVersion
|  |- deviceName
|  `- apiVersion
`- userAnalytics (single object, not a list)
   |- userId
   |- role
   |- lastSyncDate                 (combined watermark: min of the four entity APIs)
   |- householdsLastSyncDate
   |- membersLastSyncDate
   |- pregnancyInfoLastSyncDate
   |- followUpsLastSyncDate
   `- analytics[]           (flat, chronologically ordered - business events and
                              sessionTracking journey steps interleaved as-is)
```

### Example report

```json
{
  "deviceDetails": {
    "apiVersion": 37,
    "appVersion": "1.3.0",
    "deviceName": "sdk_gphone16k_arm64"
  },
  "userAnalytics": {
    "userId": "407",
    "lastSyncDate": "2026-08-12T06:51:56+00:00",
    "householdsLastSyncDate": "2026-08-19T03:34:25+00:00",
    "membersLastSyncDate": "2026-08-19T03:34:25+00:00",
    "pregnancyInfoLastSyncDate": "2026-08-18T11:02:10+00:00",
    "followUpsLastSyncDate": "2026-08-19T03:34:25+00:00",
    "role": "SHASTIYA_KORMI",
    "analytics": [
      {
        "eventId": "8f14e45f-ceea-467e-adde-6a05a75c1b2f",
        "eventType": "assessmentCreation",
        "parameter": {
          "startTime": "2026-08-11 10:00:00",
          "endTime": "2026-08-11 10:02:15",
          "eventType": "rmnchAssessment",
          "isCompleted": "true",
          "exitReason": null,
          "apiId": null,
          "sessionId": "45aec0cf-6b26-4d56-a546-e69dfd9bfe0c",
          "userJourney": null
        },
        "createdAt": "2026-08-11T10:02:15+00:00",
        "sessionId": "45aec0cf-6b26-4d56-a546-e69dfd9bfe0c"
      },
      {
        "eventId": "cc780534-7736-427c-b4f9-200f2fcdfb3a",
        "eventType": "sessionTracking",
        "parameter": {
          "startTime": "2026-08-12 12:21:46",
          "endTime": "2026-08-12 12:21:46",
          "eventType": null,
          "isCompleted": null,
          "exitReason": null,
          "apiId": null,
          "sessionId": "cc780534-7736-427c-b4f9-200f2fcdfb3a",
          "userJourney": "HOME"
        },
        "createdAt": "2026-08-12T12:21:46+00:00",
        "sessionId": "cc780534-7736-427c-b4f9-200f2fcdfb3a"
      }
    ]
  }
}
```

### Report storage and filename

Reports are written into a dedicated subdirectory of the app's private internal storage, **not** the shared `filesDir` root:

```text
<filesDir>/analytics_reports/yyyy_MM_dd_HH_mm_ss_<userId>_analytics.json
```

Example:

```text
analytics_reports/2026_08_11_10_30_00_407_analytics.json
```

The timestamp in the filename uses UTC. Keeping these files in their own subdirectory means `UploadWorker` never needs to filter the app's entire private-storage root by filename to find them — anything in `analytics_reports/` is unambiguously a pending report.

A one-time cleanup (`AnalyticsUtils.deleteLegacyAnalyticsFiles()`, called from `SpiceBaseApplication.onCreate()` on every process start) removes any leftover report files still sitting at the old root-level location from before this subdirectory was introduced. It is a cheap no-op once those are gone.

## 9. Upload scheduling

`AnalyticsInputDataFactory` (app module) builds the WorkManager input `Data` shared by every trigger below, and `AnalyticsUtils` (analytics module) owns all WorkManager request-building.

The input `Data` contains:

- Base URL
- Build type
- `userId` (from `SecuredPreference.getUserId()`)
- `role` (from `SecuredPreference.getRole()`)

Notably, **the auth token is not included** — `UploadWorker` fetches it at execution time via the Hilt-injected `AuthTokenProvider` instead (see section 10), specifically so the token is never copied into WorkManager's own (unencrypted) `Data` persistence.

### Periodic upload

```text
Worker: UploadWorker
Unique name: AnalyticsDefinedParams.UPLOAD_WORKER_NAME ("UploadWorker")
Interval: 15 minutes
Network constraint: CONNECTED
Existing-work policy: UPDATE
Initial delay: 0 seconds
```

`ExistingPeriodicWorkPolicy.UPDATE` means every app open refreshes the full spec — interval, constraints, and `inputData` — on the existing registration:

- If nothing is registered yet, it's inserted fresh (first launch, or after an uninstall/reinstall).
- If a registration already exists (including an old one still on the pre-update 60-minute interval), its spec is replaced with the current one going forward.
- If the worker is **currently executing** a run, the update is deferred until that run finishes — an app relaunch never interrupts an in-flight upload or backoff wait.

This is scheduled from `LandingActivity.onCreate()` on every authenticated app launch.

### Background-flush upload

`SpiceBaseApplication` also triggers a one-time `UploadWorker` request whenever the app is backgrounded (its existing `activityCount == 0` signal in `onActivityStopped`), so most data reaches the server sooner than waiting for the next periodic tick — additive to, not a replacement for, the periodic schedule above.

```text
Unique name: AnalyticsDefinedParams.UPLOAD_WORKER_FLUSH_NAME ("UploadWorkerFlush")
Existing-work policy: KEEP
```

`ExistingWorkPolicy.KEEP` means if a flush is already pending/running, a rapid background/foreground switch just no-ops instead of stacking up redundant upload attempts. The trigger is skipped entirely if no auth token is present (user not logged in).

### Manual upload

Non-production environments expose an upload-log click action (`LandingActivity.onClickUploadLog()`) that calls `AnalyticsUtils.enqueueOneTimeUploadWork()` — using the same `UPLOAD_WORKER_FLUSH_NAME`/`KEEP` unique-work request as the background-flush trigger above, independent of the periodic registration.

## 10. Network upload

`UploadWorker` lists every file in the `analytics_reports/` subdirectory, sorted by filename (chronological, since names are timestamp-prefixed), and attempts each in order:

```http
POST {baseUrl}/spice-service/in-app-analytics/upload-file
Authorization: <token>
client: mob
Content-Type: multipart/form-data
```

The `<token>` value comes from `AuthTokenProvider.getToken()` (Hilt-injected into `UploadWorker`, implemented by `SecuredPreferenceAuthTokenProvider` in the `app` module), called fresh at the point of upload rather than sourced from `inputData`.

Multipart field:

```text
name: file
media type: application/json
```

A single `ApiService`/`OkHttpClient` is built once per `doWork()` run (not once per file). The OkHttp logging interceptor (`BODY` level) is only attached when `buildType == "debug"`.

### Retry and cleanup behavior

- Each file gets **one** upload attempt per worker run — the previous internal 3-attempt retry loop has been removed in favor of WorkManager's own backoff (see below).
- On a successful HTTP response, the uploaded JSON file is deleted immediately.
- The `analytics` rows for a report are deleted right after that report's file is **written**, independent of whether the upload later succeeds — so a failed upload never leaves those rows stuck in the DB; the file itself is the sole retry artifact from then on.
- Any event logged concurrently *after* the DB read but before the delete is preserved for the next run (deletion targets the specific row ids read that batch, not the whole table).
- After the first failed file in a run, the worker stops attempting the remaining files that run (`stopIteration`); they're picked up on the next scheduled run.
- `doWork()` returns `Result.retry()` if any file failed to upload that run, or `Result.success()` if everything currently pending was uploaded (or there was nothing to upload). `Result.retry()` triggers WorkManager's default exponential backoff (starting at 30 seconds, capped at 5 hours) before the next attempt.

## 11. Event catalog

`AnalyticsDefinedParams` is the central event/key catalog, plus WorkManager identifiers (`UPLOAD_WORKER_NAME`, `UPLOAD_WORKER_FLUSH_NAME`). It includes event names for areas such as:

- Household and member registration
- Patient search and filters
- Assessments and summaries
- Medical reviews
- Mother and neonate workflows
- Immunization
- NCD screening and treatment
- Prescriptions and investigations
- Follow-up calls
- Referrals and patient transfers
- Dialog, button, navigation, and session actions
- Offline sync (Worker/Repository-level, not tied to a screen) — `ScheduledSyncWork`, `GetSyncStatusWorker`, and `OfflineSyncRepository.postOfflineUnSyncedChanges` log sync start/success/failure events (e.g. `SCHEDULED_SYNC_STARTED`, `GET_SYNC_STATUS_FAILED_NETWORK_UNAVAILABLE`, `POST_OFFLINE_SYNC_TRIGGERED`) via the `AnalyticsRepository.logEvent()` convenience overload, since these classes have no `BaseViewModel` to call through

New event names should be added to this catalog and reused at call sites instead of introducing repeated string literals.

## 12. Adding analytics to a new flow

### 12.1 Record a journey step

From a ViewModel derived from `BaseViewModel`:

```kotlin
viewModel.setUserJourney(AnalyticsDefinedParams.MY_NEW_SCREEN)
```

Recommended usage:

- Record the screen name when the screen becomes visible.
- Record meaningful actions rather than every touch.
- Use a stable constant from `AnalyticsDefinedParams`.

### 12.2 Record a completed workflow

```kotlin
viewModel.setAnalyticsData(
    startDate = UserDetail.startDateTime,
    eventType = AnalyticsDefinedParams.MY_NEW_FLOW,
    eventName = AnalyticsDefinedParams.MY_NEW_EVENT,
    isCompleted = true,
)
```

### 12.3 Record an abandoned workflow

```kotlin
viewModel.setAnalyticsData(
    startDate = UserDetail.startDateTime,
    eventType = AnalyticsDefinedParams.MY_NEW_FLOW,
    eventName = AnalyticsDefinedParams.MY_NEW_EVENT,
    exitReason = AnalyticsDefinedParams.CANCEL_BUTTON_CLICKED,
    isCompleted = false,
)
```

### 12.4 Direct repository usage (Workers, plain Repositories)

For callers with no `BaseViewModel` - Workers, `@Singleton` Repositories - inject `AnalyticsRepository` via ordinary Hilt constructor injection and use the convenience `logEvent` overload, which builds the standard parameter map the same way `BaseViewModel.setAnalyticsData()` does:

```kotlin
analyticsRepository.logEvent(
    eventName = AnalyticsDefinedParams.MY_NEW_EVENT,
    isCompleted = false,
    additionalParams = mapOf(AnalyticsDefinedParams.SYNC_STAGE to "someStage"),
)
```

See `ScheduledSyncWork`, `GetSyncStatusWorker`, and `OfflineSyncRepository` for real usage.

For payloads that don't fit even that shape, construct the parameter map directly and use the lower-level overload:

```kotlin
val parameter = mapOf(
    "startTime" to AnalyticsUtils.getCurrentDateTimeInLocalTime(),
    "customValue" to value,
)

analyticsRepository.logEvent(
    eventName = AnalyticsDefinedParams.MY_NEW_EVENT,
    parameter = parameter,
    lastSyncDate = lastSyncDate,
)
```

## 13. Operational considerations and known limitations

### WorkManager result handling

`UploadWorker.doWork()` returns `Result.retry()`/`Result.success()` based on whether every pending file was uploaded that run. It does **not** currently distinguish a failure to *generate* a new report (e.g. disk I/O error while writing the file) from a successful upload pass — if report generation fails but there happened to be nothing else pending to upload, the run still reports success. The underlying data isn't lost (rows aren't deleted until the file write succeeds), so the next scheduled run simply tries again.

### Mutable global state

`UserDetail` is a mutable singleton. Its values are process-local and can be empty after process recreation until the app repopulates them. Concurrent operations can also overwrite shared fields such as `startDateTime`.

### Logging

The analytics Retrofit client enables OkHttp `BODY` logging only when `buildType == "debug"`. Analytics file contents are not logged in non-debug builds. This does mean the `Authorization` header is visible in Logcat on debug builds — accepted as low-risk since it's debug-only.

### Token handling

`UploadWorker` fetches the auth token via `AuthTokenProvider` at the point of upload rather than receiving it through WorkManager's `Data`, specifically so it's never persisted in WorkManager's own (unencrypted) internal database. `userId`/`role`, by contrast, are still passed through `Data` — they aren't secrets, and are already sourced from `SecuredPreference` at schedule/flush time (see section 9).

### Date handling

Dates are stored as formatted strings without an explicit offset in the value. Event payloads use local time, while entity timestamps and report filenames use UTC. Report-level last-sync fields (`lastSyncDate` and the four per-entity dates) are read from `LastSyncDateProvider` at upload time in ISO-8601 offset form (`2026-08-19T03:34:25+00:00`); `lastSyncDate` is the min of the four entity watermarks. Empty values are emitted as `"--"`.

### Event naming consistency

The event catalog contains different capitalization and spacing conventions. Since the report groups events by exact string value, spelling or capitalization differences produce separate analytics groups.

### `eventId` is not yet enforced anywhere

Every row gets a stable `eventId` (UUID) generated once at insert time, intended to let a future backend deduplicate retried/re-uploaded reports. No backend or ingestion tool consumes this yet — the field is forward-compatible plumbing, not an active guarantee.

## 14. File map

```text
analytics/
|- README.md
|- ANALYTICS_DOCUMENTATION.md
|- CLIENT_ANALYTICS_PRODUCT_GUIDE.md
|- build.gradle.kts
`- src/main/java/org/medtroniclabs/uhis/app/analytics/
   |- auth/
   |  `- AuthTokenProvider.kt     Interface: fetch the auth token at upload time, not via Data
   |- db/
   |  |- AnalyticsDao.kt
   |  |- AnalyticsDatabase.kt
   |  `- AnalyticsRepository.kt   Includes the logEvent() convenience overload for non-ViewModel callers
   |- model/
   |  |- Analytics.kt              Room entity (the only table)
   |  |- AnalyticsData.kt          Upload/export DTOs (AnalyticsData, AnalyticsDetail, AnalyticsEvent, DeviceDetail)
   |  `- UserDetail.kt
   |- network/
   |  |- ApiService.kt
   |  `- RetrofitHelper.kt
   |- upload/
   |  `- UploadWorker.kt          @HiltWorker; injects AuthTokenProvider
   `- utils/
      |- AnalyticsDefinedParams.kt
      `- AnalyticsUtils.kt         Also owns WorkManager scheduling helpers
```

Application integration points:

```text
app/src/main/java/org/medtroniclabs/uhis/
|- SpiceBaseApplication.kt              Session start, legacy-file cleanup, background-flush trigger
|- common/AnalyticsInputDataFactory.kt  Builds the WorkManager Data shared by periodic schedule + flush trigger
|- di/AppModule.kt                      Repository/AuthTokenProvider dependency injection
|- di/SecuredPreferenceAuthTokenProvider.kt   AuthTokenProvider impl, backed by SecuredPreference
|- offlinesync/
|  |- ScheduledSyncWork.kt              Logs sync start/success/failure via AnalyticsRepository
|  `- GetSyncStatusWorker.kt            Logs sync status-check start/success/failure via AnalyticsRepository
|- repo/OfflineSyncRepository.kt        postOfflineUnSyncedChanges() logs trigger/exception events
`- ui/
   |- BaseActivity.kt             Common workflow start timestamp
   |- BaseViewModel.kt            Public event/journey logging entry points
   `- landing/LandingActivity.kt  Triggers periodic scheduling and manual one-time upload
```

## 15. Verification checklist

When changing analytics behavior, verify the following:

- The event is inserted into the `analytics` table with the intended `eventType`.
- The WorkManager input `Data` (`AnalyticsInputDataFactory`) carries the current `userId`/`role` for the batch-level `userAnalytics` object in the report - not per-row, since the table itself has no `userId`/`role` columns.
- Start and end times represent the intended workflow duration.
- The event constant is stable and consistently spelled.
- The generated report's `analytics` array contains the expected events, including `eventId`.
- The report filename lives under `analytics_reports/` and matches the timestamp/`userId` convention.
- Upload requests include `Authorization` and `client: mob`.
- A successful upload deletes the file.
- A failed upload leaves a recoverable JSON file and stops that run's remaining files.
- Database migrations are supplied for schema changes.
- The auth token still comes from `AuthTokenProvider.getToken()` at upload time, never from WorkManager's `Data`.
- The background-flush trigger (`UPLOAD_WORKER_FLUSH_NAME`, `KEEP` policy) still no-ops correctly when a flush is already pending/running.
