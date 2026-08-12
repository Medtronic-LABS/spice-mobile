# Spice Analytics Module

## 1. Purpose

The `analytics` module is an offline-first Android library used by Spice Mobile to record application events and user journeys. Data is written to a local Room database, assembled into JSON report files, and uploaded to the analytics backend by WorkManager.

The module supports two related kinds of tracking:

1. **Business events** — completed or abandoned workflows such as registrations, assessments, medical reviews, searches, calls, and API-related actions.
2. **Session journeys** — ordered screen and UI-action histories such as opening a screen, pressing a button, applying a filter, navigating home, or logging out.

The module is included in the project through:

```kotlin
// settings.gradle.kts
include(":analytics")

// app/build.gradle.kts
implementation(project(":analytics"))
```

## 2. High-level architecture

```text
Activity / Fragment / ViewModel
             |
             v
       BaseViewModel
       /           \
      v             v
Business event   Journey entry
      |             |
      v             v
 analytics       userJourneyAnalytics
 Room table         Room table
      ^             |
      |             v
      +---- Session aggregation
             |
             v
       WorkManager UploadWorker
             |
             v
      JSON report in app storage
             |
             v
      Multipart analytics API
```

### Main components

| Component | Responsibility |
|---|---|
| `BaseViewModel` | Main application-facing API for logging events and user journeys |
| `UserDetail` | Process-wide mutable analytics context: user, role, session, version, and timing |
| `AnalyticsUtils` | Builds standard payloads, handles JSON conversion, timestamps, and session-event creation |
| `AnalyticsRepository` | Provides suspend functions for Room reads, inserts, and deletes |
| `AnalyticsDao` | Defines database operations |
| `AnalyticsDatabase` | Creates the standalone `mdt_analytics_db` Room database |
| `SpiceBaseApplication` | Creates and rotates journey sessions and aggregates old journeys |
| `UploadWorker` | Builds report files, uploads them, and manages uploaded files |
| `RetrofitHelper` / `ApiService` | Configures and invokes the analytics upload endpoint |
| `AnalyticsDefinedParams` | Central catalog of event names, payload keys, and network keys |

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

`BaseViewModel` uses field injection for this repository, while `SpiceBaseApplication` receives its own injected instance. `UploadWorker` directly constructs a repository using its application context.

### 4.2 User and application context

`UserDetail` contains the current in-memory analytics context:

| Field | Meaning |
|---|---|
| `userId` | Logged-in user identifier |
| `role` | Logged-in user's role |
| `appVersion` | Application version included in reports |
| `startDateTime` | Start time used by the current screen or workflow |
| `referenceId` | UUID representing a journey session |
| `eventName` | Temporarily selected event name for some workflows |
| `userJourney` | Optional in-memory journey collection; currently not central to persistence |

Before `BaseViewModel` records an event, it refreshes the user ID and role from `SecuredPreference`. Activities also set `startDateTime` when an analytics-enabled flow starts.

The app version is initialized from package/build information during login and landing-screen setup.

## 5. Business-event flow

The common entry point is `BaseViewModel.setAnalyticsData()`:

```kotlin
viewModel.setAnalyticsData(
    startDate = UserDetail.startDateTime,
    eventType = AnalyticsDefinedParams.RMNCHAssessment,
    eventName = AnalyticsDefinedParams.AssessmentCreation,
    exitReason = null,
    isCompleted = true,
)
```

Runtime sequence:

1. The screen captures a workflow start time.
2. The screen or ViewModel calls `setAnalyticsData()`.
3. `BaseViewModel` refreshes `UserDetail.userId`, `role`, and the global timestamp.
4. `AnalyticsUtils.createEventParameter()` creates a standard parameter map.
5. The current local time becomes `endTime`.
6. `AnalyticsRepository.logEvent()` serializes the parameter map with Gson.
7. An `Analytics` row is inserted into the `analytics` table.

### Standard business-event payload

```json
{
  "startTime": "2026-08-11 10:00:00",
  "endTime": "2026-08-11 10:02:15",
  "eventType": "rmnchAssessment",
  "isCompleted": "true",
  "exitReason": null,
  "apiId": null,
  "referenceId": null,
  "userJourney": null
}
```

Notes:

- Date/time strings use `yyyy-MM-dd HH:mm:ss`.
- `startTime` and `endTime` use device local time in event payloads.
- The entity's `createdAt` and `updateAt` fields use UTC.
- `isCompleted` is stored as a string (`"true"` or `"false"`), not a JSON boolean.
- Optional keys are retained with `null` values.
- The method's `eventName` becomes the database/export grouping key called `eventType` in the entity.
- The optional payload-level `eventType` describes the sub-flow or workflow category.

### Follow-up event flow

`BaseViewModel.setAnalyticsFollowUpData()` records follow-up calls under the `myPatient` analytics event. Its payload contains:

```json
{
  "followUpId": 123,
  "patientID": "patient-id",
  "callStatus": "SUCCESSFUL",
  "patientStatus": "ACTIVE",
  "unSuccessFullReason": null,
  "startTime": "2026-08-11 10:00:00",
  "endTime": "2026-08-11 10:05:00"
}
```

## 6. User-journey and session flow

> **Upload behavior:** `UserJourneyAnalytics` rows are never uploaded directly. `UploadWorker` reads only the `analytics` table. Journey rows must first be grouped and converted into an `Analytics` row whose event type is `sessionTracking`.

### 6.1 Recording journey entries

Screens record journey steps through:

```kotlin
viewModel.setUserJourney(AnalyticsDefinedParams.HOUSEHOLDS)
viewModel.setUserJourney(AnalyticsDefinedParams.SEARCHBUTTONTRIGGERED)
viewModel.setUserJourney(AnalyticsDefinedParams.SUBMITBUTTONTRIGGERED)
```

`setUserJourney()` performs the following actions on the ViewModel's I/O dispatcher:

1. Refreshes the user ID, role, and timestamp.
2. Reads the current session UUID from `UserDetail.referenceId`.
3. Inserts one `UserJourneyAnalytics` row.
4. If the action is `logout`, creates a new in-memory session UUID after inserting the logout entry.

Every journey row contains:

- User ID
- User role
- Session UUID
- Journey step/event name
- Step timestamp

### 6.2 Creating and rotating sessions

`SpiceBaseApplication` manages journey sessions.

On application startup:

- If no session preference exists, it creates a UUID and saves it under the `referenceId` key.
- If a session preference already exists, it processes stored journey entries and rotates to a new UUID.

The application also tracks foreground/background transitions. If the app returns to the foreground after being in the background for at least two minutes, it processes stored journeys and starts a new session.

### 6.3 Converting journeys to analytics events

During session processing:

1. All `userJourneyAnalytics` rows are loaded.
2. Rows are grouped by `sessionId`.
3. Each group is converted to a list of `ScreenDetails`.
4. A new event named `sessionTracking` is inserted into the `analytics` table.
5. The session UUID is placed in the payload's `referenceId`.
6. The ordered journey list is placed in `userJourney`.
7. Old journey rows are deleted.

The current active session is therefore not guaranteed to appear in the next periodic upload. If the app remains continuously in the foreground, `UploadWorker` may run before session conversion. The journey becomes eligible for upload only after conversion occurs during eligible startup processing or after the app returns from at least two minutes in the background.

Example session payload:

```json
{
  "startTime": null,
  "endTime": null,
  "eventType": null,
  "isCompleted": null,
  "exitReason": null,
  "apiId": null,
  "referenceId": "45aec0cf-6b26-4d56-a546-e69dfd9bfe0c",
  "userJourney": [
    {
      "userJourney": "Household List Screen",
      "startTime": "2026-08-11 10:00:00",
      "userID": "123",
      "userRole": "Nurse"
    },
    {
      "userJourney": "Search Button Triggered",
      "startTime": "2026-08-11 10:00:10",
      "userID": "123",
      "userRole": "Nurse"
    }
  ]
}
```

## 7. Local persistence

Analytics uses a standalone Room database:

```text
Database name: mdt_analytics_db
Schema version: 1
```

### 7.1 `analytics` table

| Column | Type/behavior | Description |
|---|---|---|
| `id` | Auto-generated primary key | Local row ID |
| `userId` | String | User who generated the event |
| `role` | String | User role at event time |
| `eventType` | String | Top-level event name used for report grouping |
| `parameter` | JSON string | Event-specific payload |
| `referenceId` | Nullable string | Entity-level reference; currently not populated by repository logging |
| `lastSyncDate` | Nullable string | Last known server synchronization date |
| `createdAt` | UTC string | Entity creation time |
| `updateAt` | UTC string | Entity update time |

### 7.2 `userJourneyAnalytics` table

| Column | Type/behavior | Description |
|---|---|---|
| `id` | Auto-generated primary key | Local row ID |
| `userId` | String | User who performed the step |
| `sessionId` | String | Journey-session UUID |
| `userJourney` | String | Screen or UI action name |
| `startTime` | Nullable string | Local timestamp for the step |
| `userRole` | Nullable string | User role at the time of the step |

Room inserts use `OnConflictStrategy.REPLACE`. With auto-generated IDs, ordinary logging produces new rows.

## 8. Report-generation flow

`UploadWorker.getAllAnalyticsData()` builds the export model:

1. Reads all rows from `analytics`.
2. Groups rows by `userId`.
3. Selects a role from the first row in each user group.
4. Selects the maximum `lastSyncDate` value for the group.
5. Groups remaining rows by their entity-level `eventType`.
6. Parses each stored `parameter` JSON string back into a JSON element.
7. Moves `sessionTracking` events into a dedicated list.
8. Adds application and device details.

The export model is:

```text
AnalyticsData
|- deviceDetails
|  |- appVersion
|  |- deviceName
|  `- apiVersion
`- userAnalytics[]
   |- id (user ID)
   |- role
   |- lastSyncDate
   |- analytics { eventName: [payloads] }
   `- sessionTracking [payloads]
```

### Example report

```json
{
    "deviceDetails": {
        "apiVersion": 37,
        "appVersion": "1.3.0",
        "deviceName": "sdk_gphone16k_arm64"
    },
    "userAnalytics": [
        {
            "analytics": {
                "assessmentCreation": [
                    {
                        "startTime": "2026-08-11 10:00:00",
                        "endTime": "2026-08-11 10:02:15",
                        "eventType": "rmnchAssessment",
                        "isCompleted": "true",
                        "exitReason": null,
                        "apiId": null,
                        "referenceId": null,
                        "userJourney": null
                    }
                ]
            },
            "id": "407",
            "lastSyncDate": "2026-08-12T06:51:56+00:00",
            "role": "SHASTIYA_KORMI",
            "sessionTracking": [
                {
                    "referenceId": "cc780534-7736-427c-b4f9-200f2fcdfb3a",
                    "userJourney": [
                        {
                            "startTime": "2026-08-12 12:21:46",
                            "userID": "407",
                            "userJourney": "HOME",
                            "userRole": "SHASTIYA_KORMI"
                        }
                    ]
                }
            ]
        }
    ]
}
```

### Report storage and filename

Reports are written to the application's private internal-files directory using `Context.openFileOutput()`.

Filename format:

```text
yyyy_MM_dd_HH_mm_ss_<joined-user-ids>_analytics.json
```

Example:

```text
2026_08_11_10_30_00_123_456_analytics.json
```

The timestamp in the filename uses UTC.

## 9. Upload scheduling

`LandingActivity` schedules analytics uploads after the authenticated landing screen is initialized.

### Periodic upload

```text
Worker: UploadWorker
Unique name: UploadWorker
Interval: 60 minutes
Network constraint: CONNECTED
Existing-work policy: REPLACE
Initial delay: 0 seconds
```

The worker input contains:

- Base URL
- Build configuration
- Current authorization token

Because the unique-work policy is `REPLACE`, opening/recreating `LandingActivity` replaces the existing periodic request with a newly configured request.

### Manual upload

Non-production environments expose an upload-log click action. It creates a one-time `UploadWorker` request with the same network constraint and input data.

## 10. Network upload

The worker searches the app's internal-files directory for every filename containing:

```text
_analytics.json
```

Each file is uploaded as multipart form data.

```http
POST {baseUrl}/spice-service/in-app-analytics/upload-file
Authorization: <token>
client: mob
Content-Type: multipart/form-data
```

Multipart field:

```text
name: file
media type: application/json
```

### Retry and cleanup behavior

- An unsuccessful HTTP response is retried immediately up to three times.
- On a successful HTTP response, the uploaded JSON file is deleted.
- After a report file has been created and upload processing returns, all rows in the `analytics` table are deleted.
- If upload fails, the JSON file normally remains in internal storage for a future run.
- After three unsuccessful responses for one file, the worker stops processing later files during that run.
- The worker returns `Result.success()` regardless of upload outcome.

## 11. Event catalog

`AnalyticsDefinedParams` is the central event/key catalog. It includes event names for areas such as:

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
    exitReason = AnalyticsDefinedParams.BackButtonClicked,
    isCompleted = false,
)
```

### 12.4 Direct repository usage

For payloads not supported by `BaseViewModel`, construct a parameter map and log it on an I/O coroutine:

```kotlin
val parameter = mapOf(
    "startTime" to AnalyticsUtils.getCurrentDateTimeInLocalTime(),
    "customValue" to value,
)

analyticsRepository.logEvent(
    eventType = AnalyticsDefinedParams.MY_NEW_EVENT,
    parameter = parameter,
    lastSyncDate = lastSyncDate,
)
```

The calling code must ensure that `UserDetail.userId` and `UserDetail.role` are populated before using this overload.

## 13. Operational considerations and known limitations

### WorkManager result handling

`UploadWorker.doWork()` always returns `Result.success()`. Exceptions are printed or caught internally, so WorkManager does not apply backoff or retry the job based on failures. Persistence of the JSON file is the current retry mechanism.

### Database-to-file handoff

Room rows are deleted after report generation and upload processing returns, even when not every file was uploaded successfully. The retained report file therefore becomes the only local copy of those events.

### Exception retry behavior

The explicit three-attempt loop handles non-successful HTTP responses. A thrown network exception exits that file's upload attempt through the surrounding catch and does not run all three attempts.

### Mutable global state

`UserDetail` is a mutable singleton. Its values are process-local and can be empty after process recreation until the app repopulates them. Concurrent operations can also overwrite shared fields such as `startDateTime` and `eventName`.

### Logging

The analytics Retrofit client enables OkHttp `BODY` logging for all build configurations. Analytics file contents may therefore be written to device logs unless logging is restricted at runtime.

### Date handling

Dates are stored as formatted strings without an explicit offset in the value. Event payloads use local time, while entity timestamps and report filenames use UTC. `lastSyncDate` selection uses string comparison and therefore assumes a consistent, lexicographically sortable format.

### Session lifecycle

A session is rotated after at least two minutes in the background, but the previous session ID remains in preferences until application code processes it. Journey entries depend on the in-memory `UserDetail.referenceId` being initialized correctly.

### Schema migrations

The database is version 1 and does not configure a migration or destructive fallback. Any schema change must add a Room migration before increasing the version.

### Event naming consistency

The event catalog contains different capitalization and spacing conventions. Since the report groups events by exact string value, spelling or capitalization differences produce separate analytics groups.

### README compatibility

The older module README refers to a public `AnalyticsRepository.generateAnalyticsReport()` function. Report generation now exists privately inside `UploadWorker`; callers should schedule the worker instead.

## 14. File map

```text
analytics/
|- README.md
|- ANALYTICS_DOCUMENTATION.md
|- build.gradle.kts
`- src/main/java/org/medtroniclabs/uhis/app/analytics/
   |- db/
   |  |- AnalyticsDao.kt
   |  |- AnalyticsDatabase.kt
   |  `- AnalyticsRepository.kt
   |- model/
   |  |- Analytics.kt
   |  |- AnalyticsData.kt
   |  |- UserDetail.kt
   |  `- UserJourneyAnalytics.kt
   |- network/
   |  |- ApiService.kt
   |  `- RetrofitHelper.kt
   |- upload/
   |  `- UploadWorker.kt
   `- utils/
      |- AnalyticsDefinedParams.kt
      `- AnalyticsUtils.kt
```

Application integration points:

```text
app/src/main/java/org/medtroniclabs/uhis/
|- SpiceBaseApplication.kt        Session creation and aggregation
|- di/AppModule.kt                Repository dependency injection
`- ui/
   |- BaseActivity.kt             Common workflow start timestamp
   |- BaseViewModel.kt            Public event/journey logging entry points
   `- landing/LandingActivity.kt  Periodic and manual upload scheduling
```

## 15. Verification checklist

When changing analytics behavior, verify the following:

- The event is inserted into the intended Room table.
- User ID and role are populated.
- Start and end times represent the intended workflow duration.
- The event constant is stable and consistently spelled.
- Session journeys retain their expected order.
- The generated JSON separates `analytics` and `sessionTracking` correctly.
- The report filename matches `_analytics.json` filtering.
- Upload requests include `Authorization` and `client: mob`.
- A successful upload deletes the file.
- A failed upload leaves a recoverable JSON file.
- Database migrations are supplied for schema changes.
