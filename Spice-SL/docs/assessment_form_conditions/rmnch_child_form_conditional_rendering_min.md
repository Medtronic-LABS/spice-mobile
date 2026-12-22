# RMNCH — Childhood Visit form conditional rendering

Source: `app/src/main/java/org/medtroniclabs/uhis/ui/assessment/fragment/AssessmentRMNCHFragment.kt`

One fragment serves three RMNCH workflows, selected by `viewModel.workflowName`. This
document covers the **Childhood Visit** path — the branches reached when
`workflowName == RMNCH.ChildHoodVisit`, plus one block that is not workflow-gated but only
matters here (§2).

Visit number is 1-based: `childVisitNo + 1`.

---

## Quick reference

### What is shown, by age in months

Branches are `if` / `else if`, so exactly one row applies.

| Age | Shown | Hidden |
| --- | --- | --- |
| `> 18` | `BREAST_FEEDING`, `ADDITIONAL_FOOD_GIVEN_LAST_24_HRS`, `DEWORMING_MEDICINE`, `VACCINE_RECEIVED` | `WHAT_FED_LAST_24_HRS` |
| `12`–`18` | `BREAST_FEEDING`, `ADDITIONAL_FOOD_GIVEN_LAST_24_HRS`, `DEWORMING_MEDICINE` | — |
| `7`–`11` | `ADDITIONAL_FOOD_GIVEN_MONTHS` | — |
| `4`–`6` | nothing — no branch matches | — |
| `0`–`3` | `HOURS_BREAST_FEED_AFTER_BIRTH` | — |

### What is shown, by visit number

| Field | 1st visit | Subsequent visits |
| --- | --- | --- |
| `ID_CONGENITAL_DEFECT` | shown, editable | **disabled** with the stored yes/no carried forward — or **hidden** if nothing was recorded |

### What is calculated or filtered

| What | When |
| --- | --- |
| Weight min/max replaced | an age-specific range exists for the child's age in months |
| Child illness options removed: `cannotStandWalk`, `cannotBalance`, `cannotSpeak` | age `<= 18` months |
| Child illness options removed: `convulsion`, `rapidBreathing`, `fever`, `lethargy`, `unableToSuckMilk`, `redUmbilicus`, `skinRash`, `eyeProblem` | age `> 18` months |
| Child illness dialog does not open at all | date of birth or computed age is null, or a dialog is already showing |

---

## 1. Layout and container reveal

| Condition | Effect |
| --- | --- |
| Childhood Visit workflow | the layout is passed to `populateViews` **unfiltered** — the `isSummary` filter applies only to ANC and PNC |
| Childhood Visit workflow | `PregnancyDetailsRMNCHFragment` is **not** hosted, and `pregnancyDetailsFragmentContainer` is never shown |
| `onRenderingComplete()` | `bioDataFragmentContainer` is shown — it stays hidden until the form has rendered |
| `onRenderingComplete()` and `childVisitDetailLiveData.isInitialized` | `manageChildFormBasedOnPregnancyDetail(...)` runs, then the weight ranges in §3 are applied |
| `childVisitDetailLiveData` emits | `manageChildFormBasedOnPregnancyDetail(...)` runs again |

---

## 2. Age-based field visibility

`showHideOptionsForChildHealth()` runs whenever `memberDetailsLiveData` emits SUCCESS. Age
comes from `calculateAgeInMonths(dateOfBirth)`; nothing runs if the date of birth or the
computed age is null.

**This block is not workflow-gated** — only the weight-range call inside it is. The
visibility rules below therefore apply in every RMNCH workflow, not just Childhood Visit.

The branches are `if` / `else if`, so exactly one applies:

| Age in months | Fields shown | Fields hidden |
| --- | --- | --- |
| `> 18` | `BREAST_FEEDING`, `ADDITIONAL_FOOD_GIVEN_LAST_24_HRS`, `DEWORMING_MEDICINE`, `VACCINE_RECEIVED` | `WHAT_FED_LAST_24_HRS` |
| `12`–`18` | `BREAST_FEEDING`, `ADDITIONAL_FOOD_GIVEN_LAST_24_HRS`, `DEWORMING_MEDICINE` | — |
| `7`–`11` | `ADDITIONAL_FOOD_GIVEN_MONTHS` | — |
| `0`–`3` | `HOURS_BREAST_FEED_AFTER_BIRTH` | — |
| `4`–`6` | **none** — no branch matches | — |

**Server-editable (UHIS-3411).** A `contextRule` on a field of the child form (`{"context":"ageMonths", greaterThan / greaterThanOrEqual / lessThan / lessThanOrEqual}`) is applied after the branches below and decides whether that field is shown, for the seven fields in the table (`childFeedLast24Hrs`, `hrsBreastFed`, `monthAdditionalFeedGiven`, `childBreastFeeding`, `additionalFood24Hrs`, `receivedVaccine`, `dewormingMedicine`). A field without one keeps the behaviour in the table.

Ages 4 to 6 months fall through every branch (`> 6` is false, `<= 3` is false), so no field
is toggled and the layout renders as configured. Only the `> 18` branch hides anything; the
others show fields without hiding the ones belonging to other age bands.

---

## 3. Child weight validation range

`updateChildWeightValidationRanges(ageInMonths)` rewrites the `WEIGHT` field's `minValue`
and `maxValue` from `RMNCH.getChildWeightValidationRange(ageInMonths)`.

| Condition | Effect |
| --- | --- |
| the range lookup returns a pair | min and max on the weight form layout are replaced |
| it returns null | the function returns and the configured range is left as-is |

Called from two places, both Childhood-Visit-gated: inside `showHideOptionsForChildHealth()`
when the workflow matches, and again in `onRenderingComplete()` once the child visit detail
is initialised.

---

## 4. Congenital defect on later visits

`manageChildFormBasedOnPregnancyDetail(details)` — the whole block is skipped when the visit
number is `1`.

When visit number `> 1`:

| Condition | Effect |
| --- | --- |
| always | the `ID_CONGENITAL_DEFECT` field and both its Yes/No views are disabled via `formGenerator.disableView(...)` — visible but not editable |
| stored `childCongenitalDefect` is yes | the stored value is written into the result map and the Yes view is marked selected |
| stored value is no | the stored value is written into the result map and the No view is marked selected |
| stored value is anything else, including null | the field is **hidden** instead |

So on a repeat visit the question is either shown as a locked answer carried forward, or
removed entirely when nothing was recorded.

---

## 5. Child illness type — options filtered by age

The `ID_CHILD_ILLNESS_TYPE` checkbox dialog does not open directly. `onCheckBoxDialogueClicked`
stores the id, form layout, result map and dialog key, calls
`viewModel.getSymptomListByType(dialogKey)` and **returns**; the dialog is opened later from
the `symptomTypeListResponse` observer.

| Guard in the observer | Effect |
| --- | --- |
| a `CheckBoxDialog` is already shown | returns — the dialog is not reopened |
| the stored id is not `ID_CHILD_ILLNESS_TYPE` | nothing happens |
| date of birth or computed age is null | nothing happens — the dialog never opens |

When it does open, options are removed by age:

| Age in months | Options removed |
| --- | --- |
| `<= 18` | `cannotStandWalk`, `cannotBalance`, `cannotSpeak` |
| `> 18` | `convulsion`, `rapidBreathing`, `fever`, `lethargy`, `unableToSuckMilk`, `redUmbilicus`, `skinRash`, `eyeProblem` |

These option ids are inline string literals rather than constants. The dialog title is
`hintCulture` when translation is enabled and it is non-blank, otherwise `hint`.
