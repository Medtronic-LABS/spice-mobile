# RMNCH — ANC form conditional rendering

Source: `app/src/main/java/org/medtroniclabs/uhis/ui/assessment/fragment/AssessmentRMNCHFragment.kt`

One fragment serves three RMNCH workflows, selected by `viewModel.workflowName`. This
document covers the **ANC** path only — the branches reached when `workflowName == RMNCH.ANC`.

---

## Quick reference

### What is shown, by visit number and gestational age

"age" = gestational age in weeks, **null** when LMP is unavailable.

| Field | Shown when | Note |
| --- | --- | --- |
| `PREVIOUS_PREGNANCY_COMPLICATIONS` | visit 1 **and** gravida `> 1` | |
| `HEIGHT` | visit 1 | |
| `BMI` | visit 1 **and** (age null **or** `< 12`) | BMI is only recalculated while visible |
| `EDEMA` | age `>= 12` | hidden when age is null |
| `FUNDAL_HEIGHT` | age `>= 24` | hidden when age is null |
| Folic acid (3 fields) | age null **or** `<= 12` | |
| IFA (3 fields) | age null **or** `> 12` | |
| Calcium (3 fields) | age null **or** `> 12` | |
| `DANGER_SIGNS_EXPERIENCED_12` | age null **or** `<= 12` | |
| `DANGER_SIGNS_EXPERIENCED_13_27` | `13 <= age <= 27` | hidden when age is null |
| `DANGER_SIGNS_EXPERIENCED_28_40` | `28 <= age <= 40` | hidden when age is null |
| `GROUP_DANGER_SIGNS_RISK_IDENTIFICATION` | any danger-signs field is shown | |
| `ULTRASOUND`, `ANC_FROM_MEDICAL_DOCTOR` | age `>= 28` | hidden when age is null |
| `BLOOD_SUGAR_FASTING` | blood sugar type is Fasting | the Random field is cleared and removed |
| `BLOOD_SUGAR_RANDOM` | blood sugar type is Random | the Fasting field is cleared and removed |
| `PREGNANT_WOMAN_ON_TREATMENT` | existing illness is answered and `None` is **not** among the selections | |

### What status is appended to a title, and when

| Field | Status | Condition |
| --- | --- | --- |
| `SYSTOLIC` | High Risk | `>= HIGH_BP_SYSTOLIC_THRESHOLD` (0 → none) |
| `DIASTOLIC` | High Risk | `>= HIGH_BP_DIASTOLIC_THRESHOLD` (0 → none) |
| `EDEMA` | High Risk | present **and** (BP high **or** albumin present) |
| `URINARY_ALBUMIN` | High Risk | present **and** (BP high **or** edema present) |
| `URINARY_SUGAR`, `URINARY_BILIRUBIN` | High Risk | value is present |
| `TEMPERATURE` | High Fever / Fever | `>=` high threshold / within the fever range |
| `PULSE` | Abnormal | above high **or** below low threshold |
| `HEMOGLOBIN` | Severe / Moderate / Mild Anemia | Severe if Hb &lt; 7; Moderate if Hb &lt; 10; Mild if Hb &lt; 11 (0 → none). Same bands for form status, referral, and summary counseling |
| `HEIGHT` | High Risk | `< 145.0` |
| `WEIGHT` | Non-Emergency Referral (+ weight-gain status) | `< 45.0`; a gain status may be appended, joined with `", "` |
| `BLOOD_SUGAR_FASTING` / `_RANDOM` | High Risk | at or above its threshold |
| Folic acid / IFA / Calcium tablets | Gap | matching `*_TOTAL_CONSUMED` `< TABLET_CONSUMPTION_THRESHOLD` |
| `ANC_FROM_MEDICAL_DOCTOR` | Gap | value `no` **and** age `> 36` |
| `ULTRASOUND` | Gap | value `notDone` **and** age `> 36` |
| `FACILITY_IDENTIFIED_FOR_DELIVERY` | High Risk | home delivery at any age, **or** not identified with age `>= 13` |
| `PREGNANT_WOMAN_ON_TREATMENT` | High Risk | a treatment dialog has been used **and** some selected illness has no matching treatment |
| `FUNDAL_HEIGHT` | — | delegated to `ANCAssessmentEvaluator` |

A null status restores the plain title, so every status above clears itself when its
condition stops holding.

### Previous-value annotation

| Field | Shown when |
| --- | --- |
| `WEIGHT`, `HEMOGLOBIN`, `FUNDAL_HEIGHT` | current value parses, previous parses, **and** current `<` previous |

---

## 1. Layout filtering and container reveal

| Condition | Effect |
| --- | --- |
| ANC workflow | fields with `isSummary == true` are **excluded** before `populateViews` |
| ANC workflow, in `initView` | `PregnancyDetailsRMNCHFragment` is hosted in `pregnancyDetailsFragmentContainer` |
| `onRenderingComplete()` | `bioDataFragmentContainer` is shown, and `pregnancyDetailsFragmentContainer` is shown — both stay hidden until the form has rendered |
| `onRenderingComplete()` and `pregnancyDetailLiveData.isInitialized` | `updateANCConditionalFieldVisibility()` + `updateAllFieldStatuses()` run immediately |
| `pregnancyDetailLiveData` emits | the same two functions run again |

---

## 2. Field visibility by visit number and gestational age

`updateANCConditionalFieldVisibility()`. Gestational age comes from
`calculateGestationalAgeInWeeks()`, derived from the pregnancy detail's LMP; it is **null**
when LMP is unavailable or parsing throws.

| Field(s) | Shown when |
| --- | --- |
| `PREVIOUS_PREGNANCY_COMPLICATIONS` | visit == 1 **and** `gravida > 1` |
| `HEIGHT` | visit == 1 |
| `BMI` | visit == 1 **and** (age is null **or** `< 12` weeks) |
| `EDEMA` | age is non-null **and** `>= 12` weeks |
| `FUNDAL_HEIGHT` | age is non-null **and** `>= 24` weeks |
| `FOLIC_ACID_TABLETS`, `FOLIC_ACID_TOTAL_CONSUMED`, `FOLIC_ACID_PROVIDED` | age is null **or** `<= 12` weeks |
| `IFA_TABLETS`, `IFA_TOTAL_CONSUMED`, `IFA_PROVIDED` | age is null **or** `> 12` weeks |
| `CALCIUM_TABLETS`, `CALCIUM_TOTAL_CONSUMED`, `CALCIUM_PROVIDED` | age is null **or** `> 12` weeks |
| `DANGER_SIGNS_EXPERIENCED_12` | age is null **or** `<= 12` weeks |
| `DANGER_SIGNS_EXPERIENCED_13_27` | age is non-null **and** `13 <= age <= 27` |
| `DANGER_SIGNS_EXPERIENCED_28_40` | age is non-null **and** `28 <= age <= 40` |
| `GROUP_DANGER_SIGNS_RISK_IDENTIFICATION` | any of the three danger-sign fields is shown |
| `ULTRASOUND`, `ANC_FROM_MEDICAL_DOCTOR` | age is non-null **and** `>= 28` weeks |

**Server-editable (UHIS-3411).** For the fields in the gestational-age rows (edema, fundal height, folic acid, IFA, calcium, the three danger-sign fields, ultrasound, ANC-from-doctor), a `contextRule` on the form field replaces the rule in the table above: `{"context":"gestationalWeeks", greaterThan / greaterThanOrEqual / lessThan / lessThanOrEqual, "whenUnknown":"show"|"hide"}`. A field without one, or with another context, keeps the rule in the table. The visit-number rows and the danger-sign group row stay in code.

A null gestational age is **not** neutral: it shows BMI, folic acid, IFA, calcium and
danger-signs-12, and hides edema, fundal height, ultrasound and ANC-from-doctor.

`updateFieldVisibility` only toggles visibility — it does not reset values, unlike the
on-treatment helper in §4.

---

## 3. Blood sugar type toggle

On a change to `BLOOD_SUGAR`:

| Selected value | Effect |
| --- | --- |
| `VALUE_FASTING` | `BLOOD_SUGAR_FASTING` shown; `BLOOD_SUGAR_RANDOM` hidden, its EditText cleared, **and** its key removed from the result map |
| `VALUE_RANDOM` | `BLOOD_SUGAR_RANDOM` shown; `BLOOD_SUGAR_FASTING` hidden, cleared, and removed from the result map |
| anything else | neither branch runs — both fields keep their current state |

---

## 4. Existing illness → on-treatment

On a change to `PREGNANT_WOMAN_EXISTING_ILLNESS`:

| Condition | Effect |
| --- | --- |
| any selection has value `None` | `PREGNANT_WOMAN_ON_TREATMENT` hidden |
| otherwise | `PREGNANT_WOMAN_ON_TREATMENT` shown |
| always | `ancSelectedTreatment` reset to `false`, and the on-treatment selections cleared via `validateCheckboxDialogue(..., arrayListOf(), true)` |

Status is then recomputed for `SYSTOLIC`, `DIASTOLIC`, `BLOOD_SUGAR_FASTING`,
`BLOOD_SUGAR_RANDOM`, `PREGNANT_WOMAN_ON_TREATMENT`, plus a full `updateAllFieldStatuses()`.

### Treatment dialog options

When the on-treatment checkbox dialog opens, its options are **built from the illness
selections** rather than from its own `optionsList`:

| Step | Rule |
| --- | --- |
| 1 | take the current `PREGNANT_WOMAN_EXISTING_ILLNESS` selections, lowercased, dropping `None` |
| 2 | filter the illness field's `optionsList` down to those values |
| 3 | append the treatment field's own `optionsList` (the "not taking any treatment" option) |

Selecting anything in this dialog sets `ancSelectedTreatment = true`, which gates the
on-treatment status in §5.

---

## 5. Status suffixes on field titles

Field titles carry an appended status (e.g. "High Risk", "Gap"). `handleAncFieldStatusUpdate`
evaluates a field and calls `AssessmentUtil.updateFieldTitleWithStatus`, which restores the
original title when the status is null. `FOLIC_ACID_TABLETS`, `IFA_TABLETS` and
`CALCIUM_TABLETS` are passed as text-label fields, since their tag has no title suffix.

### When statuses are recomputed

| Changed field | Recomputes |
| --- | --- |
| `SYSTOLIC`, `DIASTOLIC` | that field **plus** a full `updateAllFieldStatuses()` (BP affects edema and urinary albumin) |
| `PREGNANT_WOMAN_EXISTING_ILLNESS` | full sweep plus the five fields in §4 |
| `PREGNANT_WOMAN_ON_TREATMENT`, `EDEMA`, `URINARY_ALBUMIN` | full sweep |
| `FOLIC_ACID_TOTAL_CONSUMED` → `FOLIC_ACID_TABLETS`; `IFA_TOTAL_CONSUMED` → `IFA_TABLETS`; `CALCIUM_TOTAL_CONSUMED` → `CALCIUM_TABLETS` | the tablet field, not the changed field |
| `BLOOD_SUGAR_FASTING`, `BLOOD_SUGAR_RANDOM`, `ANC_FROM_MEDICAL_DOCTOR`, `ULTRASOUND`, `TEMPERATURE`, `PULSE`, `FUNDAL_HEIGHT`, `HEMOGLOBIN`, `URINARY_SUGAR`, `URINARY_BILIRUBIN`, `FACILITY_IDENTIFIED_FOR_DELIVERY`, `Weight`, `Height` | that field only |

`updateAllFieldStatuses()` always re-evaluates the dependent fields (edema, urinary albumin,
the three tablet fields, ANC-from-doctor, ultrasound, systolic, diastolic, both blood sugars,
on-treatment), and re-evaluates temperature, pulse, fundal height, hemoglobin, urinary sugar,
urinary bilirubin and facility-identified **only if they already hold a value**.

### Per-field status conditions

| Field | Status | Condition |
| --- | --- | --- |
| `PREGNANT_WOMAN_ON_TREATMENT` | High Risk | `ancSelectedTreatment` is true **and** some selected illness (excluding `None`) has no matching treatment selection |
| `SYSTOLIC` | High Risk | `>= HIGH_BP_SYSTOLIC_THRESHOLD`; a value of 0 yields no status |
| `DIASTOLIC` | High Risk | `>= HIGH_BP_DIASTOLIC_THRESHOLD`; 0 yields none |
| `EDEMA` | High Risk | value is `present` **and** (BP is high **or** urinary albumin is `present`) |
| `URINARY_ALBUMIN` | High Risk | value is `present` **and** (BP is high **or** edema is `present`) |
| `TEMPERATURE` | High Fever | `>= TEMP_HIGH_FEVER_THRESHOLD` |
| `TEMPERATURE` | Fever | between `TEMP_FEVER_MIN_THRESHOLD` and `TEMP_FEVER_MAX_THRESHOLD` inclusive |
| `PULSE` | Abnormal | `> PULSE_HIGH_THRESHOLD` **or** `< PULSE_LOW_THRESHOLD`; 0 yields none |
| `HEMOGLOBIN` | Severe / Moderate / Mild Anemia | Severe if Hb &lt; 7; Moderate if Hb &lt; 10; Mild if Hb &lt; 11 (0 → none). Same bands for form status, referral, and summary counseling |
| `URINARY_SUGAR`, `URINARY_BILIRUBIN` | High Risk | value is `present` |
| `FOLIC_ACID_TABLETS`, `IFA_TABLETS`, `CALCIUM_TABLETS` | Gap | the matching `*_TOTAL_CONSUMED` parses as an Int **and** is `< TABLET_CONSUMPTION_THRESHOLD` |
| `ANC_FROM_MEDICAL_DOCTOR` | Gap | value is `no` **and** gestational age `> 36` weeks |
| `ULTRASOUND` | Gap | value is `notDone` **and** gestational age `> 36` weeks |
| `BLOOD_SUGAR_FASTING` | High Risk | `>= BLOOD_SUGAR_FASTING_THRESHOLD` |
| `BLOOD_SUGAR_RANDOM` | High Risk | `>= BLOOD_SUGAR_RANDOM_THRESHOLD` |
| `FACILITY_IDENTIFIED_FOR_DELIVERY` | High Risk | `FACILITY_HOME_DELIVERY` at any age, **or** `FACILITY_NOT_IDENTIFIED` with gestational age `>= 13` weeks |
| `HEIGHT` | High Risk | `< 145.0` |
| `WEIGHT` | Non-Emergency Referral, and/or a weight-gain status | `< 45.0` adds the referral status; `ANCAssessmentEvaluator.evaluateAncWeightStatus(...)` may add another. Both are joined with `", "` |
| `FUNDAL_HEIGHT` | — | delegated to `ANCAssessmentEvaluator.evaluateFundalHeightStatus(value, gestationalAge)` |

Note the BP reads inside the edema and urinary-albumin evaluators cast the result-map values
with `as? String` then `.toDouble()`, defaulting to `0.0` — unlike the systolic and diastolic
evaluators, which use `CommonUtils.getDoubleOrNull`.

---

## 6. Previous-value annotation

Alongside the status, `handleFieldStatusUpdate` passes a previous value into the title when
the current entry has **dropped** relative to the last assessment:

| Field | Shown when |
| --- | --- |
| `WEIGHT` | current and previous both parse **and** current `<` previous |
| `HEMOGLOBIN` | same rule |
| `FUNDAL_HEIGHT` | same rule |

Any other field, or a missing previous assessment, yields null and no annotation.

---

## 7. BMI calculation gated on visibility

On a change to `Screening.Weight` or `Screening.Height`:

| Condition | Effect |
| --- | --- |
| `formGenerator.isViewVisible(BMI)` | `viewModel.renderBMIValue(...)` runs |
| BMI hidden (visit > 1, or gestational age `>= 12` weeks — see §2) | BMI is **not** recalculated |

The field's own status update runs either way.

---

## 8. Existing-illness prefill on later visits

Inside `updateANCConditionalFieldVisibility()`:

| Condition | Effect |
| --- | --- |
| visit number `> 1` **and** the pregnancy detail carries `pregnantWomanExistingIllness` | that stored list is matched against the field's `optionsList` and written back through `validateCheckboxDialogue`, pre-selecting the illnesses recorded at the previous visit |
| visit == 1, or no stored illness | nothing is prefilled |
