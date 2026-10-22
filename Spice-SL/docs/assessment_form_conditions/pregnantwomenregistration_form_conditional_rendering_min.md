# Pregnant Women Registration form — conditional rendering

Source: `app/src/main/java/org/medtroniclabs/uhis/ui/assessment/fragment/AssessmentPregnantWomenRegistrationFragment.kt`

The form is rendered by `FormGenerator` from a server-supplied layout
(`MenuConstants.PREGNANT_WOMEN_PROFILE`). All conditional rendering on this screen is driven
by the value-change callback — `onRenderingComplete()` and `loadLocalCache(...)` are empty,
so nothing is toggled or prefilled at render time.

The callback matches on `id.lowercase(Locale.ENGLISH)`, so a branch only fires when the
corresponding `PregnantWomen` id constant is itself lowercase.

---

## Quick reference

Everything hangs off one branch: whether the LMP is below `LMP_THRESHOLD_DAYS`.

| Field / section | LMP too early | LMP not too early |
| --- | --- | --- |
| `ID_LMP` | shown | shown |
| `ID_TOO_EARLY_TITLE` / `_DESC1` / `_DESC2` | shown (title enlarged to `SSP_18`) | hidden |
| `ID_HEALTH_RISK_SCREENING` + children | hidden, values reset | shown as a card family |
| Other children of `ID_PREGNANCY_DETAILS_AND_HISTORY` | hidden, values reset | shown |
| `ID_EDD_TITLE` / `ID_EDD` | not shown | shown, text set to the computed EDD |
| `ID_GESTATIONAL_WEEK_TITLE` / `ID_GESTATIONAL_WEEK` | not shown | shown, text set to the computed gestational age |
| `ID_GRAVIDA` | not shown | shown |
| `ID_CURRENT_MEDICAL_CONDITIONS` | hidden only if it is a child of the pregnancy-details group | shown |

| What | When |
| --- | --- |
| `ID_PREGNANCY_TEST` shown | total gestational days `<= PREGNANCY_TEST_MAX_GESTATIONAL_DAYS` |
| `ID_PREGNANCY_TEST` hidden and reset | above that limit — total days are used so 16w+1d exceeds a 16-week limit |
| Obstetric complication options removed from the dialog | gravida − parity `<` `GRAVIDA_PARITY_IGNORE_DIFF` |
| Stored obstetric complications stripped | gravida − parity `<=` `GRAVIDA_PARITY_IGNORE_DIFF`, on a gravida or parity change |

---

## 1. LMP threshold — the primary branch

On a change to `ID_LMP`, the entered date is converted and compared against today:

```kotlin
daysDifference = DateUtils.getDaysDifference(lastMenstrualDate.timeInMillis) ?: 0
```

A non-String LMP value returns early and nothing is toggled.

### 1a. Too early — `daysDifference < PregnantWomen.LMP_THRESHOLD_DAYS`

| Target | Effect |
| --- | --- |
| `ID_HEALTH_RISK_SCREENING` (root) | hidden |
| every child of `ID_HEALTH_RISK_SCREENING` | `resetChildViews(...)` then hidden — entered values are cleared |
| every child of `ID_PREGNANCY_DETAILS_AND_HISTORY` **except** `ID_LMP`, `ID_TOO_EARLY_TITLE`, `ID_TOO_EARLY_DESC1`, `ID_TOO_EARLY_DESC2` | `resetChildViews(...)` then hidden |
| `ID_TOO_EARLY_TITLE` | shown, and its text size set to `PregnantWomen.SSP_18` |
| `ID_TOO_EARLY_DESC1`, `ID_TOO_EARLY_DESC2` | shown |

The screen is reduced to the LMP field plus the "too early" message block.

`viewModel.isPregnancyTooEarlyToAccess` is set to `true` here. It is not a rendering flag —
it later routes submission to `updateSummaryNoOtherDetails()` instead of composing and
saving the form result.

### 1b. Not too early — `daysDifference >= LMP_THRESHOLD_DAYS`

| Target | Effect |
| --- | --- |
| `ID_TOO_EARLY_TITLE`, `ID_TOO_EARLY_DESC1`, `ID_TOO_EARLY_DESC2` | hidden |
| EDD block | computed and shown (§2) |
| Gestational week block | computed and shown (§2) |
| `ID_GRAVIDA` | shown |
| `ID_HEALTH_RISK_SCREENING` | shown via `formGenerator.showHideCardFamily(true, ...)` — the whole card family, not a single view |
| `ID_CURRENT_MEDICAL_CONDITIONS` | shown |

`isPregnancyTooEarlyToAccess` is reset to `false`.

Note the asymmetry between the two branches: 1a hides health-risk children individually
*and* hides the root, while 1b restores the card family through `showHideCardFamily`.
`ID_CURRENT_MEDICAL_CONDITIONS` is shown explicitly in 1b but is only hidden by 1a if it is
a child of `ID_PREGNANCY_DETAILS_AND_HISTORY` — whether it is depends on the form config.

---

## 2. Derived EDD and gestational week

Both run only from branch 1b, and both reveal their fields as a side effect of computing
them — there is no separate visibility condition.

| Function | Rendering |
| --- | --- |
| `updateEDD(lastMenstrualDate)` | `ID_EDD_TITLE` and `ID_EDD` shown; `ID_EDD` text set to `calculateEstimatedDeliveryDate(...)` formatted as `DATE_FORMAT_DD_MMMM_YYYY` |
| `updateGestationalWeek(lastMenstrualDate)` | `ID_GESTATIONAL_WEEK_TITLE` and `ID_GESTATIONAL_WEEK` shown; text set to `formatGestationalAge(...)`; then calls §3 |

---

## 3. Pregnancy test visibility by gestational age

`updatePregnancyTestVisibility(gestationalAge)`, called at the end of
`updateGestationalWeek`. Gestational age arrives as a `Pair(weeks, days)` and is flattened:

```kotlin
totalGestationalDays = gestationalAge.first * 7 + gestationalAge.second
```

| Condition | Effect on `ID_PREGNANCY_TEST` |
| --- | --- |
| `totalGestationalDays <= PREGNANCY_TEST_MAX_GESTATIONAL_DAYS` | shown |
| above the limit | `resetChildViews(...)` then hidden — any entered value is cleared |

Total days are used rather than whole weeks specifically so that 16 weeks + 1 day exceeds a
16-week limit.

---

## 4. Obstetric complications filtered by gravida − parity

`getGravidaParityDiff()` returns `gravida - parity` from the current result map. Two
separate places act on it, and **they use different comparison operators**.

**Dialog options**, in `onCheckBoxDialogueClicked` when `id == ID_OBSTETRIC_COMPLICATIONS`:

| Condition | Effect |
| --- | --- |
| `diff < GRAVIDA_PARITY_IGNORE_DIFF` | options whose value is in `OBSTETRIC_COMPLICATIONS_TO_IGNORE` are removed from `inputData` before the dialog opens |
| otherwise | the full option list is offered |

**Stored selections**, in `fixObstetricComplications()`, triggered by a change to
`ID_GRAVIDA` or `ID_PARITY`:

| Condition | Effect |
| --- | --- |
| `diff <= GRAVIDA_PARITY_IGNORE_DIFF` | already-selected ignored complications are removed from the result, then `validateCheckboxDialogue(id, formLayout, resultMap, false)` refreshes the field |
| otherwise | selections are left as they are (the field is still re-validated) |

`fixObstetricComplications` returns early if the field has no form layout or its result is
not an `ArrayList<HashMap<String, Any>>`.
