# Menu enable/disable logic (MetaRepository)

This documents how `MetaRepository` decides which assessment/clinical-workflow menu tiles show up for a household member, and — for the pregnancy/child-related ones (Family Planning, Pregnant Women Profile, Pregnancy Outcome, RMNCH/ANC/PNC, Childhood Visit) — whether they're enabled or disabled. Scope is limited to what's implemented in `MetaRepository.kt`.

## Entry point

`MetaRepository.getMenuForClinicalWorkflows(selectedHouseholdMemberID, gender)` builds the member's menu list from clinical workflow config, then branches on age:

- **Adult path** (`months > 24`): `setCustomStatus(menuList, selectedHouseholdMemberID)` — this is where all the pregnancy-related gating below applies.
- **Child path** (`months <= 24`): `setChildCustomStatus(menuList, selectedHouseholdMemberID, dateOfBirth)` — only gates the RMNCH tile via `isChildVisitMenuDisable`, based on age-in-days and last childhood-visit service history. Not pregnancy-related.

If `selectedHouseholdMemberID == -1L` (no member selected, e.g. building the menu list by gender only), neither `setCustomStatus` nor `setChildCustomStatus` runs — `roomHelper.getAssessmentClinicalWorkflow(gender, DefinedParams.Assessment)` is used instead, and none of the per-member disable logic below applies.

## Non-RMNCH menus, within `getMenuForClinicalWorkflows`

Every other menu (NCD, TB, eye care, cataract, mental health screeners, etc.) is built the same generic way, and has **no per-member enable/disable logic in this function**: `setCustomStatus`'s `when` block only has branches for `FP_MENU_ID`, `PREGNANT_WOMEN_PROFILE`, `PREGNANCY_OUTCOME`, and `RMNCH_MENU_ID`; any other `menuId` just keeps whatever `isDisabled` value it started with (`false` by default from `convertorClinicalWorkflowsToMenuEntity`). So these tiles are always enabled once they pass the two filters below.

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

All menus below first check `checkIfLastServiceProvidedIsAfter(memberId, menuId, thresholdDays)` — did the member already receive this service within `thresholdDays`? If yes, disabled outright, regardless of pregnancy status. Pregnancy-based rules only apply after that check passes.

| Menu / Assessment | Function | Recent-service threshold | Pregnancy-based disable condition | Description |
|---|---|---|---|---|
| Family Planning (`FP_MENU_ID`) | `isFPMenuDisable` | 15 days | `daysFromLmp >= POSTNATAL_WINDOW_DAYS (42)` **and** no delivery date recorded | Blocks FP once a woman is far enough into an ongoing, undelivered pregnancy — FP isn't applicable mid-pregnancy. Enabled if there's no relevant pregnancy at all. |
| Pregnant Women Profile (`PREGNANT_WOMEN_PROFILE`) | `isPWProfileMenuDisable` | 1 day | `daysFromLmp >= 42` **or** `isPostnatal(pregnancyDetail)` | Blocks re-profiling once the pregnancy has progressed past 6 weeks from LMP, or while still within the 42-day postnatal window after delivery. |
| Pregnancy Outcome (`PREGNANCY_OUTCOME`) | `isPOMenuDisable` | 1 day | `isPostnatal(pregnancyDetail)` | Blocks re-recording an outcome for 42 days after delivery. Enabled if there's no relevant pregnancy (nothing pending, or already closed out and past the window). |
| RMNCH / ANC / PNC (`RMNCH_MENU_ID`) | `isRMNCHMenuDisable` (via `getANCPNCStatus`) | ANC: none direct (uses visit-interval below); PNC: 1 day (PNC-mother service) | ANC: `isActivePregnancy` **and** `daysFromLmp >= LMP_THRESHOLD_DAYS` **and** no delivery date → gated by `isAncMenuDisabledByLastVisit`. PNC: `isPostnatal` → gated by recent PNC-mother service. | Classifies the pregnancy as ANC or PNC care and applies the matching visit-cadence check; also drives the tile's `subModule` (which sub-flow it opens). |
| Childhood Visit (`RMNCH_MENU_ID`, child path) | `isChildVisitMenuDisable` | 1 day (age < 42 days) / 15 days (age >= 42 days) | n/a — driven by member's own age-in-days, not a `PregnancyDetail` | Not pregnancy-based. Disabled if a childhood-visit service was already provided within the applicable threshold for the child's current age band; otherwise enabled, optionally with a "next visit unavailable" message. |

## Per-menu logic (adult path, `setCustomStatus`)

### Family Planning (`FP_MENU_ID`) — `isFPMenuDisable`
1. Disabled if a FP service was already provided within the last 15 days.
2. Else, if no relevant pregnancy → enabled.
3. Else, disabled if `daysFromLmp >= POSTNATAL_WINDOW_DAYS` (42) **and** no delivery date recorded — i.e. far enough into an ongoing pregnancy with no delivery yet, FP isn't applicable.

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
