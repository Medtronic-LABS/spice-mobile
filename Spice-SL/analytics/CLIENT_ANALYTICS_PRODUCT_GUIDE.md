# Spice Mobile Analytics

## 1. Analytics flow

```text
Spice Mobile screen or workflow
              |
              v
Event / journey-step collection
              |
              v
Private local application storage
              |
              v
JSON report creation
              |
              v
Authenticated multipart upload
              |
              v
Client-approved storage and reporting platform
```

Collection and delivery are separated. A temporary analytics-service or network problem therefore does not require the user's current workflow to wait for an immediate server response.

## 2. Offline-first and session behavior

### 2.1 Offline collection

Spice Mobile is designed for locations where connectivity may be slow, intermittent, or temporarily unavailable. Analytics data is saved locally before delivery is attempted.

This design provides the following benefits:

- Collection can continue while the device is offline.
- Normal workflows are not dependent on immediate analytics-server availability.
- Events can be delivered in batches instead of one network request per action.
- Temporary network problems do not prevent local capture.

Analytics uses a dedicated local database. Generated reports are stored in a dedicated subfolder of the application's private internal-files area rather than a public download folder.

Storage usage depends on event volume, payload size, offline duration, and upload success. These factors should be monitored during pilot and production rollout.

### 2.2 Journey steps are recorded immediately

Earlier revisions of this document described a two-stage process where journey steps were collected separately and only converted into a report event during periodic session processing. **That intermediate stage no longer exists.** Each journey step (a screen becoming visible, a button press, a search, etc.) is written directly into the same local store as business events, at the moment it happens, tagged with the session ID active at that time.

```text
Journey step occurs
    -> saved immediately as its own record, tagged with the current session ID
    -> included in the next report as-is
    -> uploaded to the analytics service
```

Because each step is captured as a standalone record rather than assembled into one ordered list beforehand, the receiving platform is responsible for grouping steps by session ID and ordering them (by timestamp) if it needs to reconstruct a journey.

### 2.3 Session identifier naming

A single field name now carries the session identifier through the whole pipeline:

| Stage | Field | Meaning |
|---|---|---|
| Local device storage | `sessionId` | Groups events and journey steps on the device |
| Uploaded JSON | `sessionId` | Same identifier, carried through unchanged into the upload |

Earlier versions of this document described a field name change between local storage (`sessionId`) and the uploaded payload (`referenceId`). That distinction has been removed — the field is called `sessionId` at every stage now.

A new session ID is generated each time the app process starts, and again immediately after a logout step is recorded — so a fresh session ID always applies to whatever the user does next.

## 3. JSON report contract

### 3.1 Complete payload example

The following payload illustrates the current contract with representative business-event and journey-step entries. Transport headers and authorization data are excluded.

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
          "startTime": "2026-08-11 04:30:00",
          "endTime": "2026-08-11 04:32:15",
          "eventType": "rmnchAssessment",
          "isCompleted": "true",
          "exitReason": null,
          "apiId": null,
          "sessionId": "45aec0cf-6b26-4d56-a546-e69dfd9bfe0c",
          "userJourney": null,
          "deviceTimeZone": "Asia/Kolkata",
          "utcOffsetMinutes": 330
        },
        "createdAt": "2026-08-11 04:32:15",
        "sessionId": "45aec0cf-6b26-4d56-a546-e69dfd9bfe0c"
      },
      {
        "eventId": "cc780534-7736-427c-b4f9-200f2fcdfb3a",
        "eventType": "sessionTracking",
        "parameter": {
          "startTime": "2026-08-12 06:51:46",
          "endTime": null,
          "eventType": null,
          "isCompleted": null,
          "exitReason": null,
          "apiId": null,
          "sessionId": "cc780534-7736-427c-b4f9-200f2fcdfb3a",
          "userJourney": "HOME",
          "deviceTimeZone": "Asia/Kolkata",
          "utcOffsetMinutes": 330
        },
        "createdAt": "2026-08-12 06:51:46",
        "sessionId": "cc780534-7736-427c-b4f9-200f2fcdfb3a"
      }
    ]
  }
}
```

### 3.2 Payload interpretation

| JSON field | Meaning |
|---|---|
| `deviceDetails` | Application and Android environment that generated the report |
| `userAnalytics.userId` | Application user ID for this report |
| `userAnalytics.role` | User role at the time of collection |
| `userAnalytics.lastSyncDate` | Combined last-sync watermark (min of the four entity download times). `"--"` if none has been recorded |
| `userAnalytics.householdsLastSyncDate` | Last successful households download. `"--"` if none has been recorded |
| `userAnalytics.membersLastSyncDate` | Last successful members download. `"--"` if none has been recorded |
| `userAnalytics.pregnancyInfoLastSyncDate` | Last successful pregnancy-info download. `"--"` if none has been recorded |
| `userAnalytics.followUpsLastSyncDate` | Last successful follow-ups download. `"--"` if none has been recorded |
| `userAnalytics.analytics[]` | A **flat, chronologically ordered** list mixing business events and journey steps together |
| `analytics[].eventId` | A stable identifier generated once when the event was first recorded on the device — intended as a future deduplication key if the same report is ever received more than once |
| `analytics[].eventType` | The event or journey-step name (business events use their own name; journey steps use `sessionTracking`) |
| `analytics[].parameter` | The event-specific payload — for business events, workflow details; for journey steps, the step name |
| `analytics[].createdAt` | UTC time the record was created on the device, `2026-09-01 07:59:18` |
| `analytics[].sessionId` | Session ID active when the record was created |
| `parameter.startTime`, `parameter.endTime` | UTC workflow times, same shape as `createdAt`. A journey step may leave `endTime` null |
| `parameter.deviceTimeZone` | IANA zone id captured when the event was saved, such as `Asia/Kolkata` |
| `parameter.utcOffsetMinutes` | Minutes east of UTC at that same moment. India is `330`. New York standard time is `-300` |
| `parameter.isCompleted` | Whether the workflow was completed (business events only) |
| `parameter.exitReason` | Reason an incomplete workflow was left, when supplied |
| `parameter.userJourney` | For a journey-step record: the step name as a plain string. User ID and role aren't repeated here — the device has one logged-in user at a time, and that identity is already carried once at the report level (`userAnalytics.userId`/`role`) |

Multiple business events of the same type appear as separate entries in `analytics[]`, each with its own `eventId` — they are not grouped into an array under a shared key.

New events store `createdAt`, `startTime`, and `endTime` as UTC in `yyyy-MM-dd HH:mm:ss` (`2026-09-01 07:59:18`). In the sample, `04:30` UTC is 10:00 in `Asia/Kolkata`. `deviceTimeZone` and `utcOffsetMinutes` are captured once, when the event is saved. A later change of the phone zone does not rewrite them. A positive offset is east of UTC.

Report-level last-sync fields (`lastSyncDate`, `householdsLastSyncDate`, `membersLastSyncDate`, `pregnancyInfoLastSyncDate`, `followUpsLastSyncDate`) stay in offset form (`2026-08-19T03:34:25+00:00`).

Rows saved before this change can appear in the same file. An old `createdAt` of `yyyy-MM-dd HH:mm:ss` is also UTC. An old `startTime` or `endTime` of that same shape is the phone's wall clock with no zone, so it must not be shifted by `+05:30`. Digits that are not ASCII, including Bengali digits, cannot be read. The app uploads those rows as they were saved. The backend marks rows it already stored when it sees non-ASCII digits or rows without `deviceTimeZone` / `utcOffsetMinutes`.

The receiving platform should normalize timestamps before calculating durations or comparing events across time zones, and should group `analytics[]` entries by `sessionId` if it needs to reconstruct an ordered journey.

## 4. Report delivery

### 4.1 Scheduling

The application schedules analytics delivery every **15 minutes** (previously 60 minutes). Android determines the exact execution time based on system and network conditions, so delivery may not occur at the exact scheduled minute. Every app open also refreshes the schedule's authorization and configuration in place, without interrupting a delivery that's already in progress.

In addition to that fixed schedule, delivery is also triggered opportunistically whenever the user sends the app to the background - so in the common case, data reaches the server soon after the user finishes a session rather than waiting for the next 15-minute tick. This is purely additive: if a delivery attempt is already in progress, the extra trigger is simply skipped rather than starting a duplicate one.

### 4.2 Network request

Each report is sent as a JSON file using a multipart HTTP request.

| Request detail | Current behavior |
|---|---|
| Method | `POST` |
| Endpoint | `spice-service/in-app-analytics/upload-file` |
| Multipart field | `file` |
| File media type | `application/json` |
| Authorization | Supplied by the authenticated application session |
| Client header | `client: mob` |
| Network condition | Connected network required |

### 4.3 Success, failure, and retry

- A successfully uploaded report file is removed from local storage immediately.
- The locally stored events behind a report are cleared from the device as soon as that report file is written — successfully or not — so a failed upload never leaves those events "stuck"; the written file itself becomes the sole retry artifact.
- Each report file gets one upload attempt per delivery run. A failed attempt is retried on a later scheduled run, using Android's standard exponential backoff (an increasing wait before the next attempt, capped at a few hours) rather than immediate repeated retries.
- A failure for one report file stops later report files from being attempted during that same run; they are picked up on the next run.

This retained-file approach supports intermittent connectivity. Deployments requiring stronger delivery guarantees should add monitoring for report age, retry count, failed delivery, and local queue growth.

## 5. Frequently asked questions

### Does analytics require continuous internet access?

No. Events and journey steps are saved locally first and delivered later when network conditions allow.

### Does analytics interrupt normal work when the receiving service is unavailable?

Collection is separated from delivery. A temporary service outage does not require each user action to wait for a live analytics request, and cannot crash or block the app — local logging failures are caught and swallowed on-device.

### How often is delivery scheduled?

Every 15 minutes in the current application. Android controls the exact execution time, and opening the app refreshes the schedule's configuration without disrupting an in-progress delivery. Delivery is also triggered when the app is sent to the background, so most sessions upload sooner than the next 15-minute tick in practice.

### Are user journeys uploaded?

Yes. Each journey step is saved and uploaded as its own record, tagged with a session ID, rather than being pre-assembled into one ordered list on the device. The receiving platform groups and orders steps by session ID if a reconstructed journey is needed.

### Where is the session ID in the JSON?

It is `sessionId`, both on the local device and in the uploaded payload — the same field name at every stage.

### What happens after successful delivery?

The corresponding report file is removed from private local storage.

### What happens if delivery fails?

The report file remains locally and is retried on a later scheduled run. Production deployments should monitor undelivered report age and queue size.

### Can duplicate reports appear on the receiving platform?

It's possible in rare edge cases (e.g. the app process is killed between a successful upload and the local file being deleted). Each event carries a stable `eventId`, generated once on the device, specifically so a receiving platform can deduplicate on that field if this matters for a given deployment. No backend currently implements this deduplication — it is available for the receiving platform to use.

### Does the solution include dashboards?

No. It provides a structured data feed. Dashboards and KPI calculations are implemented in the selected reporting platform.

### Can analytics be customized?

Yes. Events and parameters can be extended for agreed client requirements, subject to measurement and data-governance approval.

## 6. Conclusion

Spice Mobile Analytics provides an offline-first foundation for understanding application adoption, workflow performance, and user navigation. Its value is strongest when paired with a governed event dictionary, clear KPI definitions, reliable delivery monitoring, and a client-approved reporting platform.
