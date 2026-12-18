# RMNCH — PNC form conditional rendering

Source: `app/src/main/java/org/medtroniclabs/uhis/ui/assessment/fragment/AssessmentRMNCHFragment.kt`

One fragment serves three RMNCH workflows, selected by `viewModel.workflowName`. This
document covers the **PNC** path only — the branches reached when `workflowName == RMNCH.PNC`.

Visit numbers are 1-based: `pncVisitNo + 1` for the current PNC visit, while
`getAncVisitNumberForPnc()` returns the stored ANC count **without** the `+ 1`.

---

## Quick reference

### What is shown, by visit number

| Field / section | 1st visit, no prior ANC | 1st visit, prior ANC | Subsequent visits |
| --- | --- | --- | --- |
| Pregnancy history card + `ID_PARITY` | shown | hidden, values reset | hidden, values reset |
| `ID_KNOWN_HTN`, `ID_ECLAMPSIA`, `ID_DM_PATIENT`, `ID_GDM_PATIENT` | shown, editable, blank | shown, **disabled**, answered from ANC data | **hidden**, answered from stored `pncIllness` |
| `ID_ON_TREATMENT_HTN_ECLAMPSIA` | shown when HTN **or** eclampsia is yes — otherwise hidden and reset | same | same |
| `ID_ON_TREATMENT_DM_GDM` | shown when DM **or** GDM is yes — otherwise hidden and reset | same | same |

### When a field becomes mandatory

| Field | Mandatory when |
| --- | --- |
| `ID_HEMOGLOBIN` | 1st visit with no prior ANC; **or** delivery complications include "Excessive bleeding"; **or** ANC recorded Anemia; **or** stored anemia is Moderate/Severe; **or** heavy bleeding is selected in postpartum danger signs |
| `ID_BLOOD_SUGAR`, `ID_FASTING_BLOOD_SUGAR`, `ID_RANDOM_BLOOD_SUGAR` | 1st visit with no prior ANC; **or** ANC recorded DM or GDM; **or** stored `pncIllness` has DM yes, GDM yes, or high blood sugar |

### What status is appended to a title, and when

| Field | Status | Condition |
| --- | --- | --- |
| `ID_IFA_TABLETS` | Gap | consumed `<` days since delivery |
| `ID_CALCIUM_TABLETS` | Gap | consumed `<` days since delivery |
| `ID_VITAMIN_A_CONSUMED` | Gap | value is **not** yes |
| `ID_FAMILY_PLANNING_METHODS` | Gap | value is `None` |
| `ID_POSTPARTUM_DANGER_SIGNS` | High Risk | list non-empty **and** first entry is not `None` |
| `ID_ECLAMPSIA`, `ID_KNOWN_HTN`, `ID_GDM_PATIENT`, `ID_DM_PATIENT` | High Risk | value is yes |
| `ID_HEMOGLOBIN` | Severe / Moderate / Mild Anemia | value `> 0`; Severe if Hb &lt; 7; Moderate if Hb &lt; 10; Mild if Hb &lt; 11. Same bands for form status, referral, and summary counseling |
| `ID_TEMPERATURE` | High Fever / Fever | `>=` high threshold / within the fever range |
| `ID_PULSE` | Abnormal | above high **or** below low threshold |
| `ID_URINARY_BILIRUBIN` | High Risk | value is present |
| `SYSTOLIC` | High Risk | `systolic > 0` **and** (BP high **or** (edema present **and** albumin positive)) |
| `DIASTOLIC` | High Risk | `diastolic > 0` **and** the same trigger |
| `ID_EDEMA` | High Risk | edema present **and** (BP high **or** albumin positive) |
| `ID_URINARY_ALBUMIN` | High Risk | albumin positive **and** (BP high **or** edema present) |
| `ID_FASTING_BLOOD_SUGAR` | High Risk | `>= 7.0` |
| `ID_RANDOM_BLOOD_SUGAR` | High Risk | `>= 11.1` |

Every status above has an explicit clear path, so it disappears when its condition stops
holding. Days since delivery is unavailable when the pregnancy detail has no delivery date,
in which case neither tablet gap is shown.

### Previous-value annotation

| Field | Shown when |
| --- | --- |
| `ID_HEMOGLOBIN` | current parses, previous parses, **and** current `<` previous |

---

## 1. Layout filtering and container reveal

| Condition | Effect |
| --- | --- |
| PNC workflow | fields with `isSummary == true` are **excluded** before `populateViews` |
| PNC workflow, in `initView` | `PregnancyDetailsRMNCHFragment` is hosted in `pregnancyDetailsFragmentContainer` |
| `onRenderingComplete()` | `bioDataFragmentContainer` and `pregnancyDetailsFragmentContainer` are shown — both stay hidden until the form has rendered |
| `onRenderingComplete()` and `pregnancyDetailLiveData.isInitialized` | `managePncFormBasedOnPregnancyDetail(...)` runs immediately |
| `pregnancyDetailLiveData` emits | the same function runs again |

---

## 2. Pregnancy history card

| Condition | Effect |
| --- | --- |
| PNC visit `<= 1` **and** ANC visit count `< 1` | the pregnancy-history card is shown, and `ID_PARITY` is shown — the member has no PW profile and no ANC, so parity is asked here |
| otherwise | the card is hidden, **and** every child inside it is reset via `resetChildViews(...)` then hidden |

---

## 3. Illness fields by visit number

### 3a. First PNC visit with prior ANC (`visit <= 1`, ANC count `> 0`)

For each of `ID_KNOWN_HTN`, `ID_ECLAMPSIA`, `ID_DM_PATIENT`, `ID_GDM_PATIENT`:

| Step | Effect |
| --- | --- |
| `disablePncIllnessView(id)` | the field and both Yes/No radio buttons are disabled — visible but not editable |
| `setPncIllnessValue(id) { ... }` | the Yes or No radio is checked from the ANC-recorded `pregnantWomanExistingIllness` string (`contains("HTN")`, `"Eclampsia"`, `"DM"`, `"GDM"`, case-insensitive) |

### 3b. First PNC visit with no prior ANC (`visit <= 1`, ANC count `== 0`)

No autopopulation and no disabling — the fields are asked fresh. Both blood sugar and
hemoglobin become mandatory (§4).

### 3c. Subsequent visits (`visit > 1`)

| Target | Effect |
| --- | --- |
| `ID_KNOWN_HTN`, `ID_ECLAMPSIA`, `ID_DM_PATIENT`, `ID_GDM_PATIENT` | all four hidden outright |
| the same four values | re-selected from the stored `pncIllness` JSON on the pregnancy detail, so they still reach the result map while hidden |

The `pncIllness` JSON is parsed with `JsonParser` and each key read with `.asString` /
`.asBoolean`; the anemia level is read through a `try/catch` that falls back to
`AnemiaLevel.None`.

---

## 4. Mandatory markers

`formGenerator.markMandatory(...)` is applied at the end of
`managePncFormBasedOnPregnancyDetail`, so the asterisk state is recomputed on every
pregnancy-detail emission.

**Hemoglobin** — mandatory when any of:

| Condition | Visit |
| --- | --- |
| `complicationsDuringDelivery` contains "Excessive bleeding" | first |
| `highRiskPregnantWoman` contains "Anemia" | first, with prior ANC |
| no prior ANC at all (first SK interaction is at PNC) | first |
| stored anemia level is `Moderate` or `Severe` | subsequent |
| heavy bleeding selected in postpartum danger signs | any — see below |

On a change to `ID_POSTPARTUM_DANGER_SIGNS`, hemoglobin is re-marked as
`haveHeavyBleeding || mandatoryHemoglobin`, so a heavy-bleeding selection adds the
requirement without clearing one already set.

**Blood sugar** (`ID_BLOOD_SUGAR`, `ID_FASTING_BLOOD_SUGAR`, `ID_RANDOM_BLOOD_SUGAR`) —
mandatory when:

| Condition | Visit |
| --- | --- |
| ANC recorded DM | first, with prior ANC |
| ANC recorded GDM | first, with prior ANC |
| no prior ANC at all | first |
| stored `pncIllness` has DM `yes`, GDM `yes`, **or** `isHighBloodSugar` true | subsequent |

Note the DM and GDM assignments in the first-visit branch each **overwrite**
`bloodSugarMandatory` rather than OR-ing into it, so the GDM check is what survives when
both run.

---

## 5. On-treatment field visibility

Two radio groups appear only when their driving conditions are answered "yes":

| Field | Shown when |
| --- | --- |
| `ID_ON_TREATMENT_HTN_ECLAMPSIA` | `ID_KNOWN_HTN` **or** `ID_ECLAMPSIA` equals yes |
| `ID_ON_TREATMENT_DM_GDM` | `ID_DM_PATIENT` **or** `ID_GDM_PATIENT` equals yes |

When neither condition holds, the helper calls `resetChildViews(...)` before hiding, so any
previously chosen on-treatment answer is cleared. Recomputed on a change to `ID_ECLAMPSIA`,
`ID_KNOWN_HTN`, `ID_GDM_PATIENT` or `ID_DM_PATIENT`.

---

## 6. Status suffixes on field titles

`handlePncFieldStatusUpdate` evaluates a field and calls
`AssessmentUtil.updateFieldTitleWithStatus`, which restores the original title when the
status is null. `ID_IFA_TABLETS` and `ID_CALCIUM_TABLETS` are passed as text-label fields.

### When statuses are recomputed

| Changed field | Recomputes |
| --- | --- |
| `ID_IFA_TABLETS_CONSUMED` → `ID_IFA_TABLETS`; `ID_CALCIUM_TABLETS_CONSUMED` → `ID_CALCIUM_TABLETS` | the tablet field, not the changed field |
| `ID_VITAMIN_A_CONSUMED`, `ID_FAMILY_PLANNING_METHODS`, `ID_TEMPERATURE`, `ID_URINARY_BILIRUBIN`, `ID_PULSE`, `ID_HEMOGLOBIN`, `ID_POSTPARTUM_DANGER_SIGNS` | that field only |
| `ID_ECLAMPSIA` | that field, plus on-treatment visibility (§5) |
| `ID_KNOWN_HTN` | that field, plus the BP highlight (§7) and on-treatment visibility |
| `ID_GDM_PATIENT`, `ID_DM_PATIENT` | that field, plus the blood-sugar highlight (§8) and on-treatment visibility |

Unlike ANC, PNC has no full-sweep equivalent of `updateAllFieldStatuses()`.

### Per-field status conditions

| Field | Status | Condition |
| --- | --- | --- |
| `ID_IFA_TABLETS` | Gap | days since delivery is known **and** `ID_IFA_TABLETS_CONSUMED` `<` that number |
| `ID_CALCIUM_TABLETS` | Gap | same rule with `ID_CALCIUM_TABLETS_CONSUMED` |
| `ID_VITAMIN_A_CONSUMED` | Gap | value is **not** yes |
| `ID_FAMILY_PLANNING_METHODS` | Gap | value is `None` |
| `ID_POSTPARTUM_DANGER_SIGNS` | High Risk | the list is non-empty **and** its first entry is not `None` |
| `ID_ECLAMPSIA`, `ID_KNOWN_HTN`, `ID_GDM_PATIENT`, `ID_DM_PATIENT` | High Risk | value is yes |
| `ID_HEMOGLOBIN` | Severe / Moderate / Mild Anemia | value `> 0`; Severe if Hb &lt; 7; Moderate if Hb &lt; 10; Mild if Hb &lt; 11. Same bands for form status, referral, and summary counseling |
| `ID_TEMPERATURE` | High Fever / Fever | shares the ANC temperature evaluator |
| `ID_PULSE` | Abnormal | shares the ANC pulse evaluator |
| `ID_URINARY_BILIRUBIN` | High Risk | value is `present` |

Days since delivery is derived from the pregnancy detail's `dateOfDelivery`; when it is
unavailable both tablet evaluators return null and no gap is shown.

### Previous-value annotation

| Field | Shown when |
| --- | --- |
| `ID_HEMOGLOBIN` | current and previous both parse **and** current `<` previous |

No other PNC field carries a previous-value annotation.

---

## 7. Blood pressure high-risk highlight

`handlePncBpHighRiskHighlight()` runs on a change to `ID_EDEMA`, `ID_URINARY_ALBUMIN`,
`ID_KNOWN_HTN`, `SYSTOLIC` or `DIASTOLIC`. It sets or clears the High Risk suffix on four
fields in one pass, using a shared trigger:

```
bpHighRiskTrigger = isHighBp || (edema present && albumin positive)
```

| Field | High Risk when |
| --- | --- |
| `SYSTOLIC` | `systolic > 0` **and** `bpHighRiskTrigger` |
| `DIASTOLIC` | `diastolic > 0` **and** `bpHighRiskTrigger` |
| `ID_EDEMA` | edema present **and** (BP high **or** albumin positive) |
| `ID_URINARY_ALBUMIN` | albumin positive **and** (BP high **or** edema present) |

Each has an explicit `else` branch that restores the plain title, so the highlight clears as
soon as the condition stops holding. `isHighBp` is delegated to
`PNCAssessmentEvaluator.isHighBp(systolic, diastolic)`.

---

## 8. Blood sugar high-risk highlight

`handlePncBloodSugarHighRiskHighlight()` runs on a change to `ID_FASTING_BLOOD_SUGAR`,
`ID_RANDOM_BLOOD_SUGAR`, `ID_GDM_PATIENT` or `ID_DM_PATIENT`:

| Field | High Risk when |
| --- | --- |
| `ID_FASTING_BLOOD_SUGAR` | `>= 7.0` |
| `ID_RANDOM_BLOOD_SUGAR` | `>= 11.1` |

Both thresholds are inline literals here, unlike the ANC blood-sugar thresholds, which come
from `AssessmentDefinedParams`. Each has an `else` branch restoring the plain title.
