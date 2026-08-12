# Spice Mobile Analytics

## 1. Analytics flow

```text
Spice Mobile screen or workflow
              |
              v
Event / journey collection
              |
              v
Private local application storage
              |
              v
Session finalization and JSON report creation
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

Analytics uses a dedicated local database. Generated reports are stored in the application's private internal-files area rather than a public download folder.

Storage usage depends on event volume, payload size, offline duration, and upload success. These factors should be monitored during pilot and production rollout.

### 2.2 Journey finalization

User journeys require an additional step before they can be included in a report.

```text
Journey steps stored locally
    -> grouped by session
    -> converted to a sessionTracking event
    -> included in a JSON report
    -> uploaded to the analytics service
```

Raw journey rows are not uploaded directly. The application first groups them by session and converts each group into a finalized `sessionTracking` event.

Session processing currently occurs during eligible application-start processing or when the application returns to the foreground after being in the background for at least two minutes.

An active journey is therefore not guaranteed to appear in the next scheduled report. If the app remains continuously in the foreground, report delivery may run before the current journey has been finalized. The journey becomes eligible after session processing and is delivered in a later successful upload.

### 2.3 Session identifier naming

The same session identifier has different field names at two stages:

| Stage | Field | Meaning |
|---|---|---|
| Local journey database | `sessionId` | Groups journey steps on the device |
| Uploaded JSON | `referenceId` | Identifies the finalized journey session |

The current exported contract does not contain a separate `sessionId` property. Within `sessionTracking`, `referenceId` is the session ID.

## 3. JSON report contract

### 3.1 Complete payload example

The following payload is based on a Spice Mobile development upload. It retains the captured device, user, and session data and adds a representative workflow event to demonstrate the complete contract. Transport headers and authorization data are excluded.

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

### 3.2 Payload interpretation

| JSON field | Meaning |
|---|---|
| `deviceDetails` | Application and Android environment that generated the report |
| `userAnalytics[].id` | Application user ID |
| `userAnalytics[].role` | User role at the time of collection |
| `analytics` | Standard workflow events grouped by event name |
| `assessmentCreation` | Event name; its value is an array of matching event payloads |
| `eventType` | Related workflow or sub-flow |
| `startTime`, `endTime` | Event timestamps used to estimate workflow duration |
| `isCompleted` | Whether the workflow was completed |
| `exitReason` | Reason an incomplete workflow was left, when supplied |
| `referenceId` in a standard event | Optional event-level reference; it is null in this example |
| `sessionTracking` | Finalized user-journey sessions |
| `sessionTracking[].referenceId` | Session ID for the enclosed journey |
| `userJourney` | Ordered screens and actions recorded in the session |

The session ID in this example is:

```text
cc780534-7736-427c-b4f9-200f2fcdfb3a
```

Multiple occurrences of the same event are appended to its event array. Different event names appear as separate keys inside `analytics`.

The `referenceId` inside a standard workflow event is separate from `sessionTracking[].referenceId`. For a finalized journey, the latter is the session ID.

Event and journey timestamps use device-local formatted time, while `lastSyncDate` may include a UTC offset. The receiving platform should normalize timestamps before calculating durations or comparing events across time zones.

## 4. Report delivery

### 4.1 Scheduling

The current application schedules analytics delivery every 60 minutes. Android determines the exact execution time based on system and network conditions, so delivery may not occur at the exact scheduled minute.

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

- A successfully uploaded report file is removed from local storage.
- A request that receives an unsuccessful HTTP response is attempted up to three times during the current background run.
- A report that is not successfully delivered generally remains locally for a future attempt.
- A failure for one report can stop later reports from being attempted during that run.

This retained-file approach supports intermittent connectivity. Deployments requiring stronger delivery guarantees should add monitoring for report age, retry count, failed delivery, and local queue growth.

## 5. Frequently asked questions

### Does analytics require continuous internet access?

No. Selected events and journey steps are saved locally first and delivered later when network conditions allow.

### Does analytics interrupt normal work when the receiving service is unavailable?

Collection is separated from delivery. A temporary service outage does not require each user action to wait for a live analytics request.

### How often is delivery scheduled?

Every 60 minutes in the current application. Android controls the exact execution time.

### Are user journeys uploaded?

Yes, after finalization. Journey steps are grouped by session and converted into `sessionTracking` events. Raw journey rows are not directly uploaded.

### Where is the session ID in the JSON?

It is stored as `sessionTracking[].referenceId`. The local field is called `sessionId`, but the exported field is called `referenceId`.

### Will the current active journey appear in the next upload?

Not always. The journey must first be finalized by session processing and may therefore appear in a later successful report.

### What happens after successful delivery?

The corresponding report file is removed from private local storage.

### What happens if delivery fails?

The report generally remains locally for a future attempt. Production deployments should monitor undelivered report age and queue size.

### Does the solution include dashboards?

No. It provides a structured data feed. Dashboards and KPI calculations are implemented in the selected reporting platform.

### Can analytics be customized?

Yes. Events and parameters can be extended for agreed client requirements, subject to measurement and data-governance approval.

## 6. Conclusion

Spice Mobile Analytics provides an offline-first foundation for understanding application adoption, workflow performance, and user navigation. Its value is strongest when paired with a governed event dictionary, clear KPI definitions, reliable delivery monitoring, and a client-approved reporting platform.
