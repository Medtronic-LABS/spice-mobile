# NCD assessment form — conditional rendering

Source: `app/src/main/java/org/medtroniclabs/uhis/ui/assessment/fragment/NCDAssessmentFragment.kt`

The NCD form is rendered by `FormGenerator` from a server-supplied layout. This document
covers the conditions that change what is rendered *after* the initial layout has been
built. Sections are shown and hidden by tag: `formGenerator.getViewByTag(<id> + rootSuffix)`.

---

## Quick reference

### What is shown or hidden

| Field / section | Shown when | Hidden when |
| --- | --- | --- |
| `ID_NCD_SYMPTOMS_MEDICATION` | follow-up visit (service history exists) | first visit |
| `ID_DIAGNOSED_BP` | first visit | follow-up visit |
| `ID_DIAGNOSED_GLUCOSE` | first visit | follow-up visit |
| `IS_REGULAR_SMOKER` | first visit only | follow-up visit — locked from the 2nd visit onwards |
| `SYMPTOMS_LOG`, `HAS_SYMPTOMS` | any visit for a non-FO/PO/CHCP user; follow-up visit for any user | first visit **and** user is FO/PO/CHCP |
| `EYE_CARE` section + every `family == EYE_CARE` field | age `>= 35` **and** user is not CHCP | age `< 35` **or** user is CHCP |
| `NEW_WORSENING_SYMPTOMS` | `ANY_NEW_OR_WORSENING_SYMPTOMS` is among the checkbox selections | no selection matches — re-evaluated on every dialog confirmation |

### What is calculated or prefilled

| What | When |
| --- | --- |
| BMI recalculated | `Height` or `Weight` changes |
| Average BP line under the readings (`bpLogDetails`) | shown once Reading 1 is complete (systolic and diastolic): "Average BP - sys/dia", the rounded mean of the complete readings (Reading 1 alone, or Reading 1 and 2), the same value as the summary page. Hidden while no reading is complete. Re-evaluated on every BP reading edit |
| `(High Risk)` on the Average BP line + red BP input boxes | the rounded average meets the first-visit referral threshold (systolic `>= 140` or diastolic `>= 90`): the value and `(High Risk)` turn red, and the boxes of the high column(s) get a red border on every complete reading. On follow-up visits `(High Risk)` also shows when the NCD risk-algorithm result for the average is non-green, with no red box. Cleared as soon as the average no longer meets the threshold |
| Red "(High Risk)" status on the blood glucose title + red border on its input (`glucose`) | glucose value meets the referral threshold for its unit/type (follow-up visits use the NCD risk-algorithm glucose result, symptoms ignored). Cleared when it no longer meets it. Independent of BP, so both can show |
| Height/weight prefilled, height read-only | rendering completes **and** service history returns a pair (height non-null makes it read-only) |
| SK spinner populated | user is FO/PO and the cache descriptor is a String |
| SS spinner populated | same guards **and** an SK is already selected |

The visit branch is `if` / `else if`: on a follow-up visit the FO/PO/CHCP check never runs.

---

## 1. Value-change re-render

A lambda passed to the `FormGenerator` constructor fires whenever a field value changes:

| Changed field | Effect |
| --- | --- |
| `Screening.Weight` | `viewModel.renderBMIValue(requireContext(), formGenerator, map)` |
| `Screening.Height` | same as above |
| anything else | no-op — the `when` has no `else` branch |

BMI is therefore a derived, re-rendered field rather than a user-entered one.

---

## 2. Visit-based section visibility

Runs inside `onRenderingComplete()`, in a coroutine. The branch is decided by
`viewModel.getLastServiceHistory(MenuConstants.NCD_MENU_ID)`:

| Branch | Condition | Rendering |
| --- | --- | --- |
| Follow-up visit | last service history is **non-null** | `ID_NCD_SYMPTOMS_MEDICATION` → **shown**; `ID_DIAGNOSED_BP` → hidden; `ID_DIAGNOSED_GLUCOSE` → hidden; `IS_REGULAR_SMOKER` → hidden (smoking history is captured on the first visit only and locked from the 2nd visit onwards) |
| First visit, FO/PO/CHCP user | history is null **and** `CommonUtils.isFoPoOrChcp()` | `SYMPTOMS_LOG` → hidden; `HAS_SYMPTOMS` → hidden (these roles see the symptoms question only from the 2nd visit onwards) |
| First visit, any other role | history is null **and** not FO/PO/CHCP | no section is toggled — the layout renders as configured |

The two branches are `if` / `else if`, so they are mutually exclusive: on a follow-up visit
the role check is never evaluated, and `SYMPTOMS_LOG` / `HAS_SYMPTOMS` are never hidden.

---

## 3. Eye care section — age and role gate

`handleDateOfBirth()` runs first inside `onRenderingComplete()`, synchronously, before the
visit-based branch above.

| Condition | Rendering |
| --- | --- |
| `DateUtils.calculateAge(viewModel.selectedMemberDob) < 35` **OR** `CommonUtils.isCHCP()` | the `EYE_CARE` section is hidden, **and** every field in the server data whose `family == EYE_CARE` is hidden individually |
| otherwise | the eye care section renders normally |

The per-field sweep only runs when `formGenerator.getServerData()` is non-null; the parent
`EYE_CARE` view is hidden inside that same block, so a null server data leaves the whole
section visible.

On save, `AssessmentStatusGenerator` writes `EYE_CARE_PROVIDED` to `customStatus` when the eye section has an answer, and `EYE_CARE_NOT_PROVIDED` otherwise. Total Eye Screening counts NCD visits by that marker. For visits saved before the marker existed, the dashboard infers screening from this gate as it was at the time (age ≥ 35, not CHCP). See `docs/dashboard_kpi_calculation.md`. Changing this gate needs no dashboard change.

---

## 4. New / worsening symptoms — driven by the checkbox dialog

`onCheckBoxDialogueClicked` opens `CheckBoxDialog`. On its result callback, after
`formGenerator.validateCheckboxDialogue(...)`, `hideOrShowAnyNewWorseningSymptomView` runs:

| Condition | Rendering |
| --- | --- |
| any selected entry has `map[NAME] == ANY_NEW_OR_WORSENING_SYMPTOMS` | `NEW_WORSENING_SYMPTOMS` → `View.VISIBLE` |
| no selected entry matches | `NEW_WORSENING_SYMPTOMS` → `View.GONE` |

Unlike the other sections here, this one is re-evaluated on **every** dialog confirmation,
so it toggles both ways as the selection changes.

---

## 5. Shasthya Kormi / Shasthya Shebika spinner cascade

`loadLocalCache(id, localDataCache, selectedParent)` is the callback `FormGenerator` invokes
for a field that declares a local-cache data source. Two guards run before any branch:

```kotlin
if (localDataCache !is String || !CommonUtils.isFoOrPo()) return
```

| Guard | Meaning |
| --- | --- |
| `localDataCache !is String` | the field's cache descriptor must be a plain string |
| `!CommonUtils.isFoOrPo()` | **role gate** — these spinners are populated for FO/PO users only; for every other role they stay unpopulated |

Once both guards pass:

| Field | Condition | Effect |
| --- | --- | --- |
| `SHASTHYA_KORMI_ID` | — | `householdRegistrationViewModel.loadAllShasthyaKormis()` |
| `SHASTHYA_SHEBIKA_ID` | `selectedParent != null` | `loadShasthyaShebikaForKormiId(selectedParent)` — the SS list is scoped to the selected SK, so with no SK chosen nothing loads |

Each list is injected back into its spinner by its own observer. Both have the same shape:

| Condition | Effect |
| --- | --- |
| `state == SUCCESS` **and** `data != null` **and** `getResultSpinnerMapList(data).isNotEmpty()` | `formGenerator.spinnerDataInjection(data, mapList)` |
| any of the above false | the spinner is left as it is — no placeholder and no empty state are rendered |

---

## 6. Height / weight prefill from service history

`prefillHeightAndWeightFromObservations()` is called at the end of `onRenderingComplete()`,
after the section toggles in §2.

| Condition | Effect |
| --- | --- |
| `viewModel.getLatestHeightWeightFromServiceHistory()` returns `null` | returns immediately — both fields stay empty and editable |
| returns a height/weight pair | `AssessmentUtil.prefillHeightAndWeight(formGenerator, height, weight, isHeightReadOnly = height != null)`, then `viewModel.renderBMIValue(...)` |
| `height != null` | the height field is rendered **read-only**; weight remains editable |
| `height == null` and weight present | height remains editable |
