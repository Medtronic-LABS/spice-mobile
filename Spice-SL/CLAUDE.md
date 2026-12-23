# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project overview

UHIS is a native Android app (Kotlin, `applicationId: org.medtroniclabs.uhis`) for community health workers to register households/members and conduct medical assessments (RMNCH/ANC/PNC, NCD, eye care, cataract, mental health, etc.), largely offline-first with background sync to a backend.

The Gradle project has two modules:
- `:app` — the application itself.
- `:analytics` — a standalone library (own Room DB, own Retrofit client) that logs events locally and later uploads/exports them as JSON. See `analytics/README.md` for its usage pattern (inject `AnalyticsRepository`, call `logEvent(name, params)`); `docs/ANALYTICS_SCREEN_MAP.md` documents which screens report which events — some screens deliberately have no discrete click events (delegate to a parent, or intentionally untracked), so don't treat sparse coverage there as a bug to fix.

## Build / lint / test commands

Use the Gradle wrapper from `Spice-SL/` (`./gradlew`, not a bare `gradle`).

`:app` has product flavors (see below), so unqualified tasks like `assembleDebug` build **every** flavor's debug variant, not just `dev` — `isDefault = true` only affects which variant Android Studio's variant switcher preselects, it has no effect on the CLI. Use the flavor-qualified task (`<flavor><BuildType>`, e.g. `DevDebug`) to build/test only `dev`. `:analytics` has no product flavors, so its tasks are unaffected and stay unqualified.

```bash
./gradlew :app:assembleDevDebug                 # build debug APK for dev flavor only
./gradlew assembleDebug                         # build debug APK for ALL flavors (dev, qa, staging, bracStaging)
./gradlew :app:compileDevDebugKotlin            # fast compile-only check, dev flavor
./gradlew ktlintCheck                           # lint check (runs as a git pre-commit hook, see below)
./gradlew ktlintFormat                          # auto-fix lint issues
./gradlew :app:testDevDebugUnitTest :analytics:testDebugUnitTest   # unit tests, dev flavor (app) + analytics
./gradlew testDebugUnitTest                                        # unit tests for ALL app flavors + analytics
./gradlew :app:testDevDebugUnitTest --tests "org.medtroniclabs.uhis.some.TestClass"        # single test class
./gradlew :app:testDevDebugUnitTest --tests "org.medtroniclabs.uhis.some.TestClass.testFoo" # single test method
./gradlew connectedAndroidTest          # instrumented tests (requires device/emulator)
./gradlew clean
```

`ktlintCheck` is enforced by a git pre-commit hook installed via the `installGitHooks` Gradle task (root `build.gradle.kts`, wired as a `preBuild` dependency for `:app`); it copies `scripts/pre-commit` into `.git/hooks`. If ktlint fails, run `ktlintFormat` rather than bypassing the hook.

## Build flavors and signing

`productFlavors` (dimension `version`, defined in `app/build.gradle.kts`): `dev` (default), `qa`, `staging`, `bracStaging`, `production`. Each flavor injects its own `API_BASE_URL`, `ADMIN_BASE_URL`, `SALT`, and `ROOM_DB_ENCRYPTION_KEY` via `BuildConfig`, sourced from `environment.properties` (not committed with real secrets — keys are read at configure time, e.g. `UHIS_DEV_API_BASE_URL`). Debug builds are disabled for the `production` flavor. Signing configs (`production`/`staging`/`nonProd`) load key aliases/passwords from the same `environment.properties` file and point at the `.jks` files under `app/keystore/` (gitignored, not in the repo).

`compileSdk`/`targetSdk` 37, `minSdk` 24, Java/Kotlin target 17, AGP 9.2.1 with Kotlin's compiler built into AGP (no separate `kotlin-android` plugin — do not re-add it). Hilt is pinned to 2.60.1 and KSP to 2.3.11 specifically for AGP 9/Kotlin 2.4 compatibility; see the comments in the root and `:app`/`:analytics` `build.gradle.kts` before touching these versions.

## Secrets: do not read `environment.properties` or `app/keystore/`

`environment.properties` (project root, gitignored) holds keystore passwords, salt keys and DB encryption keys. The `.jks` signing keystores under `app/keystore/` (gitignored) hold the private signing keys. Do not read, grep, print, quote, encode or copy either. `.claude/settings.json` denies `Read` on both, plus common shell readers (`cat`, `head`, `tail`, `less`, `grep`, and for the keystores also `base64`, `xxd`, `strings`). Those deny rules don't catch every shell command, so treat this section as the rule itself. Listing `app/keystore/` to check which files exist is fine. When you need to know which keys exist, read the `envProperties["..."]` lookups in `app/build.gradle.kts` instead. To check signing, run `./gradlew :app:signingReport`, which prints fingerprints and not passwords.

`AGENTS.md` repeats this rule for other AI tools (Codex, Cursor, Copilot, Gemini). If the secret files or the rule change, update `AGENTS.md`, this section and the deny list in `.claude/settings.json` together.

## Architecture

MVVM + Repository, with Hilt for DI and Room (SQLCipher-encrypted, via `net.zetetic:sqlcipher-android`) for the offline datastore. Networking is Retrofit + OkHttp + Gson.

Key packages under `app/src/main/java/org/medtroniclabs/uhis/`:
- `ui/` — Activities/Fragments/ViewModels, one subpackage per feature area (`assessment`, `boarding`, `dashboard`, `followup`, `household`, `landing`, `member`, `membersearch`, `patient`, `patientEdit`, `pharmacist`, `services`, etc.). Most screens extend shared base classes (`BaseActivity`/`BaseFragment`/`BaseDialogFragment`/`BaseBottomSheetDialogFragment`) which auto-log the current screen (`getUserJourney()`) to analytics on resume/start.
  - `BaseFragment`, `BaseDialogFragment`, and `BaseBottomSheetDialogFragment` are generic over the screen's binding type (e.g. `BaseFragment<FragmentXBinding>`) and own `onCreateView` (`final`); a subclass gets its view inflated only by implementing `abstract fun inflateBinding(inflater, container): VB`, and reads it back via the inherited `protected var binding: VB`, which the base class clears automatically in `onDestroyView`. This is a deliberate compile-time enforcement of the "view-binding delegate, cleared on destroy" pattern — there is no way to add a fragment screen without going through it. Because Hilt does not allow `@AndroidEntryPoint` on a generic class, that annotation lives on each concrete leaf fragment, not on the base classes.
- `repo/` — one repository per feature (e.g. `HouseHoldRepository`, `AssessmentRepository`, `OfflineSyncRepository`), the boundary between ViewModels and Room/network data sources.
- `db/` — Room setup: `entity/`, `dao/`, `converters/`, `local/RoomHelper(Impl)`, `response/`.
- `network/` — Retrofit services, `interceptors/`, `resource/` (wrapper types for API results), `utils/`.
- `formgeneration/` — a dynamic form engine (`FormGenerator`, `DiagnosisGenerator`, `ExaminationGenerator`, listeners/config/model) that renders assessment questionnaires from configuration rather than hand-built layouts per form; most new assessment screens are built by composing this rather than raw views.
- `offlinesync/` — WorkManager-based background sync (`ScheduledSyncWork`, `GetSyncStatusWorker`), backed by `repo/OfflineSyncRepository` and `data/offlinesync/`.
- `di/` — Hilt modules (`AppModule`, `SecuredPreferenceAuthTokenProvider`).
- `toggle/` — the `LabeledSwitch` on/off UI widget (`ToggleableView`, `OnToggledListener`). Not feature flags; see Feature flags below.
- `model/`, `data/` — DTOs/domain models, grouped by feature, mirroring the `ui/`/`repo/` split.

The `:analytics` module is intentionally decoupled: it has its own Room database/schema and its own Retrofit client, and is consumed by `:app` purely through `AnalyticsRepository` (injected via Hilt) — don't reach into its internals from `:app` beyond that repository API.

## Feature flags

The backend enables flags per user through the `features` list in the user-data response. `data/FeatureFlag.kt` lists the flags the app knows; unknown values are ignored. `MetaRepository` saves them with `SecuredPreference.putFeatures()`, and code checks one with `SecuredPreference.isFeatureEnabled(flag)`, usually through a named helper in `CommonUtils` (e.g. `isFollowUpListV2Enabled()`).

Flags reload only at an online login. An offline login keeps the last saved values, so a flag changed on the backend does not reach the device until the user next logs in online.

## Assessment form conditional rendering

Assessment forms are rendered by `FormGenerator` from a server-supplied layout, but each fragment under `ui/assessment/fragment/` layers its own runtime conditions on top: fields shown or hidden by tag, status suffixes appended to titles, dialog options filtered, fields marked mandatory or read-only, and sections built dynamically. None of this is visible in the form config.

`docs/assessment_form_conditions/` documents these per screen, one `*_form_conditional_rendering_min.md` per form, each opening with a quick-reference table of what is shown when and what status is calculated on which condition:

| Doc | Screen |
| --- | --- |
| `rmnch_anc_form_conditional_rendering_min.md` | ANC (visit number × gestational age visibility, status suffixes) |
| `rmnch_pnc_form_conditional_rendering_min.md` | PNC (visit number branches, mandatory markers, high-risk highlights) |
| `rmnch_child_form_conditional_rendering_min.md` | Childhood Visit (age bands, weight ranges, illness option filtering) |
| `pregnancyoutcome_form_conditional_rendering_min.md` | Pregnancy Outcome (dynamic baby cards, preterm suffix, cause-of-death filtering) |
| `pregnantwomenregistration_form_conditional_rendering_min.md` | Pregnant Women Registration (LMP threshold branch) |
| `ncd_form_conditional_rendering_min.md` | NCD |
| `cataract_form_conditional_rendering_min.md` | Cataract |
| `eyecare_form_conditional_rendering_min.md` | Eye Care |
| `familyplanning_form_conditional_rendering_min.md` | Family Planning (no conditional rendering) |
| `otherservices_form_conditional_rendering_min.md` | Other Services (no conditional rendering) |

ANC, PNC and Childhood Visit are three workflows of the single `AssessmentRMNCHFragment`, selected by `viewModel.workflowName` — hence three docs for one file. Read the relevant doc before changing a form's visibility, status or mandatory logic, and update it when that logic changes. The docs cover rendering conditions only: submit-time gating (location checks, validation that blocks submission) and instruction dialogs are deliberately out of scope.

## Dashboard KPI calculations

`docs/dashboard_kpi_calculation.md` documents every card on the in-app dashboard (`ui/dashboard/DashboardFragment.kt`): its English label, who sees it, the filters that apply, and how its count is calculated. All counts are computed locally by `MemberAssessmentHistoryDao.getDashboardCounts`, `MemberAssessmentHistoryDao.getMaternalDashboardCounts`, `HouseholdDAO.getHouseholdRegisteredCount`, `HouseholdDAO.getMemberRegisteredCount` and `FollowUpCallsDao.getTeleSupportDashboardCounts`, called through `DashboardLocalRepository` and `RoomHelperImpl.getDashboardCounts`.

When you change any of these, update the doc in the same change: a card's label or string, its visibility (role checks, workflow gates, `DashboardNcdKpiPolicy`), the date/SS/sub-village/practitioner filters, any of those queries, or a `customStatus` tag they match on.

## Working conventions

- When adding fields to nested multi-level request DTOs, check with the user whether a new field belongs nested or top-level rather than assuming.
- Use multi-line KDoc blocks (`/**` / ` * ...` / ` */` on separate lines) for doc comments on Kotlin methods, not the single-line `/** ... */` form, even for a short one-sentence description.
- Every ViewModel in `:app` extends `ui/BaseViewModel`, never androidx `ViewModel` directly. Take the dispatcher as `@param:IoDispatcher override var dispatcherIO: CoroutineDispatcher` and pass it up with `: BaseViewModel(dispatcherIO)`. The base class provides the shared analytics calls (`setUserJourney`, `setAnalyticsData`) and lifecycle logging.
- Not every screen needs a discrete analytics click event — some gaps in `docs/ANALYTICS_SCREEN_MAP.md` are deliberate (e.g. screens that delegate journey-tracking to a parent, or admin/rarely-used screens). Don't add events there speculatively. When you do add, rename, or remove screen-level analytics events while working on a screen, update `docs/ANALYTICS_SCREEN_MAP.md` to match.
- Room schemas for both modules are exported to `app/schemas/` and `analytics/schemas/` (via `ksp { arg("room.schemaLocation", ...) }`) and packaged into `androidTest` assets — keep migrations/schema exports in sync when changing entities.
