# Blank white area instead of keyboard (Redmi 15C / Android 15, app 1.9.0)

Status: analysis complete from the reporter's screen recording + code read. Fix not
implemented — proposals below are for review.

Reported as: "keyboard does not show up, a blank white area appears where the keyboard
should be, and the nav bar is not visible either. Users can't type into any field."

## Summary

The report's **symptom** is real and reproduced in the recording. Its **framing is wrong
in two ways that change what we should fix**:

1. **It is intermittent, not permanent.** In the same 2-minute recording, on the same
   device, the keyboard renders correctly many times. There are exactly **two** genuine
   occurrences of the blank area, and **both recover on their own** — the keyboard
   appears after ~3.6–3.9s and ~0.6–0.9s respectively. Nothing in the 123s stays blank.
   "Users can't type into any field in UHIS" is not what the recording shows — typing
   works, it is sometimes delayed by a few seconds.
2. **The white is ours, not the keyboard's.** The IME is slow to render; what makes that
   look like a broken app instead of a slow keyboard is that UHIS has already reserved
   the keyboard's space and paints it with its own white background, and has
   simultaneously collapsed its fake navigation bar to zero height. A stock app in the
   same situation shows the previous content or the system background for those few
   frames, not a white void with no nav bar.

So the device-side trigger (slow IME start) is probably not ours to fix, but **the
reason it presents as a blank unusable screen is entirely ours**, and is fixable.

## Confirmed scope

Reported on **one device model only: Redmi 15C / Android 15 (HyperOS)**. The ticket
already rules out two confounders by itself — it reproduces on **both Gboard and Ridmik**
(so not the keyboard app) and on **both Training and Prod** (so not a flavor or
environment difference).

Two notes on what "one device model" does and does not mean here:

- **It does not imply low impact.** CHW fleets are typically bulk-procured on a single
  entry-level model, so one model can be a large share of devices in the field. Before
  this is prioritised as an edge case, someone should check what proportion of the
  deployed fleet is Redmi 15C — if the answer is "most of the Bengali deployment", the
  severity is the opposite of what "one device" suggests. This is a question for the
  deployment team, not something the codebase can answer.
- **It gives a clean verification target.** One model to source for the test lab. Per
  ["But it only happens on some devices"](#but-it-only-happens-on-some-devices), testing
  a fix on any other handset proves nothing either way.

## Evidence from the recording

I sampled the 123s recording at 160 points and measured mean/σ luminance of the
keyboard region, then checked each candidate visually. Automated detection flagged six
windows; **four are false positives** (white-heavy Screening form with no field focused,
two app-launch splash screens, one screen-transition animation). The genuine ones:

| # | Blank from → to | Keyboard up | Blank for | Screen / field |
|---|---|---|---|---|
| 1 | 41.51s → 45.13s | 45.43s | ~3.6–3.9s | Household Registration (খানা নিবন্ধন), খানার মোট সদস্য সংখ্যা (total members, numeric) |
| 2 | 52.68s → 53.28s | 53.58s | ~0.6–0.9s | same screen, same field |

Both recover without user intervention. Keyboard confirmed rendering normally at 45.4s
onward, 47.5s, 50.5s, 53.6s, 56.5s — numeric pad and full QWERTY, nav bar visible.

Two further observations from the failing frames:

- The layout geometry is **identical** in the working and failing frames: content is
  pushed up by exactly the keyboard height in both. So `WindowInsets.ime` reported
  visible with the correct height — the app's inset handling "worked". The IME surface
  itself was simply blank for those seconds.
- **SystemUI already believed the keyboard was showing.** Magnifying the bottom strip of
  a blank frame (43.0s): the navigation icons are present but rendered white-on-white,
  and the third icon has already switched from the back arrow (◀) to the
  dismiss-keyboard chevron (▼) that it shows at 46.0s with the keyboard up. So the app
  did request the IME and the system did grant it — only the IME surface was late. This
  rules out "the app never asked for the keyboard" and any theory about the show request
  being swallowed.
- In **both** genuine occurrences, the **Android Autofill suggestion popup is on screen**,
  offering phone numbers (`+1 01346475753`, `+1 01609626348`) on a household
  *member-count* field. This is a correlation across 2 of 2 occurrences, not proof of
  causation — but it is the most specific lead we have, and it is independently a bug
  (see defect D).

## Why the user sees white, with no nav bar

`CommonUtils.applyInsets()` (`app/src/main/java/org/medtroniclabs/uhis/common/CommonUtils.kt:1117`),
called from `BaseActivity.onCreate` (`BaseActivity.kt:72`) for every screen:

```kotlin
// CommonUtils.kt:1169 — nav bar is erased the moment the IME is reported visible
fakeNavBar?.updateLayoutParams {
    height = if (isImeVisible && imeInset?.consumeImeInsets() == true) 0 else systemBars.bottom
}

// CommonUtils.kt:1179 — root is padded by the full IME height immediately
root.setPadding(..., if (isImeVisible && ...) ime.bottom else 0)
```

`root` here is `activity_base.xml`, whose root has `android:background="@color/white"`
(`app/src/main/res/layout/activity_base.xml:7`).

Put together: the instant the system reports the IME as visible, UHIS (a) opens a
keyboard-height hole padded out of the root and (b) deletes its own nav bar strip. Both
regions then show the root's white background. If the IME paints on schedule the user
never sees it. If the IME is late — as it is on this device — the user gets precisely
the reported screenshot: a white rectangle where the keyboard belongs, and no nav bar.

The nav bar half of this is worth stating exactly, because "the nav bar is not
displayed" is misleading. The nav bar **is** drawn; its icons are invisible. When the
IME comes up, SystemUI tints the nav icons *light*, because it expects them to sit over
the dark keyboard. UHIS simultaneously collapses `fake_nav_bar` to 0, so what is
actually behind those light icons is the root's white background. Light icons on white
= an apparently absent nav bar, for exactly as long as the IME takes to paint. Keeping
`fake_nav_bar` at `systemBars.bottom` (with its existing `@color/nav_bar_color`) removes
this independently of any IME timing fix.

#### 3-button navigation makes defect B worse

Confirmed from the recording: the device is in **3-button navigation mode** (■ recents,
◉ home, ◀ back, visible at 40.0s and 70.5s; at 46.0s the back arrow is replaced by the
dismiss-keyboard chevron). That matters for how much B costs. In 3-button mode
`systemBars.bottom` is a full ~48dp bar carrying three visible icons, so collapsing
`fake_nav_bar` to 0 erases a substantial strip and all three icons disappear at once.
Under gesture navigation the same defect would cost only a thin pill — likely
unnoticeable, and quite possibly why this was never reported before.

This also explains the comparison with SPICE: SPICE presumably doesn't hand-roll fake
system bars, so a slow IME there just looks like a slow IME.

## Second symptom: keys do nothing — the field has lost focus

Reported later as "the keyboard taps are also not posting any data". The recording
confirms this and shows why.

Magnifying the member-count input box:

| Time | State | Caret | Field contents |
|---|---|---|---|
| 43.0s | blank area, keyboard not yet painted | **blue caret present** | hint text |
| 46.0s | keyboard fully rendered | **no caret** | hint text |
| 51.0s | keyboard fully rendered | **no caret** | hint text |
| 54.0s | keyboard fully rendered | **no caret** | hint text |

The field holds focus while the keyboard is missing, and **loses it at the moment the
keyboard appears**. An `EditText` with no caret showing its hint has no focus, so
keystrokes have nowhere to go. The keyboard is up and functional; nothing is listening.

The focus is being cleared by `BaseActivity.dispatchTouchEvent`
(`app/src/main/java/org/medtroniclabs/uhis/ui/BaseActivity.kt:275`) via `touchEvent`
(`:299`):

```kotlin
// :285 — scroll guard tests the X axis only
if (abs(downX - x) > 5) return super.dispatchTouchEvent(event)
val outRect = Rect()
v.getGlobalVisibleRect(outRect)          // :290 — sampled at ACTION_UP
...
if (!outRect.contains(x, y)) {
    v.clearFocus()                        // :307
```

Two ways that fires here, both ending on `:307`:

1. **The relayout race (no extra tap needed).** The user taps the field; it takes focus
   and requests the IME. `applyInsets` then pads the root by `ime.bottom` and the
   content scrolls up, so the field **moves** between `ACTION_DOWN` and `ACTION_UP`.
   `outRect` is sampled at UP, from the field's *new* position, and compared against a
   finger that never moved. The tap that opened the keyboard is therefore judged to be
   outside the field and clears its own focus. The scroll guard at `:285` only compares
   **X** (`downX`), so a purely vertical shift is entirely unguarded. On a fast device
   the relayout lands after UP and nothing happens; on this device the IME path is slow
   and racy, so it lands in between — which is exactly why this is intermittent and
   device-specific.
2. **The user taps the white void.** Faced with a 3.6s blank area, tapping again is the
   natural response. That tap lands in the padded white region, far outside the field,
   and clears focus directly. The IME request is already in flight, so the keyboard
   still arrives — onto a field with no focus. I cannot see the finger in the recording,
   so this one is plausible rather than established; mechanism 1 needs no extra tap and
   fits the frames on its own.

This is why **the blank area and the dead keys are the same bug, not two**: the white
void is what provokes the focus loss, by one route or both.

Note also that `:307` clears focus *before* the "was another EditText touched" loop at
`:308`, so tapping straight from one field to another also clears the first field's
focus and relies on the new field to take it back. Usually harmless, but it is the same
carelessness about ordering.

Consistent with it being a race rather than a constant: data *was* entered successfully
elsewhere in the same recording (`HH21` in খানা নম্বর, `4548787` in জাতীয় আই ডি).

### Proposed fix

Make the containment test honest about the layout having moved:

- Capture the focused field's rect at `ACTION_DOWN`, not `ACTION_UP`, and test the up
  point against that — or simply skip the whole check when the IME visibility/inset
  changed between DOWN and UP.
- Guard the Y axis too, not just `downX`.
- Move `clearFocus()` to after the `touchTargetIsEditText` loop so it only runs when the
  touch really did land outside every input.

Any of the three alone probably stops the reported case; all three are cheap and
correct. This is independent of the inset work below and can ship first.

## Cross-check against SPICE BD (`origin/spice-bd-dev`)

The sibling app runs the **same touch handler on the same device and the same SDK level
without this bug**, which isolates the cause precisely. Comparison at
`origin/spice-bd-dev` (f175087aa, Aug 2026):

| | UHIS (HEAD) | SPICE BD (`spice-bd-dev`) |
|---|---|---|
| `compileSdk` / `targetSdk` | 37 / 37 | **37 / 37 — identical** |
| `touchTargetIsEditText` focus handler | yes (`BaseActivity.kt:299`) | **yes** (`BaseActivity.kt:744–758`) |
| `applyInsets` | yes | **absent** |
| `consumeImeInsets` / `ImeInset` | yes | **absent** |
| `fakeNavBar` / `fake_nav_bar` | yes | **absent** |
| edge-to-edge entry point | manual `setDecorFitsSystemWindows(false)` | `enableEdgeToEdge()` in `BaseActivity.onCreate` |
| activity insets listener | on the **DecorView** | on **`binding.root`**, with a `dummyStatusBar` |
| **activity-level IME reservation** | pads root by `ime.bottom` | **none — reads `systemBars` only** |
| IME insets anywhere | activities + dialogs | **dialogs and `LoginActivity` only** |

Both apps target SDK 37, so Android 15's forced edge-to-edge applies equally to both —
that rules out "SPICE just targets an older SDK". The touch handler is present in both.
Soft-input modes are near-identical too (SPICE BD 11 `adjustPan` / 5 `adjustResize`;
UHIS 11 / 3), so that is not the differentiator either.

The differentiator is narrower than "UHIS has an inset layer and SPICE BD doesn't":
**SPICE BD never reserves IME space at the activity level.** Its handler pads the root
by `systemBars.bottom` for the navigation bar and nothing else, leaning on the framework
(`adjustPan`/`adjustResize`) for the keyboard. With no over-reservation there is no
app-painted strip, so there is nothing to go white when an IME is slow.

This also means SPICE BD is **not** a drop-in target state for UHIS: adopting it would
mean deleting the IME handling that UHIS-699 was written to add.

**So the touch handler is necessary but not sufficient — it is the combination.** The
handler is harmless when the layout is stable during a gesture, which is the case in
SPICE BD: nothing pads the root between `ACTION_DOWN` and `ACTION_UP`, the field never
moves, `outRect.contains(x, y)` stays true, and `clearFocus()` never misfires. In UHIS,
`applyInsets` with `consumeImeInsets() == true` moves the content mid-gesture, and the
same handler then clears focus on the tap that opened the keyboard.

The same comparison explains the white area: with no `fakeNavBar` and no root
`ime.bottom` padding, SPICE BD has no app-painted region where the keyboard belongs, so
a slow IME there just looks like a slow IME. This is what the reporter observed as
"SPICE works fine on the same device".

Note also that SPICE BD's dialog-scoped `setDecorFitsSystemWindows(false)` is the sane
form of this pattern — applied to a dialog's own window, not to an activity's DecorView
with a listener attached. UHIS already does the same thing correctly in
`InstructionExpansionDialog`, `ConfirmDiagnosisDialog` and `AddLabTestResultDialog`.

What this does establish is the *interaction*: the handler alone is safe, the device
alone is safe, and only the combination fails. It does not, on its own, justify
adopting SPICE BD's architecture wholesale — see the correction under defect A.

### "But it only happens on some devices"

Correct, and it does not exonerate the inset layer — intermittent, device-specific
failure is exactly what a race condition looks like. The SPICE BD comparison is what
settles it, because it holds the device constant:

| | Fast device | Redmi 15C (slow IME) |
|---|---|---|
| **No inset layer** (SPICE BD) | works | **works** |
| **Inset layer** (UHIS) | works | **fails** |

Neither factor is sufficient alone. The inset layer creates the race; device timing
decides whether it is lost. On a fast device the IME appears in ~150ms and the root
re-padding lands *after* `ACTION_UP`, so the field never moves mid-gesture. On this
device the IME takes ~3.6s, so the relayout lands between DOWN and UP — and the white
void additionally invites the second tap that clears focus by the other route.

Two consequences for how this gets fixed and signed off:

1. **It cannot be fixed device-side.** We do not control the Redmi's IME start time, and
   it will vary with RAM pressure, keyboard app and HyperOS version. The fix must remove
   the race, not try to win it.
2. **"Works on my device" is not verification.** A tester on a fast phone will not
   reproduce this either before or after a fix. Verification requires the affected
   hardware, or an artificially delayed IME/relayout to force the losing interleaving.
   Without that, a fix can be signed off on a device that was never going to show the
   bug.

## Why this custom code exists

Worth reading before changing any of it: none of it is arbitrary. Each layer was a
reasonable fix for the problem the previous layer created.

**1. June 2022 — `830c58868` (hariharan), "Feat: Keyboard hide on clicking outside of
the field."** The `dispatchTouchEvent`/`clearFocus` handler. Inherited from the original
SPICE codebase, ~4 years old, predating UHIS entirely. A standard UX convenience. At the
time the app was *not* edge-to-edge: `adjustResize` resized the window, the framework
owned insets, and a field did not move under the user's finger between `ACTION_DOWN` and
`ACTION_UP`. Sampling the rect at UP was safe **because the layout was stable during a
gesture**. That assumption was true for three and a half years.

**2. Feb 2026 — `b4b90ab06`, `hotfix/UHIS-113-status-nav-bar`: "Fixed status bar and
navigation bar related issue across android versions."** This is where `applyInsets`,
the transparent system bars, the fake status/nav bar views and the DecorView listener
all come from. The motivation is in the title — system bar appearance was rendering
inconsistently **across OS versions**; the same commit added
`values-v27/nav_bar_background_color.xml` (API 27 being where light navigation bars
first appeared). Going edge-to-edge and painting your own bars is a recognised way to
get one consistent look on every version instead of branching per API level. The intent
is sound. The implementation's mistake was hosting the listener on the **DecorView**
(defect A), which silently disabled the framework's own inset handling — and that is
precisely why fake bars became necessary in the first place.

**3. April 2026 — `30fdb4cf7`, `bugfix/UHIS-699-keyboard-issue`: "Fix keyboard issue."**
The direct ancestor of this ticket. Once (2) went edge-to-edge, the window stopped
resizing for the IME, so the keyboard covered the form. This commit added the `ImeInset`
interface and the exact two branches we are looking at — `fakeNavBar.height = 0` and
`root.setPadding(bottom = ime.bottom)`. It also shuffled `windowSoftInputMode`: added
`adjustResize` to `LoginActivity` and **removed it from `AssessmentActivity`**, the very
Screening screen named in this ticket.

So the chain is:

> per-version nav bar inconsistency → go edge-to-edge and hand-paint the bars → the
> framework no longer handles the IME → hand-roll IME padding → that padding paints
> white and shifts the layout mid-gesture → which lands in a 2022 touch handler whose
> core assumption is that the layout does *not* shift mid-gesture.

Note this ticket is the **third** round of "keyboard issue" on the same code path. That
is the signal that the per-symptom patching has run its course: the structural fix
(defect A — move the listener off the DecorView and let insets dispatch to children
normally) would make the fake bars and the manual IME padding largely unnecessary, and
would remove the layout shift that breaks the touch handler. It is the larger change,
but it is the one that stops this recurring.

## Contributing defects found while reading `applyInsets`

These are genuine bugs in their own right; **B is the one I'd fix first** because it is
the direct cause of the reported appearance.

**A — insets listener installed on the DecorView** (`CommonUtils.kt:1157`)

```kotlin
ViewCompat.setOnApplyWindowInsetsListener(decorView) { _, insets -> ... ; insets }
```

`View.dispatchApplyWindowInsets` calls the listener *instead of* `onApplyWindowInsets`
when one is set. On the DecorView that means `DecorView.onApplyWindowInsets()` never
runs, so the framework's own system-bar background bookkeeping never updates. The
listener belongs on the content root, not the decor view.

> **Correction.** An earlier draft of this doc claimed insets are therefore "never
> dispatched to any child view in the entire activity". That is wrong.
> `ViewGroup.dispatchApplyWindowInsets` invokes the listener and *then* continues to
> children as long as the returned insets are unconsumed — and this handler returns
> `insets` unconsumed. DecorView is a `FrameLayout`, so children do still receive
> insets. What is actually suppressed is only `DecorView.onApplyWindowInsets` itself,
> and since `applyInsets` already sets both bar colours to `TRANSPARENT` and paints its
> own fake bars, that bookkeeping has little left to do.
>
> So A is a **correctness tidy-up, not a structural win**. It does not fix either
> reported symptom, and it would not remove the white band: any approach that reserves
> IME space before the IME paints exposes the app's own background, wherever the
> listener lives. It was deprioritised for that reason.

**B — nav bar collapsed and root padded with a white background** (`CommonUtils.kt:1169`, `:1179`)

As described above. Two cheap mitigations, independent of the IME timing:
- Don't collapse `fake_nav_bar` to 0 while the IME is visible — the nav bar is still
  there on this device (3-button mode); keep `systemBars.bottom`.
- Make the padded region not white. Giving the padded area the keyboard-ish system
  background (or simply not painting the root white) turns a 3s "app is broken" into a
  3s "keyboard is loading".

**C — `layoutInDisplayCutoutMode` set but never applied** (`CommonUtils.kt:1152`)

```kotlin
window.attributes.layoutInDisplayCutoutMode = LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
```

This mutates the `LayoutParams` object in place without reassigning `window.attributes =
attrs`, so `Window.setAttributes()` is never called and no relayout is triggered. The
setting is effectively a no-op (and leaves app- and system-side copies inconsistent).
Low impact here, but it is not doing what it reads as doing.

**D — generated form fields are exposed to Autofill** (`FormGenerator.createEditText`, `FormGenerator.kt:425`)

`importantForAutofill="no"` is applied only to the hand-written login/password layouts
(`activity_login.xml`, `fragment_confirm_password.xml`, `fragment_email.xml`). Every
field built by `FormGenerator` — i.e. every assessment, screening and registration field
— has no autofill configuration, which is why Autofill offers saved phone numbers on a
household member-count field. Setting `importantForAutofill = IMPORTANT_FOR_AUTOFILL_NO`
on generated inputs is correct regardless of whether it turns out to be the IME trigger,
and it is the cheapest way to **test** the autofill hypothesis.

**E — no IME animation sync**

Nothing uses `WindowInsetsAnimationCompat.Callback`, so padding jumps to the full
keyboard height in one frame while the keyboard slides in. Even on a healthy device this
produces a brief white band. Lower priority than B.

## What I did not find support for

- Nothing device- or Bengali-locale-specific in the code. The locale is almost certainly
  incidental — `LocaleHelper`/`values-bn-rBD` only affect string lookup.
- **No second, worse bug.** Both occurrences recover on their own (see the table above),
  and there is no unrecovered blank state anywhere in the recording. "Users can't type"
  is not supported by it. If the field reports a state that *never* recovers, that would
  be a genuinely different bug and needs its own recording — this analysis would not
  cover it.
- `adjustResize`/`adjustPan` in the manifest is not the lever it looks like:
  `AssessmentActivity`, `HouseholdActivity` and `ExternalMemberRegistrationActivity`
  declare no `windowSoftInputMode` at all, and with `setDecorFitsSystemWindows(false)`
  on API 30+ the app is handling IME insets itself anyway.

## What was implemented

**1. Focus loss — `BaseActivity`** (the blocking symptom)

- Capture the focused field's rect and identity at `ACTION_DOWN` (`downFocusRect`,
  `downFocusView`) and hit-test the **press** point against that rect, instead of
  re-reading the rect at `ACTION_UP`. An IME relayout mid-gesture can no longer make a
  tap *on* the field look like a tap outside it.
- Scroll guard now checks Y as well as X. **Behaviour change:** a vertical scroll with
  the keyboard up no longer dismisses it. This matches the existing comment's intent
  ("Was it a scroll - If skip all"); checking only `downX` was simply incomplete. It is
  separable — drop `|| abs(downY - y) > TOUCH_SLOP_PX` to restore the old behaviour
  without affecting the fix.
- `clearFocus()` moved inside the `!touchTargetIsEditText` branch, so focus is given up
  only when the press landed outside every input.
- Added `ACTION_CANCEL` cleanup and named constants for the former inline `5` / `2`.

**2. White band — defect B**

`fake_nav_bar` now reserves the IME space (height `ime.bottom`) with
`@color/ime_reserved_background`, instead of the space being root bottom padding.
Geometry is unchanged — `frameBaseLayout` is already constrained `bottom_toTopOf`
`fake_nav_bar` in all four `activity_base` variants — but the reserved region is now
inside a view we paint rather than the root's white background.

**Why B and not E.** E (sync the reservation to `WindowInsetsAnimationCompat`) is the
more elegant fix, but the recording argues it would not help: during the blank the
layout is *already at the final padded position*, identical to the keyboard-up frames.
The inset jumped straight to full height rather than animating, so only the IME
*surface* was late — an animation callback would have completed just as fast. B removes
the white regardless of IME timing. E remains the better long-term design if the
reservation is ever revisited.

**On the choice of backdrop colour.** SystemUI tints the navigation icons to match the
*IME's* appearance, which the app cannot read, so the colour is a fixed guess. The
colour was settled by measurement on device rather than by estimate — the app was driven
to the form with the keyboard up under both device themes and the pixels sampled:

| | Light keyboard | Dark keyboard |
|---|---|---|
| Keyboard body | `#F8F8F8` | `#282830` |
| Nav strip background | `#E0E0E0` | `#000000` |
| **Actual nav icon colour** | `#848486` (dark) | `#B2B2B3` (light) |

The decisive detail is that the "dark" nav icons are **mid grey (`#848486`), not
near-black**, which is what an earlier estimate in this doc assumed. Resulting contrast:

| Strip colour | vs dark icons `#848486` | vs light icons `#B2B2B3` |
|---|---|---|
| `#FFFFFF` (the old behaviour) | 3.7 : 1 | **2.1 : 1** |
| `#757575` (considered as a hedge) | **1.2 : 1** | **2.2 : 1** |
| `#1C1B1F` (chosen) | 4.6 : 1 | 8.1 : 1 |

Three results follow:

- **White is the bug, quantified.** 2.1:1 against the light icons the system switches to
  for a dark keyboard is precisely "the navigation bar is not displayed" in the ticket.
- **Mid-grey is the worst option, not a hedge.** It sits between the two icon tints and
  so has poor contrast with both; 1.2:1 against dark icons is effectively invisible.
- **`#1C1B1F` is safe under both themes** (4.6:1 and 8.1:1, both above the 3:1 wanted
  for glyphs), so it is not a dark-keyboard-only bet. It also blends into the dark
  keyboard's `#000000` nav region and `#282830` body.

Reverting this strip to white would reintroduce the reported failure.

### Verified on device (Samsung SM-E156B, Android 15)

| Check | Result |
|---|---|
| Tap field → keyboard opens, focus retained | pass (`mInputShown=true`, served view keeps `.F.`) |
| Type → text lands | pass (search filtered; `Rahim`; `5` into Total Household Members) |
| Tap outside → keyboard dismisses, focus cleared | pass (`mInputShown=false`, `F` cleared) |
| Field-to-field tap → focus moves, keyboard stays, prior value kept | pass (`etAge` focused, `Rahim` retained) |
| Vertical scroll with keyboard up | **changed** — keyboard now stays up |
| Keyboard up → geometry unchanged, no stray band | pass |
| Keyboard dismissed → nav bar restored to `nav_bar_color` | pass |

This device cannot validate the fix itself — its IME is instant, so it never enters the
losing interleaving and would not have shown the bug before the change either. These are
regression checks only. **Real verification needs the Redmi 15C.**

## Proposed order of work

0. **Focus loss** (see [Second symptom](#second-symptom-keys-do-nothing--the-field-has-lost-focus)) —
   fix the `ACTION_UP` containment test in `BaseActivity`. This is the one that actually
   blocks data entry, it is self-contained, and it can ship ahead of everything else.
1. **B** — stop collapsing `fake_nav_bar` while the IME is visible; stop painting the
   reserved IME region white. Fixes the reported *appearance* even if the IME stays slow.
2. **D** — `importantForAutofill = no` on `FormGenerator`-generated inputs. Correct on its
   own merits, and the test for the autofill lead.
3. **A** — move the insets listener off the DecorView onto the content root. This is the
   structural fix and the riskiest; it touches every screen and wants its own regression
   pass, so I'd land it separately from 1–2.
4. **C**, **E** — tidy-ups, fold into 3.

## To confirm with the reporter

- ~~Did the white area ever persist indefinitely?~~ **Answered from the recording: no.**
  Both occurrences recover on their own (~3.7s and ~0.8s). No second bug.
- ~~Is the device in 3-button navigation mode?~~ **Answered from the recording: yes.**
  Three discrete buttons — ■ recents, ◉ home, ◀ back — are visible at 40.0s and 70.5s,
  and at 46.0s with the back arrow replaced by the dismiss-keyboard chevron. Gesture
  navigation would show a single pill. See [note below](#3-button-navigation-makes-defect-b-worse).
- Does it still happen with the device's Autofill service turned off
  (Settings → Passwords & accounts → Autofill service → None)? This tests D directly on
  the affected hardware. **This is now the only open question for the reporter.**
