# Cataract assessment form — conditional rendering

Source: `app/src/main/java/org/medtroniclabs/uhis/ui/assessment/fragment/CataractAssessmentFragment.kt`

The Cataract form is rendered by `FormGenerator` from a server-supplied layout. This
document covers the three conditions that change what is rendered *after* the initial
layout has been built.

---

## Quick reference

| What happens | When | Otherwise |
| --- | --- | --- |
| BMI is recalculated | `Height` or `Weight` changes | no other field change triggers anything |
| SK spinner is populated | user is FO/PO **and** the cache descriptor is a String | spinner stays empty |
| SS spinner is populated | same guards **and** an SK is already selected | spinner stays empty |
| A spinner's options are injected | response is SUCCESS, data is non-null, mapped list is non-empty | spinner left as-is, no placeholder |
| Height/weight are prefilled | rendering completes, **or** `NCD_SERVICE_PROVIDED` is set to YES — and service history returns a pair | fields stay empty and editable |
| Height is read-only | a height came back from service history | height stays editable |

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

## 2. Shasthya Kormi / Shasthya Shebika spinner cascade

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

## 3. Height / weight prefill from service history

Two triggers call `prefillHeightAndWeightFromObservations()`:

| Trigger | Condition |
| --- | --- |
| `onRenderingComplete()` | always, once the form has finished rendering |
| `onUpdateInstruction(id, selectedId)` | `id == NCD_SERVICE_PROVIDED` **and** `selectedId` equals `YES`, case-insensitive |

What it renders:

| Condition | Effect |
| --- | --- |
| `viewModel.getLatestHeightWeightFromServiceHistory()` returns `null` | returns immediately — both fields stay empty and editable |
| returns a height/weight pair | `AssessmentUtil.prefillHeightAndWeight(formGenerator, height, weight, isHeightReadOnly = height != null)`, then `viewModel.renderBMIValue(...)` |
| `height != null` | the height field is rendered **read-only**; weight remains editable |
| `height == null` and weight present | height remains editable |
