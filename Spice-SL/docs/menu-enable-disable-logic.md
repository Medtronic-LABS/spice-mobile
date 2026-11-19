# Menu enable/disable logic (MetaRepository)

This documents how `MetaRepository` decides which assessment/clinical-workflow menu tiles show up for a household member, and — for the pregnancy/child-related ones (Family Planning, Pregnant Women Profile, Pregnancy Outcome, RMNCH/ANC/PNC, Childhood Visit), Other Services, and the daily-capped service tiles (NCD, Cataract, Eye Care) — whether they're enabled or disabled. Scope is limited to what's implemented in `MetaRepository.kt`.

## Entry point

`MetaRepository.getMenuForClinicalWorkflows(selectedHouseholdMemberID, gender)` builds the member's menu list from clinical workflow config, then branches on age:

- **Adult path** (`months > 24`): `setCustomStatus(menuList, selectedHouseholdMemberID, memberProfile)` — this is where all the pregnancy-related gating below applies (including FP Married-only).
- **Child path** (`months <= 24`): `setChildCustomStatus(menuList, selectedHouseholdMemberID, dateOfBirth)` — only gates the RMNCH tile via `isChildVisitMenuDisable`, based on age-in-days and last childhood-visit service history. Not pregnancy-related.

If `selectedHouseholdMemberID == -1L` (no member selected, e.g. building the menu list by gender only), neither `setCustomStatus` nor `setChildCustomStatus` runs — `roomHelper.getAssessmentClinicalWorkflow(gender, DefinedParams.Assessment)` is used instead, and none of the per-member disable logic below applies.

## Non-RMNCH menus, within `getMenuForClinicalWorkflows`

`setCustomStatus`'s `when` block also has branches for `OTHER_SERVICES`, `NCD_MENU_ID`, `CATARACT_MENU_ID`, and `EYE_CARE_MENU_ID` (see below); every other menu (TB, mental health screeners, etc.) has **no per-member enable/disable logic in this function** — any `menuId` without a branch just keeps whatever `isDisabled` value it started with (`false` by default from `convertorClinicalWorkflowsToMenuEntity`). So those remaining tiles are always enabled once they pass the two filters below.

1. **Age/gender condition matching (DB-level, all workflows).** `roomHelper.getClinicalWorkflowId(gender, months)` only returns workflows whose condition's `gender` (or `both`) and `minAge`/`maxAge` window match the member — the baseline inclusion mechanism for every menu, RMNCH or not. `convertorClinicalWorkflowsToMenuEntity` then converts the result to `MenuEntity`s, collapsing grouped workflows (non-blank `category`) down to one tile per distinct category.

2. **Cataract & eye-care role filtering.** `filterCataractMenusForRole` runs last, on the final tile list (in both the by-member-id and the by-gender-only branches of `getMenuForClinicalWorkflows`): tiles matching `CommonUtils.isCataractMenuId` are dropped unless `CommonUtils.isCataractWorkflowEnabledForUser()`; tiles matching `CommonUtils.isEyeCareMenuId` are dropped unless `CommonUtils.isEyeCareWorkflowEnabledForUser()`.

## The relevance gate: `PregnancyCohortRules`

`org.medtroniclabs.uhis.ui.assessment.rmnch.PregnancyCohortRules` is the single source of truth for "is this pregnancy record still something we should be acting on":

| Function | Meaning |
|---|---|
| `isActivePregnancy(pregnancyDetail)` | Has an LMP, no delivery/abortion recorded yet, and EDD is not more than `OVERDUE_GRACE_DAYS` (45 days) in the past. |
| `isPostnatal(pregnancyDetail)` | Has a delivery date within the last `POSTNATAL_WINDOW_DAYS` (42 days). |
| `isRelevantForRmnchMenus(pregnancyDetail)` | `isActivePregnancy \|\| isPostnatal` — still an open RMNCH care episode. |

`setCustomStatus` fetches the member's most recent `PregnancyDetail` row (`roomHelper.getPregnancyDetailByPatientId`) and only keeps it (`memberPregnancyDetail`) if `isRelevantForRmnchMenus` is true; otherwise every per-menu check below receives `null`, which each treats as "no pregnancy" (menu enabled by default, subject to its own service-history check).

**Known, intentional behavior:** if a pregnancy is never closed out (no delivery/abortion ever recorded) and passes the 45-day overdue grace period, it falls out of "relevant" and the FP/PW-Profile/RMNCH menus re-enable. This is expected — some patients never get an outcome recorded, and the app shouldn't stay permanently locked for them.

**Known gap (not yet addressed):** `isPostnatal` only checks `dateOfDelivery`, not `typeOfAbortion` — there's no equivalent suppression window after an abortion.

## Summary table

The RMNCH-related menus, Other Services, and Childhood Visit all first check `checkIfLastServiceProvidedIsAfter(memberId, menuId, thresholdDays)` — did the member already receive this service within `thresholdDays`? If yes, disabled outright, regardless of pregnancy status. Pregnancy-based rules only apply after that check passes. NCD/Cataract/Eye Care use a different mechanism — see their rows below and [Daily/gap limits](#daily-limits-ncd-cataract-eye-care) — since they gate on same-day count (and, for NCD, a minimum gap since the last visit) rather than a rolling "already done within N days" window.

| Menu / Assessment | Function | Recent-service threshold | Pregnancy-based disable condition | Description |
|---|---|---|---|---|
| Family Planning (`FP_MENU_ID`) | `isFPMenuDisable` | 15 days | `daysFromLmp >= POSTNATAL_WINDOW_DAYS (42)` **and** no delivery date recorded | First requires marital status `married` (same as Services FP list). Then blocks FP once a woman is far enough into an ongoing, undelivered pregnancy — FP isn't applicable mid-pregnancy. Enabled if Married and there's no relevant pregnancy at all. |
| Pregnant Women Profile (`PREGNANT_WOMEN_PROFILE`) | `isPWProfileMenuDisable` | 1 day | `daysFromLmp >= 42` **or** `isPostnatal(pregnancyDetail)` | Blocks re-profiling once the pregnancy has progressed past 6 weeks from LMP, or while still within the 42-day postnatal window after delivery. |
| Pregnancy Outcome (`PREGNANCY_OUTCOME`) | `isPOMenuDisable` | 1 day | `isPostnatal(pregnancyDetail)` | Blocks re-recording an outcome for 42 days after delivery. Enabled if there's no relevant pregnancy (nothing pending, or already closed out and past the window). |
| RMNCH / ANC / PNC (`RMNCH_MENU_ID`) | `isRMNCHMenuDisable` (via `getANCPNCStatus`) | ANC: none direct (uses visit-interval below); PNC: 1 day (PNC-mother service) | ANC: `isActivePregnancy` **and** `daysFromLmp >= LMP_THRESHOLD_DAYS` **and** no delivery date → gated by `isAncMenuDisabledByLastVisit`. PNC: `isPostnatal` → gated by recent PNC-mother service. | Classifies the pregnancy as ANC or PNC care and applies the matching visit-cadence check; also drives the tile's `subModule` (which sub-flow it opens). |
| Childhood Visit (`RMNCH_MENU_ID`, child path) | `isChildVisitMenuDisable` | 1 day (age < 42 days) / 15 days (age >= 42 days) | n/a — driven by member's own age-in-days, not a `PregnancyDetail` | Not pregnancy-based. Disabled if a childhood-visit service was already provided within the applicable threshold for the child's current age band; otherwise enabled, optionally with a "next visit unavailable" message. |
| Other Services (`OTHER_SERVICES`) | `checkIfLastServiceProvidedIsAfter` (direct) | 1 day | n/a | Not pregnancy-based. Disabled if an Other Services entry was already provided today. |
| NCD (`NCD_MENU_ID`) | `isDailyServiceLimitReached(..., gapHours = 2)` | n/a — same-day count + gap, not a rolling threshold | n/a | Not pregnancy-based, adult path only (18+). Disabled once 2 NCD services have been provided **today**, or if the most recent one today was less than 2 hours ago. |
| Cataract (`CATARACT_MENU_ID`) | `isDailyServiceLimitReached` | n/a — same-day count | n/a | Not pregnancy-based, adult path only (18+). Disabled once 2 cataract services have been provided **today**. No gap requirement. |
| Eye Care (`EYE_CARE_MENU_ID`) | `isDailyServiceLimitReached` | n/a — same-day count | n/a | Not pregnancy-based, adult path only (18+). Disabled once 2 eye-care services have been provided **today**. No gap requirement. |

## Per-menu logic (adult path, `setCustomStatus`)

### Family Planning (`FP_MENU_ID`) — `isFPMenuDisable`
1. Disabled if marital status is not exactly `married` (`MemberClinicalProfileModel.isMarriedForFamilyPlanning`) — same exact match as Services `FAMILY_PLANNING_ELIGIBLE` SQL / `MemberRegistration.MaritalStatus.MARRIED`. `single`, `unmarried`, null, and display-case values like `Married` all hide the tile. Profile is loaded via `getMemberClinicalProfileById` when building the tools menu.
2. Else, disabled if a FP service was already provided within the last 15 days.
3. Else, if no relevant pregnancy → enabled.
4. Else, disabled if `daysFromLmp >= POSTNATAL_WINDOW_DAYS` (42) **and** no delivery date recorded — i.e. far enough into an ongoing pregnancy with no delivery yet, FP isn't applicable.

### Pregnant Women Profile (`PREGNANT_WOMEN_PROFILE`) — `isPWProfileMenuDisable`
1. Disabled if the profile was already recorded within the last day.
2. Else, if no relevant pregnancy → enabled.
3. Else, disabled if `daysFromLmp >= POSTNATAL_WINDOW_DAYS` (42) (pregnancy has progressed past this point).
4. Else, disabled if `PregnancyCohortRules.isPostnatal(pregnancyDetail)` (still within the postnatal window).

### Pregnancy Outcome (`PREGNANCY_OUTCOME`) — `isPOMenuDisable`
1. Disabled if an outcome was already recorded within the last day.
2. Else, if no relevant pregnancy → enabled (nothing pending to close out, or already closed).
3. Else, disabled if `PregnancyCohortRules.isPostnatal(pregnancyDetail)` (outcome was just recorded recently; don't prompt again for 42 days).

### RMNCH / ANC / PNC (`RMNCH_MENU_ID`) — `isRMNCHMenuDisable`
Delegates to `getANCPNCStatus(pregnancyDetail)`, which classifies the pregnancy as `RMNCH.ANC`, `RMNCH.PNC`, or `null`:
- `RMNCH.ANC` if `isActivePregnancy` is true, `daysFromLmp >= PregnantWomen.LMP_THRESHOLD_DAYS`, and no delivery date.
- `RMNCH.PNC` if `isPostnatal` is true.
- `null` otherwise (no relevant pregnancy, or doesn't meet either window).

Then:
- If classified `ANC` → disabled based on `isAncMenuDisabledByLastVisit` (last ANC visit's `customStatus`-derived revisit interval vs. days since that visit).
- If classified `PNC` → disabled if a PNC-mother service was already provided within the last day.
- If `null` → resolves to enabled when there's no pregnancy at all (`pregnancyDetail` passed in is already relevance-filtered upstream in `setCustomStatus`, so this branch is effectively "no relevant pregnancy").

The tile's `subModule` is also set from the classification, driving which sub-flow (ANC vs PNC) the RMNCH tile opens into.

### Other Services (`OTHER_SERVICES`)
Disabled if an Other Services entry was already provided today (`checkIfLastServiceProvidedIsAfter(memberId, OTHER_SERVICES)`, default 1-day threshold), same mechanism as the RMNCH menus above. Not pregnancy-based.

## Daily limits: NCD, Cataract, Eye Care {#daily-limits-ncd-cataract-eye-care}

These three tiles are the only ones gated on **same-day count** (how many of this service has the member already received today) rather than a rolling "done within N days" threshold, and only apply on the adult path (`setCustomStatus`, `months > 24`) — these services are enabled for members 18+, so the child path (`setChildCustomStatus`) never needs this check.

`roomHelper.getTodayServiceHistory(memberLocalId, serviceTypeFor)` fetches all of today's `MemberAssessmentHistoryEntity` rows for that member+service, newest first (SQLite `date(datetime(visitDate,'localtime')) = date('now','localtime')`). `isDailyServiceLimitReached` wraps this into one reusable check:

```kotlin
private suspend fun isDailyServiceLimitReached(
    memberLocalId: Long,
    serviceTypeFor: String,
    maxPerDay: Int,
    gapHours: Long? = null,
): Boolean {
    val todayHistory = roomHelper.getTodayServiceHistory(memberLocalId, serviceTypeFor.lowercase(Locale.ENGLISH))
    if (todayHistory.size >= maxPerDay) return true
    if (gapHours == null) return false
    val lastVisitMillis = DateUtils.convertToTimestamp(todayHistory.firstOrNull()?.visitDate) ?: return false
    val hoursSinceLastVisit = TimeUnit.MILLISECONDS.toHours(System.currentTimeMillis() - lastVisitMillis)
    return hoursSinceLastVisit < gapHours
}
```

- **NCD (`NCD_MENU_ID`)** — `isDailyServiceLimitReached(memberId, NCD_MENU_ID, maxPerDay = 2, gapHours = 2)`: disabled once 2 NCD services exist today, **or** if fewer than 2 hours have passed since the most recent one today.
- **Cataract (`CATARACT_MENU_ID`)** — `isDailyServiceLimitReached(memberId, CATARACT_MENU_ID, maxPerDay = 2)`: disabled once 2 cataract services exist today. No gap requirement.
- **Eye Care (`EYE_CARE_MENU_ID`)** — `isDailyServiceLimitReached(memberId, EYE_CARE_MENU_ID, maxPerDay = 2)`: disabled once 2 eye-care services exist today. No gap requirement.

Both `maxPerDay` (`MAX_SERVICES_PER_DAY = 2`) and `gapHours` (`NCD_SERVICE_GAP_HOURS = 2`) are constants in `MetaRepository`'s companion object. This is separate from the cataract/eye-care **role** filtering described above (`filterCataractMenusForRole`, which removes the tile entirely based on the logged-in user's role) — a tile can pass the role filter and still be disabled here because of same-day usage.

## Recording an outcome: `AssessmentViewModel.savePregnancyOutcomeDetails`

When a Pregnancy Outcome assessment is submitted, the app decides whether to update the member's existing `PregnancyDetail` row or start a new one:

```kotlin
existingPregnancyDetail = if (existingPregnancyDetail != null &&
    existingPregnancyDetail.dateOfDelivery.isNullOrBlank() &&
    existingPregnancyDetail.typeOfAbortion.isNullOrBlank() &&
    PregnancyCohortRules.isRelevantForRmnchMenus(existingPregnancyDetail)
) {
    existingPregnancyDetail
} else {
    null
}
```

The record is reused only if it's both **unclosed** (no delivery/abortion yet) **and** still **relevant** (active or postnatal) per `PregnancyCohortRules`. Otherwise a brand-new `PregnancyDetail` is created (with a fresh `pregnancyEpisodeId` via `ensurePregnancyEpisodeIdAndTimestamps`). This prevents a new outcome from being merged onto a stale, long-abandoned pregnancy episode.
