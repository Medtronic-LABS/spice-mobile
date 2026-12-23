# Dashboard KPI calculation

How each card on the in-app dashboard (`ui/dashboard/DashboardFragment.kt`) gets its English label and its number.

All counts are computed **locally** from Room. Nothing comes from the backend at view time. The chain is:

`DashboardFragment` → `NCDDashBoardViewModel.fetchDashboardForDateRange` → `DashboardLocalRepository.getLocalDashboardDetails`, which calls `RoomHelperImpl.getDashboardCounts`. That runs five queries and returns their counts in one `DashboardCountsRow`:

| Query | File | Feeds |
| --- | --- | --- |
| `MemberAssessmentHistoryDao.getDashboardCounts` | `db/dao/MemberAssessmentHistoryDao.kt` | Most service KPIs |
| `MemberAssessmentHistoryDao.getMaternalDashboardCounts` | same | PW within 3 months + ANC, 3/3+ ANC, PNC within/after 72 h |
| `HouseholdDAO.getHouseholdRegisteredCount` | `db/dao/HouseholdDAO.kt` | Households Registered / Total Household |
| `HouseholdDAO.getMemberRegisteredCount` | same | Total Member |
| `FollowUpCallsDao.getTeleSupportDashboardCounts` | `db/dao/FollowUpCallsDao.kt` | Tele Support cards |

## Quick reference

"Visits" means each `MemberAssessmentHistory` row counts once, so one person seen twice counts twice. Only **3/3+ ANC Services** and **Linked to Care** count unique people. `serviceProvided` is compared lowercased.

### Services tab

| English label | Group | Shown to | Calculation |
| --- | --- | --- | --- |
| Pregnancy Registration | RMNCH | SK | Visits with `serviceProvided = 'pwprofile'` |
| ANC Services | RMNCH | SK | Visits with `serviceProvided = 'anc'` |
| PW Registered Within 3 Months and Received ANC | RMNCH | SK | Women whose latest pregnancy is open, was registered 0–90 days after LMP, and who had an ANC visit in the period. See [details](#pw-registered-within-3-months-and-received-anc) |
| 3/3+ ANC Services | RMNCH | SK | Unique women (`memberFhirId`) with an ANC visit where `ancVisitNumber = 3` in the period |
| Pregnancy Outcome | RMNCH | SK | Visits with `serviceProvided = 'pregnancyoutcome'` |
| PNC Within 72 Hours | RMNCH | SK | PNC-mother visits made on the delivery day or one of the next 3 local calendar days. See [details](#pnc-within--after-72-hours) |
| PNC After 72 Hours | RMNCH | SK | Every other PNC-mother visit, including ones with no usable delivery date |
| Highrisk Pregnant Women | RMNCH | SK | ANC visits whose `customStatus` contains `HIGH_RISK_PW` |
| Under-2 Children Counselled | RMNCH | SK | Visits with `serviceProvided = 'childhood_visit'` |
| Households Registered | RMNCH | SK | Households whose `created_at` falls in the period |
| Family Planning Counselled | RMNCH | SK | Visits with `serviceProvided` in `family_planning`, `familyplanning` |
| NCD Screening | NCDs | NCD gate, NCD-360 only | NCD visits that are the member's **first** NCD visit ever |
| NCD Referred | NCDs | NCD gate | A member's **first ever** referred NCD service, if it falls in the period |
| NCD Follow-up Assessment | NCDs | NCD gate, NCD-360 only | NCD visits that are **not** the member's first NCD visit |
| Total NCD Services | NCDs | NCD gate | NCD visits + cataract visits tagged `NCD_SERVICE_IN_CATARACT_CAMP` |
| Linked to Care | NCDs | NCD gate, NCD-360 only | Unique members enrolled in the period whose latest NCD service before enrolment was by this user. See [details](#linked-to-care) |
| Total Eye Screening | EYE | Eye-care gate | Visits with `serviceProvided = 'eye_care'`, plus NCD visits with an eye screening (any answer, "No problem" included). See [details](#total-eye-screening-ncd-part) |
| Presbyopia Positive (FO/PO) / Total Presbyopia Positive (other roles) | EYE | Eye-care gate | Visits whose `customStatus` contains `PRESBYOPIA`. FO/PO: NCD + Eye Care + Cataract visits. Other roles (SK): NCD + Eye Care visits only |
| Presbyopia Positive (NCD) | EYE | SK, eye-care gate | NCD visits whose `customStatus` contains `PRESBYOPIA` |
| Presbyopia Positive (Eye Care Only) | EYE | SK, eye-care gate | Eye-care visits whose `customStatus` contains `PRESBYOPIA` |
| Glasses Sold | EYE | Eye-care gate | Visits of **any** service whose `customStatus` contains `GLASSES_SOLD` |
| Cataract Screening | EYE | Cataract gate | Visits with `serviceProvided = 'cataract'` |
| Cataract Identified | EYE | Cataract gate | Cataract visits whose `customStatus` contains `CATARACTS` (eye disease type = Cataracts) |
| NCD Services in Cataract Camp | EYE | Cataract gate | Cataract visits tagged `NCD_SERVICE_IN_CATARACT_CAMP` |
| Patients Referred for Operation | EYE | Cataract gate | Cataract visits tagged `REFERRED_FOR_OPERATION` |
| CD Services | CD | SK | Visits with `serviceProvided = 'other_services'` |
| Total Calls | Tele Support | SK, CHCP | Calls (`FollowUpCall`) made by this user in the period. See [details](#tele-support) |
| Successful Calls | Tele Support | SK, CHCP | Those calls with status `SUCCESSFUL` |
| Unsuccessful Calls | Tele Support | SK, CHCP | Every other call (unsuccessful, unreachable, wrong number), so Successful + Unsuccessful = Total |
| Avg Call Duration (mm:ss Min) | Tele Support | SK, CHCP | Average `duration` of the successful calls, shown as mm:ss rounded to the second. An untimed call counts as 0, as in the backend's Tele Support dashboard; 00:00 when there are no successful calls |
| Total L2C | Tele Support | SK, CHCP | Unique patients enrolled in the period whose last call before enrolment, by any user, was by this user. See [details](#tele-support) |

### Demographic tab (SK only)

| English label | Calculation |
| --- | --- |
| Total Household | Same number as **Households Registered** (`householdRegisteredCount`) |
| Total Member | Members whose `created_at` falls in the period and who were created by an SK, or have no creator role |
| Total Pregnant Women | Same number as **Pregnancy Registration** (`pwprofile` visits in the period) |

All three are limited to the chosen date range.

## Who sees which card

Role checks are in `CommonUtils`. Workflow gates come from `MetaRepository.getClinicalWorkflowWorkflowNamesLower()` (forms sync).

| Condition | Rule (`DashboardFragment`) |
| --- | --- |
| SK RMNCH and CD cards, the Services/Demographic tabs | `isSk() && !isFoOrPo()` |
| Tele Support tab, programme chips | The SK rule above, or `isCHCP()` (`DashboardGating.showTeleSupportKpis`) |
| Tele Support cards | The rule above. When the server sends workflow manifests, an enabled workflow's manifest must also list the card (`tele_total_calls`, `tele_successful_calls`, `tele_unsuccessful_calls`, `tele_avg_call_duration`, `tele_total_l2c`) with the user's role in `roles.dashboard`; a card that isn't listed is hidden |
| NCD cards | FO/PO, or the user has the `NCD` clinical workflow |
| Total Eye Screening, Presbyopia Positive, Glasses Sold | FO/PO, or the user has the eye-care workflow. The two split Presbyopia cards (NCD, Eye Care Only) show for SK only |
| Cataract Screening, Cataract Identified, NCD in Cataract Camp, Referred for Operation | FO/PO, or the user has the cataract workflow |
| NCD Screening, NCD Follow-up Assessment, Linked to Care | Hidden when the facility is **not** NCD-360 (`DashboardNcdKpiPolicy`). The ViewModel also passes `includeNcd360Kpis = 0` so the SQL skips them |
| Filter button | Hidden for CHCP |

### Layout

- **SK:** two tabs, **Services** and **Demographic**. On Services, chips **All / RMNCH / NCDs / EYE / CD / Tele Support** choose a group (default **RMNCH**). **All** shows each non-empty group under a heading, in the order RMNCH, NCDs, EYE, CD, Tele Support (`dashboardRowsForSelection`).
- **CHCP:** two chips, **NCDs** (default) and **Tele Support** (`dashboardProgrammeGroupsFor`). NCDs shows every allowed card except Tele Support, as one flat list.
- **FO/PO and other roles:** no tabs or chips. One flat list of every allowed card in RMNCH → NCD → EYE → CD order. For FO/PO, RMNCH and CD are always empty.

## Filters that apply to every count

### Date range

- From and To both default to **today** (`applyTodayDefaultDatesToFields`). To can't be earlier than From or later than today.
- Choosing a new From date sets every card to **0** at once (`resetCounts` → `showPlaceholderCount`). If To is now earlier than From, To is cleared. Counts reload only when both dates are set.
- Assessment rows are matched on `date(datetime(visitDate, 'localtime'))`, the device-local calendar day. Households and members are matched on `created_at` (epoch ms) in local time.
- The share image includes the date range, "User Info: Name (ID)" and "Last Synced At: …". Those labels appear only during capture.

### Practitioner

Assessment rows count only when `practitionerId` is NULL or equals the logged-in user's FHIR id. Household and member counts have no practitioner filter. Tele Support calls count only when `calledByUserId` equals the logged-in user's id (`SecuredPreference.getUserId()`).

### SS / sub-village (Filter button)

The filter count on the button (`Filter (n)`) adds one each for: SK chosen (FO/PO only), SS chosen, sub-villages chosen.

| Filter chosen | Matching rule |
| --- | --- |
| Sub-villages | Member's sub-village (or the household's if the member's is null) is one of them. Overrides SS |
| SS, non-FO/PO | Member/household sub-village is one linked to those SS (`ShasthyaShebikaLinkedVillageEntity`) |
| SS, FO/PO (main query only) | The row's own `shasthyaShebikaId` is one of the SS; only if that is blank does the village rule apply |
| SK only (FO/PO) | Expanded to every SS under that SK, then handled as an SS filter |

The maternal query, the household/member queries and the Tele Support query always use the village rule. For a call, the patient's sub-village is the member's, else the household's, else the follow-up's `villageId`.

## Details of the complex KPIs

### NCD Screening / NCD Follow-up Assessment

For each in-range row with `serviceProvided = 'ncd'`, check for an earlier NCD row for the same `memberId`. An earlier row has an older `visitDate`, or the same date and a lower `id`.

- None earlier → **NCD Screening**
- One or more earlier → **NCD Follow-up Assessment**

The earlier-row search runs over all history, not just the date range or the practitioner. Cataract-camp NCD services aren't included in either, though they are in Total NCD Services.

### NCD Referred

A row counts when all of these hold:
- `referralStatus` is `Referred` or starts with `Referred To`
- the row is an NCD service, or a cataract row tagged `NCD_SERVICE_IN_CATARACT_CAMP`
- the member has no earlier referred NCD service (matched on `memberId` or `memberFhirId`)

Each member counts once, in the period of their first referral.

### Tele Support

All five cards come from one query over `FollowUpCall`. A call counts when `calledByUserId` is the logged-in user and `date(datetime(callDate, 'localtime'))` is in the period. The call is linked to its patient through `FollowUp.id = FollowUpCall.followUpId` and `FollowUp.memberId = HouseholdMember.fhir_id`.

**Total L2C** works per patient, from `enrollment` visits in the period that pass the SS/sub-village filter. For each, take the patient's latest call at or before the enrolment (`datetime(callDate) <= datetime(visitDate)`, latest first, ties by higher `id`), made by any user. The patient counts when that call is by this user, so an L2C belongs to one user only. The call can be from any date, including before the period. Each patient counts once however many enrolments or calls they have. Only enrolments count as the visit: facility follow-up visits (medical reviews) aren't kept on the device.

### Linked to Care

Unique members with an `enrollment` row in the period that passes the SS/sub-village filter. They must also have an NCD service (NCD, or cataract with `NCD_SERVICE_IN_CATARACT_CAMP`) on or before the enrolment whose `practitionerId` is the logged-in user, and that service must be the **latest** one before the enrolment. In short, the member was enrolled at the facility and the last community NCD service before that was by this user.

The enrolment row has no practitioner check. Its date counts for the period, not the NCD service's date.

### PW Registered Within 3 Months and Received ANC

This works per woman, using her **latest pregnancy episode**: the one whose rows have the most recent `visitDate`. Episode id is `observations.pregnancyEpisodeId` on pwprofile/ANC/PNC-mother/outcome rows. The episode's LMP and EDD come from its first `pwprofile` visit. Delivery date comes from its latest `pregnancyoutcome` visit.

She counts when all of these hold:
1. The latest episode has **no delivery date**.
2. It has an LMP.
3. EDD is missing or later than **45 days ago**.
4. Her sub-village passes the SS/sub-village filter.
5. She has an **ANC** visit in the date range (by this user or with no practitioner).
6. That episode has a `pwprofile` visit dated **on or after LMP and no more than LMP + 90 days**.

Only the ANC visit (step 5) is limited to the date range. The registration in step 6 can be from any date, and the ANC visit isn't required to be from the same episode.

### 3/3+ ANC Services

`COUNT(DISTINCT memberFhirId)` over ANC visits in the period where `observations.ancVisitNumber` is exactly **3**. Rows without a `memberFhirId` are excluded.

### PNC Within / After 72 Hours

Each in-range PNC-mother visit (`pnc_mother` or `pncmother`) counts as one, filtered by practitioner and village. Within + After always equals the total number of PNC-mother visits in the period.

The comparison uses **local calendar days**, not elapsed hours. Both the visit and the delivery are converted with `date(datetime(substr(value, 1, 19), 'localtime'))`, the same conversion the date-range filter uses, so the phone's timezone decides the day.

- **Visit day:** the local day of the PNC visit's `visitDate`.
- **Delivery day:** the local day of `dateOfDelivery` from the latest pregnancy-outcome visit of the **same episode** as the PNC visit, if that day is on or before the visit day. Otherwise it is the latest outcome for the member whose delivery day is on or before the visit day.

| Visit day vs delivery day | Card |
| --- | --- |
| Delivery day up to delivery day + 3 (inclusive) | PNC Within 72 Hours |
| Later than delivery day + 3 | PNC After 72 Hours |
| No delivery day found | PNC After 72 Hours |

Example: delivery on 10 Nov at 23:00 local. Visits on 10, 11, 12 and 13 Nov count as within, at any time of day. A visit on 14 Nov counts as after.

### Highrisk Pregnant Women

ANC visits whose `customStatus` contains `HIGH_RISK_PW`. `AssessmentStatusGenerator` sets `HIGH_RISK_PW_EMERGENCY` (urgent) or `HIGH_RISK_PW_NON_EMERGENCY` on ANC, and the substring check matches both. The pregnant-women profile also sets `HIGH_RISK_PW`, but profile rows aren't counted because the query requires `anc`. The count is of visits: a high-risk woman with three ANC visits in the period counts three times.

### Total Eye Screening (NCD part)

An NCD visit counts as an eye screening when either of these holds:

- **New visits:** `customStatus` contains `EYE_CARE_PROVIDED`. Every NCD save writes either `EYE_CARE_PROVIDED` (the eye care section was answered, whatever the answer) or `EYE_CARE_NOT_PROVIDED` (the section wasn't answered).
- **Legacy visits** (saved before those markers existed, so they have neither): the row has an eye-problem tag (`CATARACTS`, `LECRIMAL_TEAR_DUCT_PROBLEM`, `PTERYGIUM`, `GLAUCOMA`, `MYOPIA`, `PRESBYOPIA`, `OTHER_EYE_PROBLEM`), **or** the member was 35 or older on the visit date and the visit's `serviceProvidedByRole` isn't CHCP. A blank role means an SK visit. This second part covers legacy "No problem" answers, which weren't stored on NCD. It relies on the eye section having been mandatory whenever it was shown, and on it being shown then only for members aged 35+ to non-CHCP users.

The legacy rule describes the eye-section gate **as it was** before the markers existed. Don't change it when the gate in `NCDAssessmentFragment` changes: new visits are counted by marker and never reach the legacy branch. The age is checked in calendar years on the visit date, while the form used `DateUtils.calculateAge` at submit time, so the two can differ by a day around a 35th birthday.

### Status-tag KPIs

`AssessmentStatusGenerator` writes these tags into `customStatus` when the assessment is saved:

| Tag | Set when | Used by |
| --- | --- | --- |
| `EYE_CARE_PROVIDED` | NCD visit whose eye care section was answered (any answer, "No problem" included). Never shown in history | Total Eye Screening (NCD rows) |
| `EYE_CARE_NOT_PROVIDED` | NCD visit whose eye care section wasn't answered. Never shown in history | Total Eye Screening: excludes the row from the legacy inference |
| `CATARACTS` | Eye disease / eye test outcome = Cataracts, on NCD, eye-care or cataract | Total Eye Screening (legacy NCD rows), Cataract Identified (cataract rows) |
| `PRESBYOPIA` | Eye disease / eye test outcome = Presbyopia, on NCD, eye-care or cataract | Presbyopia Positive cards |
| `GLASSES_SOLD` | "Have the glasses been sold" on eye-care or cataract | Glasses Sold |
| `NCD_SERVICE_IN_CATARACT_CAMP` | "NCD service provided" on cataract | NCD in Cataract Camp, Total NCD Services, NCD Referred, Linked to Care |
| `REFERRED_FOR_OPERATION` | "Patient referred for operation" on cataract | Patients Referred for Operation |
