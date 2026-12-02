# ScheduledSyncWork Flow (with InProgress / status-check detail)

Covers `ScheduledSyncWork.doWork()` together with the relevant parts of
`OfflineSyncRepository` it calls into. Notification calls are omitted;
analytics events are shown only where they carry information the flow
itself does not (the request-id-superseded counter and the
assessment-history diagnostics).

```
                              +----------------------+
                              |   doWork() starts    |
                              +----------+-----------+
                                         |
                                         v
                       +-----------------------------------+
                       | STEP 1: getSyncStatus()            |
                       | (ScheduledSyncWork, local)          |
                       +-----------------------------------+
                                         |
                    read OFFLINE_SYNC_REQUEST_ID from prefs
                    (id of a batch posted by a PREVIOUS run
                     that never got confirmed)
                                         |
                    +--------------------+--------------------+
                    |                                         |
              no id stored                              id stored (uuid)
                    |                                         |
                    v                                         v
              return true                    repo.getSyncStatusForOffline(uuid)
           (nothing to check)                  [see "Status check" box below]
                    |                                         |
                    |                          +--------------+--------------+
                    |                          |                             |
                    |                     returns true                 returns false
                    |                    (resolved: synced,           (not resolved yet -
                    |                     failed, or reverted          server error /
                    |                     to NetworkError)             still InProgress /
                    |                          |                        exception)
                    |                          v                             |
                    |            OfflineUtils.clearSyncRequestIdIfOwned(uuid) |
                    |            - clears the pref ONLY if it still holds     |
                    |              uuid (a newer batch may have been posted   |
                    |              while these retries were sleeping)         |
                    |            - declined -> log                            |
                    |              OFFLINE_SYNC_REQUEST_ID_SUPERSEDED         |
                    |                          |                             |
                    |                          |                             v
                    |                          |                  retried up to 4 times,
                    |                          |                  10s delay between tries
                    |                          |                             |
                    |                          |                  +----------+----------+
                    |                          |                  |                     |
                    |                          |             attempt succeeds      all 4 attempts
                    |                          |             on a later try        exhausted, still
                    |                          |                  |                unresolved
                    |                          |                  v                     |
                    |                          |            (same as "returns true")    v
                    |                          |                  |         logScheduledSyncFailure
                    |                          |                  |          ("getSyncStatus")
                    |                          |                  |         Result.failure() --> END
                    +--------------------------+------------------+
                                         |
                                         v
                       +-----------------------------------+
                       | STEP 2: postLocalChanges()         |
                       | (ScheduledSyncWork, local)          |
                       +-----------------------------------+
                                         |
                     repo.postOfflineUnSyncedChangesWithMutex(AUTOMATIC)
                     [see "Posting local changes / InProgress" box below]
                                         |
                    +--------------------+--------------------+
                    |                                         |
           returns empty list                     returns [requestId]
        (nothing local to sync)               (new batch was just posted and
                    |                          marked InProgress - see below)
                    |                                         |
                    |                          delay(syncDelay = 10s)
                    |                                         |
                    |                          getSyncStatus() again - reads the
                    |                          id back from prefs (saved by the
                    |                          post itself); same 4x / 10s retry
                    |                          loop as Step 1
                    |                                         |
                    |                          +--------------+--------------+
                    |                          |                             |
                    |                     resolved (true)               not resolved
                    |                          |                        after 4 tries
                    |                          |                             |
                    |                          |                             v
                    |                          |            logScheduledSyncFailure
                    |                          |             ("postLocalChanges")
                    |                          |             Result.failure() --> END
                    +--------------------------+
                                         |
                                         v
                              delay(fetchDelay = 10s)
                                         |
                                         v
                       +-----------------------------------+
                       | STEP 3: fetchSyncedData()          |
                       | repo.fetchSyncedData(villageIds,   |
                       |   lastSyncedAt)                     |
                       | - deliberately does NOT clear       |
                       |   OFFLINE_SYNC_REQUEST_ID           |
                       +-----------------------------------+
                                         |
                    +--------------------+--------------------+
                    |                                         |
                 success                                    fail
                    |                                         |
                    v                                         v
             Result.success()                       logScheduledSyncFailure
                    |                                ("fetchSyncedData")
                    |                                Result.failure()
                    |                                         |
                    +--------------------+--------------------+
                                         v
                                        END


-----------------------------------------------------------------------
Posting local changes / where InProgress is set
(OfflineSyncRepository.postOfflineUnSyncedChanges)
-----------------------------------------------------------------------

  collect all unsynced households (with their members, PNC-nested),
  other unsynced members, other unsynced assessments, and all
  follow-up requests (each with its follow-up calls attached)
                    |
                    v
        all four lists empty? ----yes----> return emptyList()
                    |                  (nothing posted, no status change)
                   no
                    |
                    v
  log POST_OFFLINE_SYNC_TRIGGERED with per-entity counts + sync mode
                    |
                    v
  ensure every outbound household/member/assessment/follow-up has a
  txnId (backfill and persist if missing) - server-side dedupe
                    |
                    v
  build the sync request payload (requestId generated by
  OfflineUtils.getRequestObject())
                    |
                    v
  *** mark syncStatus = InProgress ***
  households, household members, assessments, follow-up requests.
  FollowUpCall is deliberately NOT marked - its isSynced flag is set
  only when fetchSyncedData() downloads confirmed data back.
  -- this happens BEFORE the network call, so a process death here
     still leaves the entities correctly marked InProgress
                    |
                    v
  save requestId to OFFLINE_SYNC_REQUEST_ID (commit = true, i.e.
  synchronously). This is done here once for every sync mode -
  callers no longer save it themselves.
                    |
                    v
  call apiHelper.postOfflineSync(request)
     - response body's own success flag is not trustworthy
     - a thrown exception here is swallowed: logged via Timber and
       as POST_OFFLINE_SYNC_API_EXCEPTION analytics. The InProgress
       marks + saved requestId already persisted are what let the
       status-check poll resolve things later
                    |
                    v
  return [requestId]


-----------------------------------------------------------------------
Status check (OfflineSyncRepository.getSyncStatusForOffline)
-----------------------------------------------------------------------

  call apiHelper.getOfflineSyncStatus(requestId)
                    |
        +-----------+-----------+-----------------+
        |                       |                 |
   HTTP not             exception thrown     successful
   successful                  |                  |
        |                      v                  v
        v            log GET_SYNC_STATUS_   read entityList from
   return false       API_EXCEPTION         response body
  (caller retries)    return false                |
                     (caller retries)  +----------+----------+
                                        |                     |
                                 entityList null        entityList has entries
                                 or empty                     |
                                        |                     v
                                        v        applyEntityStatuses():
                      log OFFLINE_SYNC_BATCH_     per entity -
                      UNKNOWN_TO_SERVER           - Success -> updateFhirId,
                                |                   syncStatus = Success
                                |                   (Assessment: also links its
                                |                    history row - see Key points)
                                v                 - Failed  -> updateFhirId
                      roomHelper.revertAllIn        (fhirId may be null),
                      ProgressToNetworkError()      syncStatus = Failed
                      - blanket revert of every   - InProgress -> leave as-is,
                        InProgress row; txnId       "not all synced yet"
                        dedupe makes a redundant          |
                        resubmission harmless            v
                                |                 any result that matched no
                                v                 local row is counted and
                          return true             reported once per batch as
                      ("resolved" - waiting       OFFLINE_SYNC_STATUS_NOT_APPLIED
                       longer cannot help)               |
                                                         v
                                                 return true if every entity
                                                 reached Success/Failed,
                                                 else false (caller keeps polling)
```

## Key points

- **When does an entity go `InProgress`?** Only inside
  `postOfflineUnSyncedChanges`, and only for entities that are actually
  about to be posted — right before the (fire-and-forget) call to
  `apiHelper.postOfflineSync`. Nothing is marked `InProgress` by
  `ScheduledSyncWork` itself. Follow-up *calls* are excluded; only
  households, members, assessments and follow-up requests are marked.
- **How does the status check resolve `InProgress`?**
  `getSyncStatusForOffline` calls `getOfflineSyncStatus(requestId)` and:
  - an empty/null `entityList` means the create never landed (the backend
    persists every entity as `InProgress` before the create responds, so a
    batch that reached the server always answers with a non-empty list) →
    `revertAllInProgressToNetworkError()` reverts **every** currently
    `InProgress` row, not just this batch's, and the call returns `true`
    because waiting longer cannot change the answer.
  - a populated `entityList` is applied per-entity by `applyEntityStatuses`
    (`Success`/`Failed` persisted via `updateFhirId`; `InProgress` entries
    are left alone and just prevent the overall result from being "all
    synced"). Terminal results that match no local row are counted and
    reported as `OFFLINE_SYNC_STATUS_NOT_APPLIED` — the shape of silent
    data loss.
- **A confirmed Assessment links its history row.** When `applyEntityStatuses`
  persists a `Success` for an Assessment, `linkAssessmentHistoryToEncounter`
  looks up the history row created at submit (by `localAssessmentId`) and,
  in one transaction:
  - stamps the status response's `fhirId` on it as `encounterId`, when no
    row holds that encounterId yet, so Step 3's history download matches it
    by encounterId rather than by visitDate;
  - deletes it, when the server's copy was already downloaded as a separate
    row, and after the commit logs `Assessment History Local Row Deleted`
    with both rows' ids and visit dates;
  - does nothing when the server's copy has already replaced it.
  A failure here is only logged; the status already applied stands. Within
  one run of this worker the status check (Steps 1 and 2) always comes
  before the download (Step 3), so the stamp case is the normal one. The
  delete case needs the download to land first, e.g. through the manual
  screen's "nothing to post" poller, which fetches without polling.
- **Unmatched history is reported on download.** In Step 3, if a downloaded
  history row matches no local row while the same member has a local row for
  that service that its server copy has not replaced (no encounterId, or a
  row created at submit whose stamped encounterId did not come down in this
  download), one `Assessment History Unmatched Local
  Row` event per download reports how many such server/local pairs there
  were and lists the first 10. A downloaded row can trigger it only once,
  since a later download of the same row matches it by encounterId.
- **Clearing the request id is ownership-checked.** Both pollers go through
  `OfflineUtils.clearSyncRequestIdIfOwned(id)`, which clears
  `OFFLINE_SYNC_REQUEST_ID` only while it still holds the id that was
  polled. A declined clear means a newer batch took the preference over
  while this poll was in flight, and is counted as
  `OFFLINE_SYNC_REQUEST_ID_SUPERSEDED`. `fetchSyncedData()` in Step 3
  deliberately clears nothing.
- **Polling shape:** both the pre-check (Step 1, for a leftover request
  id from a previous run) and the post-check (Step 2, for the batch just
  posted) call the same `getSyncStatus()` helper — up to 4 attempts, 10
  seconds apart — before giving up, logging `SCHEDULED_SYNC_FAILED` with
  the failing stage, and returning `Result.failure()`. Step 2 reads the id
  back from the preference, which `postOfflineUnSyncedChanges` wrote
  synchronously before posting.
- **Note:** `GetSyncStatusWorker` (the manual-sync poller) uses the same
  `getSyncStatusForOffline` + `clearSyncRequestIdIfOwned` pair but a much
  longer loop: 15 attempts, 45 seconds apart, and it bails immediately
  with a `failureReason` if the network drops.
