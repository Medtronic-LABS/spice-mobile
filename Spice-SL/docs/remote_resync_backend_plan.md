# Remote re-download via resync token — backend plan

Status: **proposal, not implemented.** This is the backend half of [`full_redownload_plan.md`](full_redownload_plan.md), which covers the app. All paths below are in `spice-platform`.

## What the backend has to do

1. **Store** a resync token and scope for the user, set by a support/admin action, in a new `user_resync_request` table. A reset can be created frozen, for a data correction (see the data correction section). Each new entry deactivates the user's previous one, so the active row is the user's current state and the inactive rows are its history.
2. **Return** the active row's values on every login.
3. **Optionally clear** the user's pre-generated first-sync slices, so the device's full fetch is assembled live. That happens when a reset that isn't frozen is triggered, and when a frozen one is released. Slices aren't always generated (serving is behind `app.pre-sync.serve-enabled`, default `false`), so both calls take a parameter for this.
4. **Optionally revoke** the user's auth tokens, so the relogin happens on the next API call rather than at the next natural expiry (1–2 days).
5. **Accept and log** `resyncToken` and `resyncScope` on the offline-sync fetch requests, so support can see which devices have applied the reset.

The token is never cleared by the backend. Every login keeps returning the user's current token; the device acts only when it differs from the one it last applied.

Scope is a single value: `HOUSEHOLDS`, `MEMBERS` or `ASSESSMENT_HISTORY`. The device resets everything below it. The backend only stores and returns it.

## Existing code this builds on

| Piece | Where | What it does today |
| --- | --- | --- |
| Login response | auth-service `AuthenticationSuccess.onAuthenticationSuccess` → `getLoggedInUser()` | `ModelMapper` maps the authenticated `User` (the principal, loaded from the DB at login) onto `UserContextDTO`. That one object is written out as the JSON body and, in `responseHeaderUser`, put into the JWT as the `USER_DATA` claim |
| Request user context | auth-service `AuthenticationValidation.validateAspect`; common-service `AuthenticationFilter` | decodes `USER_DATA` from the JWT into `UserContextDTO`, and rejects the token if its Redis login key is gone. So every service's `UserContextHolder` holds the login-time snapshot, valid until the token is revoked or expires |
| User-scoped tables | e.g. `user_division` (`V2026_07_21_002__CREATE_USER_DIVISION_TABLE.sql`, common-service `UserDivision`) | `user_id`, `created_by`, `updated_by`, `created_at`, `updated_at`, `is_active`, `is_deleted`; entity in common-service `model/entity` |
| Token revocation | user-service `UserServiceImpl.deleteUserTokenByUserName(username, userId)`; auth-service `POST /remove-token/{username}/{userId}` | deactivates every active `UserToken` and deletes the Redis session keys, logging out all of the user's devices |
| user-service → offline-service | user-service `apiinterface/OfflineServiceApiInterface` (Feign) | already calls `POST /offline-sync/user-log` |
| Pre-generated slices | offline-service `PreSyncFile`, `PreSyncFileRepository`, `OfflineSyncServiceImpl.servePreGeneratedSlice` / `storePreSyncPayload` / `PreSyncScheduler` | per (username, collection) row; served only when `lastSyncTime == null` and the row is not deleted |
| Fetch request | offline-service `common/dto/RequestDTO.java` | flat `@Data` class; unknown JSON fields are dropped |
| Request log | offline-service `OfflineSyncLog`, `logOfflineSync(request, methodName)` | stores the whole request as `request_data` (jsonb), plus `device_id`, `last_sync_time`, `method_name`, `status` |
| API permissions | `api_role_permission` rows added by Flyway (e.g. `V2026_10_12_000__ADD_SS_REMOVE_BY_KORMI_API_PERMISSION.sql`) | every new endpoint needs a row |

### Why a separate table, not columns on `user`

- **No lost updates.** `User` has no `@Version` and no `@DynamicUpdate`, so every save writes every column from the copy it loaded. Columns on `user` could be put back to their old values by any save that loaded the user just before the trigger and wrote just after, e.g. a login's `lastLoggedIn` update in `AuthenticationSuccess.responseHeaderUser`. No user update path touches the new table.
- **History.** Each trigger, freeze and release is its own row, with who made it (`created_by`) and when (`created_at`). The row that replaced it shows when it stopped applying (`updated_at`).

### Why soft-deleting the slice rows is enough

- **Serve path:** `servePreGeneratedSlice` looks up `findByUsernameAndCollectionAndIsDeletedFalse`. A deleted row means no file, so the request falls through to live assembly.
- **Nightly job:** `refreshSlice` uses the same lookup, so `existing` is null, and `requiresFullRebuild(null, …)` returns true. The next run rebuilds the slice in full instead of merging a delta onto the old snapshot.
- **Revival:** `storePreSyncPayload` loads with `findByUsernameAndCollection` (deleted rows included) and sets `deleted = false`. Whichever comes first, a live fetch (`persistPreGeneratedSliceAsync`) or the nightly job, writes a fresh file and revives the row. The unique index on (username, collection) is respected.

The old S3 objects are left alone; the next store overwrites or replaces the key.

## Changes

### 1. Schema (user-service Flyway)

New migration, e.g. `V2026_10_30_000__CREATE_USER_RESYNC_REQUEST_TABLE.sql`:

```sql
-- Remote resync: each row is one reset for a user's devices. Its token and scope make the devices
-- delete part of their synced data and download it again. While is_frozen is set, the user's logins
-- stop instead, so the data can be corrected first; the trigger sets it and the freeze-status API
-- switches it on the row itself. Saving a new row deactivates the user's previous one, so the
-- active row is the user's current state; every login returns it, and a device acts only when its
-- token differs from the last one it applied.

CREATE TABLE user_resync_request (
  id BIGSERIAL PRIMARY KEY,
  user_id BIGINT NOT NULL,
  resync_token VARCHAR(64),
  resync_scope VARCHAR(32),
  is_frozen BOOLEAN NOT NULL DEFAULT false,
  created_by BIGINT,
  updated_by BIGINT,
  created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
  is_active BOOLEAN DEFAULT true,
  is_deleted BOOLEAN DEFAULT false,
  CONSTRAINT user_resync_request_user_fk FOREIGN KEY (user_id) REFERENCES "user"(id)
);

-- At most one active row per user; also makes a second concurrent trigger for the same user fail
-- instead of leaving two active rows.
CREATE UNIQUE INDEX uq_user_resync_request_active ON user_resync_request(user_id)
  WHERE is_active = true AND is_deleted = false;

CREATE INDEX idx_user_resync_request_user ON user_resync_request(user_id);
```

- **Every row carries a token and scope.** A freeze is a flag on a reset, not a row of its own, so the active row always holds the current token.
- **No `tenant_id`.** The row belongs to the user, and auth-service reads it during login. With `TenantBaseEntity`, the tenant filter could hide it there.

### 2. `UserResyncRequest` entity (common-service)

In `model/entity`, next to `UserDivision`, so both auth-service and user-service can use it:

```java
/**
 * <p>
 * One remote resync request for a user: a reset (token and scope), frozen while its data is being
 * corrected. Saving a new request deactivates the user's previous one; the active row is the
 * user's current state.
 * </p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = TableConstants.TABLE_USER_RESYNC_REQUEST)
@NoArgsConstructor
public class UserResyncRequest extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Column(name = FieldConstants.USER_ID, nullable = false)
    private Long userId;

    @Column(name = FieldConstants.RESYNC_TOKEN)
    private String resyncToken;

    @Column(name = FieldConstants.RESYNC_SCOPE)
    private String resyncScope;

    @Column(name = FieldConstants.IS_FROZEN, nullable = false)
    private boolean isFrozen;
}
```

`TableConstants.TABLE_USER_RESYNC_REQUEST = "user_resync_request"`; `FieldConstants.RESYNC_TOKEN`, `RESYNC_SCOPE`, `IS_FROZEN` (`USER_ID` exists). `created_by`, `updated_by`, `created_at`, `updated_at`, `is_active` and `is_deleted` come from `BaseEntity`.

Repository, one in each service that needs it (user-service `repository/`, auth-service `repository/`):

```java
public interface UserResyncRequestRepository extends JpaRepository<UserResyncRequest, Long> {

    /**
     * The user's current resync request, or null when none was ever made.
     */
    UserResyncRequest findByUserIdAndIsActiveTrueAndIsDeletedFalse(Long userId);
}
```

### 3. Login response: `UserContextDTO` (common-service) and `AuthenticationSuccess` (auth-service)

The values go in one nested object, `resyncDetails`, which is what the app's `LoginResponse` reads:

```json
"resyncDetails": { "token": "1f0c…", "scope": "MEMBERS", "frozen": false }
```

The whole object is absent (null) when the user has never had a reset.

New `ResyncDetailsDTO` (common-service `model/dto`):

```java
@Data
public class ResyncDetailsDTO {

    private String token;

    private String scope;

    private boolean frozen;
}
```

`UserContextDTO`:

```java
private ResyncDetailsDTO resyncDetails;
```

`AuthenticationSuccess.onAuthenticationSuccess`, right after `UserContextDTO user = getLoggedInUser();`:

```java
UserResyncRequest resyncRequest = userResyncRequestRepository.findByUserIdAndIsActiveTrueAndIsDeletedFalse(user.getId());
if (Objects.nonNull(resyncRequest)) {
    ResyncDetailsDTO resyncDetails = new ResyncDetailsDTO();
    resyncDetails.setToken(resyncRequest.getResyncToken());
    resyncDetails.setScope(resyncRequest.getResyncScope());
    resyncDetails.setFrozen(resyncRequest.isFrozen());
    user.setResyncDetails(resyncDetails);
}
```

It has to be set there, before the body is written and before `responseHeaderUser` builds the JWT from the same object. The object then reaches the app in the login JSON, and the `USER_DATA` claim, which is how offline-service sees the frozen flag (see the data correction section).

`UserContextDTO` is the request user context in every service, so the object rides along in every token. It is small, and the fetch block needs `frozen` there. `getLoggedInUser()` maps the `User` principal with `ModelMapper`; `User` has no `resyncDetails`, so nothing is mapped onto it before this.

### 4. Scope values (user-service)

```java
/**
 * <p>
 * Part of a user's synced data that a remote resync makes the device download again. The device
 * also resets everything below the chosen level (households → members → assessment history).
 * </p>
 */
public enum ResyncScope {
    HOUSEHOLDS,
    MEMBERS,
    ASSESSMENT_HISTORY
}
```

Stored as its name in `resync_scope`. Validated on the way in so an unknown value never reaches a device (the app ignores a token with an unknown scope, which would leave the reset silently unapplied).

### 5. Trigger endpoint (user-service)

`POST /user/resync`, body:

```json
{ "userIds": [123, 456], "scope": "MEMBERS", "freeze": false, "revokeSession": true, "clearPreSyncFiles": true }
```

DTO:

```java
@Data
public class ResyncRequestDTO {

    private List<Long> userIds;

    private ResyncScope scope;

    /**
     * Create the reset frozen: the users' logins stop until the freeze-status API releases it.
     * Always logs the users out.
     */
    private boolean freeze = false;

    /** Log the users out now, instead of waiting for their auth tokens to expire. */
    private boolean revokeSession = true;

    /**
     * Drop the users' pre-generated first-sync slices. Set false where slices aren't generated,
     * to skip the call to offline-service. Ignored when freezing; the release clears them instead.
     */
    private boolean clearPreSyncFiles = true;
}
```

`clearPreSyncFiles` defaults to `true`, because clearing is harmless where no slices exist (it updates no rows), while skipping it where they do exist would serve the device a snapshot from before the trigger. Setting it to `false` only saves the call, and removes it as a point of failure.

**The scope is fixed when the reset is created.** For a frozen reset that is before the fix, so support picks a scope wide enough for whatever the fix may touch (`HOUSEHOLDS` covers everything). Changing it later would need a new token, because a device that saw the token during the freeze has already stored its scope.

Controller (`UserController`):

```java
/**
 * <p>
 * Makes the given users' devices delete the chosen part of their synced data and download it
 * again on their next login.
 * </p>
 *
 * @param request {@link ResyncRequestDTO} users, scope, and whether to log them out now
 * @return {@link ResponseEntity} the token minted for each user id
 */
@PostMapping("/resync")
public ResponseEntity<Map<Long, String>> requestResync(@RequestBody ResyncRequestDTO request) {
    return ResponseEntity.ok().body(userService.requestResync(request));
}
```

Service (`UserServiceImpl`):

```java
/**
 * {@inheritDoc}
 */
@Override
@Transactional
public Map<Long, String> requestResync(ResyncRequestDTO request) {
    if (Objects.isNull(request.getScope()) || Objects.isNull(request.getUserIds()) || request.getUserIds().isEmpty()) {
        throw new BadRequestException(...);
    }
    List<User> users = userRepository.findAllById(request.getUserIds());
    // Clear the slices first: once the token is set, a device that logs in must not be served a
    // snapshot generated before the trigger. A frozen reset clears them on release instead, after
    // the fix; clearing now would not stop the nightly job rebuilding them mid-fix.
    if (request.isClearPreSyncFiles() && !request.isFreeze()) {
        offlineServiceApiInterface.invalidatePreSyncFiles(CommonUtil.getAuthToken(), CommonUtil.getAuthCookie(),
                CommonUtil.getClient(), users.stream().map(User::getUsername).toList());
    }

    Map<Long, String> tokens = new HashMap<>();
    users.forEach(user -> {
        deactivateActiveResyncRequest(user.getId());
        UserResyncRequest reset = new UserResyncRequest();
        reset.setUserId(user.getId());
        reset.setResyncToken(UUID.randomUUID().toString());
        reset.setResyncScope(request.getScope().name());
        reset.setFrozen(request.isFreeze());
        userResyncRequestRepository.save(reset);
        tokens.put(user.getId(), reset.getResyncToken());
    });

    // A freeze reaches a device only through a fresh login, so freezing always logs the users out.
    if (request.isRevokeSession() || request.isFreeze()) {
        users.forEach(user -> deleteUserTokenByUserName(user.getUsername(), user.getId()));
    }
    return tokens;
}

/**
 * Marks the user's current resync request inactive.
 */
private void deactivateActiveResyncRequest(Long userId) {
    UserResyncRequest previous = userResyncRequestRepository.findByUserIdAndIsActiveTrueAndIsDeletedFalse(userId);
    if (Objects.nonNull(previous)) {
        previous.setActive(false);
        // Flush now: Hibernate runs inserts before updates, so the new active row would otherwise
        // hit the one-active-row index before this row is deactivated.
        userResyncRequestRepository.saveAndFlush(previous);
    }
}
```

Order matters:

1. **Slices first**, when `clearPreSyncFiles` is set and the reset isn't frozen. If the Feign call fails, the request fails and nothing has changed; support retries.
2. **Requests second.** The previous row is deactivated and the new one saved in the same transaction. A retry after a partial failure just mints another token, which is fine: the device only compares against the last token it applied.
3. **Revocation last**, so the relogin always sees the new row.

Triggering a new reset while the user is frozen replaces the frozen row. The new row is frozen only if the new call says so.

`updated_by` on the deactivated row is set the same way other entities set it on update; check whether that happens automatically (the field has no default in `BaseEntity`) or has to be set from `UserContextHolder` here.

### 6. Slice invalidation (offline-service)

`PreSyncFileRepository`:

```java
/**
 * Soft-deletes every slice of the given users, so their next first-sync fetch is assembled live
 * and the nightly job rebuilds the slices in full. A later store revives the row.
 *
 * @param usernames the users whose slices to drop
 * @return number of rows updated
 */
@Modifying
@Query("UPDATE PreSyncFile p SET p.isDeleted = true WHERE p.username IN :usernames AND p.isDeleted = false")
int softDeleteByUsernames(@Param("usernames") List<String> usernames);
```

Check the entity's field name for the soft-delete flag (`storePreSyncPayload` calls `setDeleted(false)`, so it may be `deleted` rather than `isDeleted` in JPQL).

`OfflineSyncService` / `OfflineSyncServiceImpl`:

```java
/**
 * {@inheritDoc}
 */
@Override
@Transactional
public int invalidatePreSyncFiles(List<String> usernames) {
    if (Objects.isNull(usernames) || usernames.isEmpty()) {
        return 0;
    }
    int updated = preSyncFileRepository.softDeleteByUsernames(usernames);
    Logger.logInfo(StringUtil.concatString("Pre-sync slices invalidated for resync users=",
            String.valueOf(usernames.size()), " rows=", String.valueOf(updated)));
    return updated;
}
```

`OfflineSyncController`:

```java
/**
 * Drops the pre-generated first-sync slices of the given users. Called by user-service when a
 * remote resync is triggered.
 *
 * @param usernames the users whose slices to drop
 */
@PostMapping("/pre-sync/invalidate")
public Integer invalidatePreSyncFiles(@RequestBody List<String> usernames) {
    return offlineSyncService.invalidatePreSyncFiles(usernames);
}
```

user-service `OfflineServiceApiInterface`:

```java
@PostMapping("/offline-sync/pre-sync/invalidate")
Integer invalidatePreSyncFiles(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                               @RequestHeader(value = Constants.COOKIE_HEADER, required = false) String cookie,
                               @RequestHeader(Constants.CLIENT) String client,
                               @RequestBody List<String> usernames);
```

All of the user's slices are dropped, whatever the scope. Narrowing it to the scoped collections saves one rebuild per user and isn't worth the extra mapping.

### 7. Fetch request (offline-service `RequestDTO`)

Next to `deviceId`:

```java
/**
 * Resync token the device is applying, sent on every fetch until its scoped download succeeds.
 * Not used for serving; recorded in offline_sync_log.request_data so support can tell which
 * devices have applied a reset.
 */
private String resyncToken;

/** Scope of {@link #resyncToken}: HOUSEHOLDS, MEMBERS or ASSESSMENT_HISTORY. */
private String resyncScope;
```

Nothing reads them in the service. `logOfflineSync` converts the whole request into `request_data`, so both fields are logged with no further change, on the live and the pre-generated serve paths alike.

### 8. API permissions (user-service Flyway)

Rows in `api_role_permission`, using the same idempotent `INSERT … WHERE NOT EXISTS` pattern as `V2026_10_12_000__ADD_SS_REMOVE_BY_KORMI_API_PERMISSION.sql`:

| method | api | service_name | roles |
| --- | --- | --- | --- |
| `POST` | `/user/resync` | `USER_SERVICE` | to decide (open question 1) |
| `PUT` | `/user/resync/freeze` | `USER_SERVICE` | the same roles |
| `POST` | `/offline-sync/pre-sync/invalidate` | `OFFLINE_SERVICE` | the same roles, since user-service forwards the caller's token |

## Tracking which devices applied a reset

No new endpoint is needed to start with; support can run this against `offline_sync_log`. A device has applied the token once a successful fetch **without** the token is logged after its last fetch **with** it:

```sql
WITH token_rows AS (
    SELECT device_id, MAX(created_at) AS last_token_at
    FROM public.offline_sync_log
    WHERE request_data ->> 'resyncToken' = :token
    GROUP BY device_id
)
SELECT t.device_id,
       t.last_token_at,
       EXISTS (
           SELECT 1
           FROM public.offline_sync_log l
           WHERE l.device_id = t.device_id
             AND l.created_at > t.last_token_at
             AND l.method_name LIKE 'Offline sync fetch%'
             AND l.status = 'Success'
             AND l.request_data ->> 'resyncToken' IS NULL
       ) AS applied
FROM token_rows t;
```

- Devices of the user with **no** row in `token_rows` haven't logged in again since the trigger, or are blocked on the app's upload-first step. For a frozen reset, fetches are blocked until the release, so token rows only start appearing after it.
- The `method_name` filter keeps upload (`Offline sync create`) and status rows out. Check the exact values of the `FETCH_*_METHOD` constants before relying on the `LIKE`.
- The token and its trigger time come from the user's reset row: `SELECT resync_token, resync_scope, created_at, created_by FROM user_resync_request WHERE user_id = :userId ORDER BY created_at DESC`.
- If this gets used often, the same query can back a `GET /offline-sync/resync-status/{token}` endpoint, and an expression index on `(request_data ->> 'resyncToken')` would help. Not proposed yet.

## Data correction: freeze → fix → release

### Why

Sometimes wrong data gets written for a user. The backend corrects it, and the user's devices then have to drop their copy and load the corrected data, which is what the resync token does. Two things can still go wrong around it:

- **Uploads that land after the fix** undo part of it. They come from changes the user makes during the fix, or from unsynced changes still on the device.
- **A device that downloads while the fix is in progress** lets the user act on half-fixed data.

So a correction runs in three steps: freeze, fix, release. The app side is in [`full_redownload_plan.md`](full_redownload_plan.md#data-correction-freeze--fix--release).

### Flow

| Step | Backend | Device |
| --- | --- | --- |
| **Freeze** | `POST /user/resync` with `freeze: true`: new active row with a new token, the scope and `is_frozen`; revoke sessions | 401 → login returns the token **and** `resyncDetails.frozen = true` → stores the token as pending, uploads its pending changes → stops on "data being corrected" |
| **Fix** | support checks that the uploads have landed, then corrects the data | stuck on the stop screen |
| **Release** | `PUT /user/resync/freeze` with `frozen: false`: clear the slices, unfreeze the active row, revoke sessions | 401 → login returns the **same** token with `resyncDetails.frozen = false` → scoped reset |

- **Uploads are never blocked.** The freeze moves them to before the fix. `/offline-sync/create` and `/offline-sync/status` stay open.
- **Fetches are blocked while frozen**, as a backstop. The device stops on the login flag, not on the block, because on a synced device the login makes no fetch call. The block catches a session that slipped past the revocation.
- **Revoking at both steps** is what moves the device. At freeze it forces the login that returns the flag. At release it ends the frozen session, so the stop screen's retry hits a 401 and reaches a login that says not frozen.
- **The slices are cleared at release, after the fix.** During the freeze the nightly job can rebuild them from half-fixed data, and the reset's full fetch would be served that snapshot. Clearing them at the trigger as well would not prevent it, so a frozen trigger skips that clear.
- **The single-step trigger is unchanged.** `POST /user/resync` with `freeze: false` works as before.
- **History.** A correction is one row: `created_at` is the freeze time, and its `updated_at` (with `updated_by`) records the release.

### Changes

**Freeze status endpoint** (`UserController`), `PUT /user/resync/freeze`, body:

```json
{ "userIds": [123], "frozen": false, "clearPreSyncFiles": true }
```

DTO:

```java
@Data
public class ResyncFreezeRequestDTO {

    private List<Long> userIds;

    /** True to freeze the users' active resync request, false to release it. */
    private boolean frozen;

    /**
     * On release, drop the users' pre-generated first-sync slices, so the reset is not served a
     * slice built during the fix. Set false where slices aren't generated.
     */
    private boolean clearPreSyncFiles = true;
}
```

Service (`UserServiceImpl`):

```java
/**
 * {@inheritDoc}
 */
@Override
@Transactional
public void updateResyncFreeze(ResyncFreezeRequestDTO request) {
    if (Objects.isNull(request.getUserIds()) || request.getUserIds().isEmpty()) {
        throw new BadRequestException(...);
    }
    List<User> users = userRepository.findAllById(request.getUserIds());
    List<UserResyncRequest> activeRequests = users.stream()
            .map(user -> userResyncRequestRepository.findByUserIdAndIsActiveTrueAndIsDeletedFalse(user.getId()))
            .toList();
    // Nothing to freeze or release for a user who has never had a reset.
    if (activeRequests.stream().anyMatch(Objects::isNull)) {
        throw new BadRequestException(...);
    }
    // Release clears the slices first, so the reset never gets a slice built during the fix.
    if (!request.isFrozen() && request.isClearPreSyncFiles()) {
        offlineServiceApiInterface.invalidatePreSyncFiles(CommonUtil.getAuthToken(), CommonUtil.getAuthCookie(),
                CommonUtil.getClient(), users.stream().map(User::getUsername).toList());
    }
    activeRequests.forEach(active -> active.setFrozen(request.isFrozen()));
    userResyncRequestRepository.saveAll(activeRequests);
    // Always revoke: a frozen device only leaves its stop screen through a 401, and a new freeze
    // reaches a device only through a fresh login.
    users.forEach(user -> deleteUserTokenByUserName(user.getUsername(), user.getId()));
}
```

- **It updates the active row in place**, so no new row and no new token. `updated_at` and `updated_by` record who changed the status and when.
- **The order follows `requestResync`:** slices, then the flag, then revocation.
- **`frozen: true` on a row whose token has already been applied** locks the user out without a reset, and `frozen: false` then lets them back in with nothing to re-download.

**Fetch block** (offline-service). The six fetch endpoints in `OfflineSyncController` reject a frozen user:

- `/fetch-synced-data`
- `/households`
- `/members`
- `/pregnancy-info`
- `/follow-ups`
- `/member-assessment-history`

`/create`, `/status` and `/user-log` are not blocked.

```java
private void rejectIfResyncFrozen() {
    ResyncDetailsDTO resyncDetails = UserContextHolder.getUserDto().getResyncDetails();
    if (Objects.nonNull(resyncDetails) && resyncDetails.isFrozen()) {
        throw new ForbiddenException(...);
    }
}
```

This reads the flag from the request user context, with no database call. That context is the `USER_DATA` claim set at login (`AuthenticationValidation.validateAspect` decodes it from the JWT), so it is a login-time snapshot. It is still correct, because the freeze and the release both revoke sessions: every token that exists while the user is frozen was issued after the freeze, and every token issued after the release says not frozen.

Use a new error code or message, so a blocked fetch can be told apart in the logs. The app needs no special handling: the device stops on the login flag, and a blocked background fetch just fails like any other.

### Runbook

1. **Freeze** the user with `POST /user/resync` and `freeze: true`. Pick the scope now, wide enough for anything the fix may touch (`HOUSEHOLDS` covers everything); it can't change later.
2. **Wait for the uploads.** Every device of the user should log a successful `Offline sync create` after the frozen row's `created_at`:

   ```sql
   SELECT device_id, MAX(created_at) AS last_upload_at
   FROM public.offline_sync_log
   WHERE created_by = :userId
     AND method_name = 'Offline sync create'
     AND status = 'Success'
     AND created_at > (
         SELECT created_at FROM user_resync_request
         WHERE user_id = :userId AND is_frozen AND is_active AND NOT is_deleted
     )
   GROUP BY device_id;
   ```

   Compare the result against the user's known devices, from their earlier `offline_sync_log` rows. Check the exact user column of the base entity before relying on `created_by`. A device that had nothing to upload may still log a create, or may log nothing, depending on the app's upload path. Confirm this on dev.
3. **Fix** the data.
4. **Release** with `PUT /user/resync/freeze` and `frozen: false`. Not while the nightly pre-sync job is running (see the hazards).

### Hazards

- **A device that doesn't log in during the freeze uploads after the fix.** It reaches the server at release, through the reset's upload-first step, on top of the corrected data. Step 2 of the runbook is the guard. If a device never shows up, support decides whether to wait or to accept the risk.
- **Slices rebuilt during the fix.** This is very likely to happen: the nightly job runs during any freeze longer than a day, and rebuilds the user's slices from half-fixed data. The clear at release handles it.
- **A nightly run still in progress at release** can store its slice, built during the fix, after the clear, and revive it. This is the "in-flight store" hazard below, and it matters more here, since a frozen reset is always delivering a fix. Either the runbook avoids releasing while the job runs, or `storePreSyncPayload` gets the guard described there.
- **The scope is fixed at freeze time**, before the fix is known in full. If the fix turns out to need a wider scope, support has to trigger a new reset, with a new token.
- **A forgotten freeze locks the user out.** Nothing times it out. The active frozen rows make it findable: `SELECT user_id, created_at, created_by FROM user_resync_request WHERE is_frozen AND is_active AND NOT is_deleted`.

### Open questions

- **Upload check.** Is the runbook query enough, or should the freeze endpoint's response, or a status endpoint, report each device's upload?

## Hazards (flagging, not fixing)

- **A new reset replaces one a device hasn't seen yet. This is very likely to happen.** The device keeps the wider of two scopes only when it has received both tokens. If a device is offline across two resets, it only ever sees the second, and its narrower scope wins. Support should pick a scope that covers any earlier reset not yet applied on every device (the tracking query shows which).
- **A slice store already in flight can revive a pre-trigger snapshot.** `persistPreGeneratedSliceAsync` runs after a live assembly, off the request thread. If a first sync started before the trigger and finishes storing after the invalidation, it writes back data assembled before the trigger. Same for a nightly job run that overlaps the trigger. The window is small (one assembly), and it matters only if the reset is delivering a fix to data that was changed in that window. If that is a concern, `storePreSyncPayload` could refuse to revive a row whose `updated_at` (the soft-delete time) is later than the assembly start.
- **`/remove-token` logs out every device of the user**, including ones that may be mid-form. That is existing behaviour; the app plan covers what happens to unsaved input.
- **Two triggers for the same user at the same moment** can't both succeed: the one-active-row index fails the second, and support retries it.

## Open questions

1. **Who may trigger a reset?** Which roles get `POST /user/resync` (e.g. `SUPER_ADMIN` only, or region admins too)?
2. **Trigger UI or API only?** Is the endpoint enough for support, or does the admin web app need a screen for it?
3. **Status endpoint.** Is the SQL above enough for tracking, or should `GET /offline-sync/resync-status/{token}` be built now?

## Files touched

| Service | File | Change |
| --- | --- | --- |
| user-service | `db/migration/V…__CREATE_USER_RESYNC_REQUEST_TABLE.sql` | `user_resync_request` table, one-active-row index |
| user-service | `db/migration/V…__ADD_RESYNC_API_PERMISSION.sql` | three permission rows |
| common-service | `common/TableConstants.java`, `common/FieldConstants.java` | table name; `resync_token`, `resync_scope`, `is_frozen` |
| common-service | new `model/entity/UserResyncRequest.java` | entity |
| common-service | new `model/dto/ResyncDetailsDTO.java`, `model/dto/UserContextDTO.java` | `token`, `scope`, `frozen`; `resyncDetails` on the context |
| auth-service | new `repository/UserResyncRequestRepository.java` | active-row lookup |
| auth-service | `authenticationserver/AuthenticationSuccess.java` | copy the active row onto the login `UserContextDTO` |
| user-service | new `repository/UserResyncRequestRepository.java` | active-row lookup |
| user-service | new `ResyncScope`, `ResyncRequestDTO`, `ResyncFreezeRequestDTO` | scope enum; trigger body with `freeze`, `revokeSession` and `clearPreSyncFiles`; freeze-status body |
| user-service | `controller/UserController.java`, `service/UserService.java`, `service/impl/UserServiceImpl.java` | `POST /user/resync`, `PUT /user/resync/freeze`, `requestResync`, `updateResyncFreeze`, `deactivateActiveResyncRequest` |
| user-service | `apiinterface/OfflineServiceApiInterface.java` | `invalidatePreSyncFiles` |
| offline-service | `offlinesync/repository/PreSyncFileRepository.java` | `softDeleteByUsernames` |
| offline-service | `offlinesync/service/OfflineSyncService.java`, `impl/OfflineSyncServiceImpl.java` | `invalidatePreSyncFiles` |
| offline-service | `offlinesync/controller/OfflineSyncController.java` | `POST /offline-sync/pre-sync/invalidate`; `rejectIfResyncFrozen()` on the six fetch endpoints |
| offline-service | `common/dto/RequestDTO.java` | `resyncToken`, `resyncScope` |

The `user` table and `User` entity don't change.

## Verification

- **Unit tests:**
  - `requestResync`:
    - rejects a missing scope or an empty user list;
    - mints a distinct UUID per user;
    - deactivates the previous row and saves one active row per user;
    - calls invalidation before saving and revocation after;
    - skips revocation when `revokeSession` is false, unless `freeze` is set;
    - skips the invalidation call when `clearPreSyncFiles` is false, and when `freeze` is set;
    - with `freeze`, saves the new row frozen;
    - fails without saving when the Feign call throws.
  - `updateResyncFreeze`:
    - rejects the call when any user has no active row;
    - on release, calls invalidation before saving (unless `clearPreSyncFiles` is false) and revokes after;
    - on freeze, skips invalidation and revokes;
    - changes `is_frozen` on the active row and never creates a row or a token.
  - Repository: saving a second active row for a user without deactivating the first fails on the index.
  - `invalidatePreSyncFiles`: soft-deletes only the given users' rows; an empty list is a no-op.
  - `servePreGeneratedSlice` returns empty for a soft-deleted row; `refreshSlice` does a full rebuild for it; `storePreSyncPayload` revives it.
  - Login JSON and the `USER_DATA` claim contain `resyncDetails` (`token`, `scope`, `frozen`) from the active row, the same values on every later login, and none when the user has no row.
  - `rejectIfResyncFrozen` blocks the six fetch endpoints for a frozen context and lets `/create` and `/status` through.
- **Integration, dev:**
  - Trigger a reset for a test user; their devices get a 401 on the next call.
  - The relogin returns the token and scope; the device's fetch rows carry both in `request_data`, and the full fetches are not logged with the pre-generated sync mode (`Constants.SYNC_MODE_PRE_GENERATED`).
  - The tracking query shows the device as applied after Landing opens.
  - The user's `pre_sync_file` rows are revived with a `generated_at` after the trigger.
  - A second login with no new trigger returns the same token, and the device does nothing.
  - Freeze, then release: `user_resync_request` holds one active row with the same token throughout; `created_by` is the caller who froze, and `updated_by` the one who released. The user's `pre_sync_file` rows are soft-deleted at release, not at freeze.
