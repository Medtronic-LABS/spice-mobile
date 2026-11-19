# Pregnancy Outcome assessment form — conditional rendering

Source: `app/src/main/java/org/medtroniclabs/uhis/ui/assessment/fragment/AssessmentPregnancyOutcomeFragment.kt`

The Pregnancy Outcome form is rendered by `FormGenerator` from a server-supplied layout, and
is the only assessment entry screen that also **builds views by hand** — a dynamic set of
"baby" cards inflated directly into `binding.llForm`. Conditions therefore fall into two
groups: those that toggle generated fields by tag, and those that govern the hand-built
cards.

---

## Quick reference

### What is shown or hidden

| Field / section | Shown when | Hidden when |
| --- | --- | --- |
| Any field with `isSummary == true` | never on this screen | always — filtered out before render |
| `ID_DELIVERY_OUTCOMES` | pregnancy outcome type is `LIVE_BIRTH` | not re-hidden by this branch |
| `ID_BIRTH_ATTENDANT` | place is `HOME` **and** mode is not caesarean | place is not `HOME`, **or** mode is caesarean — values are reset on hide |
| Baby cards (`1..n`) | live-birth count `> 0`, clamped to `maximumBabyAllowed` | count `<= 0` |
| Baby name (per card) | `IS_BABY_ALIVE` is not `NO` | `IS_BABY_ALIVE` is `NO` |
| Cause of neonatal death (per card) | `IS_BABY_ALIVE` is `NO` | otherwise — stored value and text are cleared |

### What is calculated, filtered or annotated

| What | When |
| --- | --- |
| `maximumBabyAllowed` overridden | the `ID_LIVE_BIRTH_NUMBERS` field carries a `maxValue` |
| Toast "max babies allowed" | entered count exceeds `maximumBabyAllowed` |
| Baby data discarded | the count is reduced — entries above the new count are pruned |
| Default baby name filled | mother's name is available **and** that baby has no name yet (never overwrites an edit) |
| ` (preterm birth)` suffix on Date of Delivery | delivery date **and** EDD are both present **and** gestational age `< 37` weeks |
| Preterm suffix cleared | no delivery date, no EDD, `>= 37` weeks, or a parse failure |
| Cesarean Mode of Delivery chip (`updateCesareanOptionVisibility`) | Hidden (`gone`) when place is `HOME`; shown again for facility places. If Cesarean was selected and place becomes `HOME`, the selection is cleared. Also reapplied when Mode of Delivery changes: `SingleSelectionCustomView` rebuilds all Mode chips from the full option list after a tap, which would show Cesarean again unless the Home visibility rule is reapplied |
| `CAUSE_OF_DEATH` options filtered | `obstructedLabor` only when time of death is during childbirth; `unsafeAbortion` only when before delivery |
| Stored cause-of-death selections re-filtered | the dialog opens, **and** again whenever `TIME_OF_DEATH` changes |
| Baby field errors shown | at submit — name invalid for a living baby, is-alive blank, sex blank, or cause blank for a deceased baby |

---

## 1. Layout filtering before render

Applied in the `formLayoutsLiveData` observer, before `populateViews` is called:

| Condition | Effect |
| --- | --- |
| `formLayout.isSummary == true` | the field is **excluded** from the entry form — `populateViews` receives `data.formLayout.filter { it.isSummary != true }` |
| field with `id == ID_LIVE_BIRTH_NUMBERS` has a `maxValue` | `maximumBabyAllowed` is set from it, overriding the `PregnancyOutcome.MAX_BABIES` default |

After rendering, `storeOriginalDateOfDeliveryTitle()` captures the Date of Delivery title
with any trailing ` (Status)` suffix stripped, so §5 can re-apply or clear it later.

---

## 2. Value-change re-render

The lambda passed to `FormGenerator` has four branches:

| Changed field | Effect |
| --- | --- |
| `ID_LIVE_BIRTH_NUMBERS` | `updateBabySections(count)` — rebuilds the baby cards (§3). A non-numeric or absent value is read as `0` |
| `DATE_OF_DELIVERY` | `checkAndUpdatePretermStatus()` (§5) |
| `ID_PREGNANCY_OUTCOME_TYPE` | when the value is `PregnancyOutcomeType.LIVE_BIRTH`, `ID_DELIVERY_OUTCOMES` is made visible — inside `binding.llForm.post { }`. The in-code comment explains why: selecting maternal death and then live birth leaves a dependency conflict that keeps delivery outcomes hidden, so the show is deferred by a post |
| `PLACE_OF_DELIVERY` **or** `ID_MODE_OF_DELIVERY` | `updateCesareanOptionVisibility` — hides/shows Cesarean by tag (`cesareanSection_modeOfDelivery`) from current place, and clears Cesarean if place is `HOME` and it was selected; then recomputes `ID_BIRTH_ATTENDANT` visibility (table below). Called for both fields: Place applies the Home rule; Mode reapplies it because tapping a Mode option rebuilds all Mode chips from the full form option list (including Cesarean), which would make a previously hidden Cesarean chip visible again |

Birth attendant visibility — both inputs are read on either change:

| Place of delivery | Mode of delivery | `ID_BIRTH_ATTENDANT` |
| --- | --- | --- |
| `HOME` | `CESAREAN_SECTION` | hidden, **and** `formGenerator.resetChildViews(it)` clears any entered values |
| `HOME` | anything else | visible |
| anything else | — | hidden, **and** child views reset |

---

## 3. Dynamic baby sections (`updateBabySections`)

| Condition | Effect |
| --- | --- |
| `count > maximumBabyAllowed` | a Toast is shown (`max_babies_allowed`), and the count is clamped — `effectiveCount = count.coerceIn(0, maximumBabyAllowed)` |
| always | the existing `newbornDynamicContainer` is removed from `llForm` before rebuilding |
| babies above `effectiveCount` | their entries are dropped from `babyDataMap`, so reducing the count discards that data |
| `effectiveCount <= 0` | returns after the cleanup — no container is added |
| otherwise | one card per baby, `1..effectiveCount`, added to a new vertical container |

Insertion point:

| Condition | Effect |
| --- | --- |
| a view tagged `COUNSELLING_ADVERSE_EVENT + rootSuffix` exists | the container is inserted **at that index**, i.e. immediately before the counselling card |
| it does not exist | the container is appended at the end of the form |

Each card is rebuilt from `babyDataMap`, so values entered before a count change are
restored rather than lost — except for the pruned entries above.

---

## 4. Per-baby field visibility

Each card holds four fields: baby name, is-baby-alive, sex, cause of neonatal death.
Two of them are conditional on `IS_BABY_ALIVE`.

**At card build time**, read from `babyDataMap`:

| Field | Condition | Visibility |
| --- | --- | --- |
| Baby name | `IS_BABY_ALIVE == NO` | `GONE`, otherwise `VISIBLE` |
| Cause of neonatal death | `IS_BABY_ALIVE == NO` | `VISIBLE`, otherwise `GONE` |

**On selection change**, in the is-baby-alive callback — the two fields toggle as a pair:

| Selection | Effect |
| --- | --- |
| `NO` | baby name hidden and its error cleared; cause of death shown |
| anything else | baby name shown; cause of death hidden, its stored value **removed** from `babyDataMap`, its text reset to the `cause_of_death_hint` placeholder, and its error cleared |

The cause-of-death field's display text is itself conditional: the hint string when no
causes are selected, otherwise the comma-joined option labels — culture values when
translation is enabled and a culture value is non-blank, names otherwise.

---

## 5. Preterm status suffix on Date of Delivery

`checkAndUpdatePretermStatus()` runs on a `DATE_OF_DELIVERY` change **and** whenever
`pregnancyDetailLiveData` emits, since the EDD arrives asynchronously.

| Condition | Title rendered |
| --- | --- |
| `DATE_OF_DELIVERY` is null or blank | status suffix cleared — original title restored |
| EDD (`pregnancyDetail.estimatedDeliveryDate`) is null or blank | status suffix cleared — preterm cannot be determined |
| gestational age `< 37` weeks | title gets the ` (preterm birth)` status suffix |
| otherwise | status suffix cleared |

Gestational age is `40 - (daysBetween(edd, dateOfDelivery) / 7)`, truncated to whole weeks.
Any parse failure returns null, which `isPretermDelivery` treats as **not** preterm.

---

## 6. Default baby names

Two paths populate a baby's default name, both using `putIfAbsent` semantics so a
user-entered name is never overwritten:

| Trigger | Condition |
| --- | --- |
| Card build, inside `updateBabySections` | member details already loaded and `name` non-blank → `putIfAbsent(BABY_NAME, defaultBabyName(babyIndex, motherName))` |
| `memberDetailsLiveData` emits | `populateMissingDefaultBabyNames(name)` fills only babies in `1..currentBabyCount` whose map has **no** `BABY_NAME` key, and writes the value straight into the live EditText |

This exists because member details load independently of the form, so the cards may already
be on screen when the mother's name arrives.

---

## 7. Cause-of-death options filtered by time of death

The checkbox dialog for `CAUSE_OF_DEATH` renders a **filtered** option list:

| Option | Shown only when `TIME_OF_DEATH` is |
| --- | --- |
| `CAUSE_OF_DEATH_OBSTRUCTED_LABOR` | `TIME_OF_DEATH_DURING_CHILDBIRTH` |
| `CAUSE_OF_DEATH_UNSAFE_ABORTION` | `TIME_OF_DEATH_BEFORE_DELIVERY` |
| every other option | always shown |

Already-selected values are re-filtered by the same rules before the dialog opens
(`validateCauseOfDeathSelections`), and again whenever time of death changes —
`onUpdateInstruction` calls `validateCauseOfDeathOnTimeOfDeathChange()`:

| Condition | Effect |
| --- | --- |
| filtered result differs from the stored result | the result map is updated, or the key removed entirely when nothing survives |
| nothing survives | the field's text reverts to the layout `hint`, or `cause_of_death_hint` |
| some survive | the field's text becomes `"<n> selected"` |
| filtered result is unchanged | nothing is touched |

**Which dialog is opened** (`onCheckBoxDialogueClicked`) is itself a three-way branch:

| Condition | Dialog |
| --- | --- |
| `formLayout.localDataCache != null` | opened with no `inputData` — options load from the database under that cache key |
| `id == CAUSE_OF_DEATH` | opened with the filtered options and validated selections above |
| otherwise | opened with `inputData` built from `formLayout.optionsList` |

The dialog title is `hintCulture` when translation is enabled and it is non-blank,
otherwise `hint`.

---

## 8. Validation-driven error rendering

`validateBabyFields()` runs at the start of `onFormSubmit` and returns early — blocking
submission and scrolling the form to the top — if any card fails. It shows and hides error
labels per field:

| Field | Error shown when |
| --- | --- |
| Baby name | the baby is **not** marked `NO` and the name is blank or fails `PersonNameFilter.VALIDATION_PATTERN` → `error_person_name` |
| Is baby alive | value is null or blank |
| Sex | value is null or blank |
| Cause of neonatal death | the baby **is** marked `NO` and no cause is selected (null, empty list, or blank) |

When the baby is alive, the cause-of-death error is explicitly hidden rather than left
as-is. `currentBabyCount == 0` short-circuits the whole check as valid.
