# Crash: "You cannot start a load for a destroyed activity" from `ConsentFormActivity`

Status: implemented across all three WebView screens. Written in response to the
production Crashlytics report below.

```
Fatal Exception: java.lang.IllegalArgumentException: You cannot start a load for a destroyed activity
  at com.bumptech.glide.manager.RequestManagerRetriever.assertNotDestroyed(RequestManagerRetriever.java:236)
  at com.bumptech.glide.Glide.with(Glide.java:634)
  at org.medtroniclabs.uhis.appextensions.ViewExtensionKt.loadAsGif(ViewExtension.kt:234)
  at org.medtroniclabs.uhis.ui.BaseActivity.showLoading(BaseActivity.kt:213)
  at org.medtroniclabs.uhis.ui.household.ConsentFormActivity$webViewClientCallBack$1.onPageStarted(ConsentFormActivity.kt:127)
  at WV.uf.handleMessage(...)
  at android.os.Handler.dispatchMessage(Handler.java:106)
  at android.os.Looper.loop(Looper.java:246)
```

## Summary

`WebViewClient` callbacks are delivered as **posted messages on the main Looper**
(see `Handler.dispatchMessage` in the frame above), not synchronously with the
navigation that caused them. So a navigation started just before the activity goes
away can deliver its `onPageStarted` *after* `onDestroy` has already run.

`onPageStarted` calls `BaseActivity.showLoading()`, which calls
`ImageView.loadAsGif()`, which calls `Glide.with(view)`. Glide resolves the
`ImageView`'s context up to the hosting `Activity` and asserts it is not destroyed —
`assertNotDestroyed` throws, on the main thread, with no catch anywhere on the
path. Crash.

Nothing in the chain checks the host's lifecycle:

| Layer | File | Guard today |
|---|---|---|
| WebView callback | `ConsentFormActivity.kt:121-128` | none |
| Loader | `BaseActivity.showLoading()` (`BaseActivity.kt:211-216`) | none |
| Glide call | `ViewExtension.kt:232-240` | none |

`showLoading()` has **96 call sites** across the app, many of them in network/Room
callbacks that can also outlive their activity, so this is not specific to the
consent screen — the consent WebView is just the most reliable way to reach it.

## How the window opens on this screen

Three routes, all plausible in the field:

1. **`onClick` on Accept** (`ConsentFormActivity.kt:165-179`) calls `finish()` and
   then `startActivity(...)`. The activity is finishing while the WebView is still
   live.
2. **Back / Home while the page is still loading.** The consent HTML is injected
   via `loadDataWithBaseURL` from a LiveData observer, so a page load can be
   kicked off at any moment after the user has already left.
3. **Tapping a link in the terms text.** `shouldOverrideUrlLoading`
   (`ConsentFormActivity.kt:113-116`) calls `showLoading()` *and*
   `view?.loadUrl(...)`, queueing a fresh `onPageStarted`.

The activity also never tears the WebView down — there is no `onDestroy` override,
so `stopLoading()`/`destroy()` are never called and `webViewClientCallBack` (an
anonymous object, therefore holding an implicit reference to the activity) stays
reachable from the WebView until GC. That both keeps the already-destroyed
activity alive and guarantees the queued callbacks still find a live `this` to
call `showLoading()` on.

## Fix

Defence in depth. **(1) alone stops this crash signature; (2) makes the whole class
of crash impossible app-wide; (3) closes the post-destroy callback window and the
leak at the source, on every WebView screen.**

The app has exactly three WebView screens, all of which show the same pattern
(`showLoading()` from `onPageStarted`/`shouldOverrideUrlLoading`, `hideLoading()`
from the terminal callbacks, no teardown):

| Screen | Loader | Covered by |
|---|---|---|
| `ConsentFormActivity` | `BaseActivity` | (2) + (3) |
| `TermsAndConditionActivity` | `BaseActivity` | (2) + (3) |
| `PrivacyPolicyFragment` | its own override | (4) + (3) |

`res/layout/fragment_terms_and_conditions.xml` also contains a WebView but is
referenced by no Kotlin code or layout — dead layout, left in place.

### 1. Guard `loadAsGif` — `ViewExtension.kt` — **implemented**

Resolve the view's activity and bail out if it is gone, instead of letting Glide
throw. This is the single narrowest place that covers all three `loadAsGif` call
sites (`BaseActivity`, `PrivacyPolicyFragment`, `LanguagePreferenceDialog`).

```kotlin
/**
 * Loads [drawable] as an animated GIF into this ImageView.
 * No-ops when the hosting Activity is already finishing or destroyed, because
 * Glide refuses (and throws) for a destroyed host.
 */
fun ImageView.loadAsGif(drawable: Int) {
    val activity = context.findActivity()
    if (activity != null && (activity.isFinishing || activity.isDestroyed)) return
    Glide
        .with(this)
        ...
}
```

`Context.findActivity(): Activity?` — unwrap `ContextWrapper.baseContext` until an
`Activity` is found, or null — was added to `ViewExtension.kt` alongside it, since
no such helper existed in `appextensions`.

### 2. Guard `BaseActivity.showLoading()` / `hideLoading()` — **implemented**

```kotlin
fun showLoading() {
    if (isFinishing || isDestroyed) return
    ...
}
```

This is the higher-value change: it protects all 96 call sites, including the
async repository/network callbacks that have nothing to do with WebViews, and it
also avoids touching `binding` (a `lateinit` on a destroyed activity) at all. The
same guard was applied to `hideLoading()`, which has the identical exposure.

### 3. Tear the WebView down on every WebView screen — **implemented**

```kotlin
override fun onDestroy() {
    binding.wvTermAndCondition.apply {
        stopLoading()
        webViewClient = WebViewClient()
    }
    super.onDestroy()
}
```

Resetting `webViewClient` to a plain instance drops the anonymous callback object
(and with it the activity reference) and means already-queued callbacks land on a
no-op client. Note: a full `destroy()` is **not** used — the WebView is in the
activity's view hierarchy and `destroy()` on a still-attached WebView is itself a
crash source; `stopLoading()` + client reset is enough.

The same teardown was added to `TermsAndConditionActivity.onDestroy` (over
`termsConditionWebView`) and to `PrivacyPolicyFragment.onDestroyView` (over
`webView`). In the fragment it runs **before** `super.onDestroyView()`, because
that is where `BaseFragment` clears the view-scoped binding.

### 4. Guard `PrivacyPolicyFragment`'s own loader overrides — **implemented**

The fragment overrides `showLoading()`/`hideLoading()` to touch its own `binding`,
so (2) does not reach it. Both now return early on `view == null`, which is exactly
the onCreateView…onDestroyView window in which `ClearOnDestroyView` holds a value.
`shouldOverrideUrlLoading` also returns early on `!isAdded`, because it calls
`startActivity` for `mailto:` links, which throws once the fragment is detached.

`BaseFragment.showLoading()` was additionally changed from
`(requireActivity() as BaseActivity).showLoading()` to
`(activity as? BaseActivity)?.showLoading()`, matching `hideLoading()` — the
`requireActivity()` form threw `IllegalStateException` for any fragment calling it
from a callback that outlived attachment, which is the same race in a different
costume. The only behaviour this changes is crash → no-op.

## Second crash signature, found while tracing this — fixed by (4)

`PrivacyPolicyFragment`'s loader overrides touch **its own `binding`**, which is
backed by `ClearOnDestroyView`, whose getter does
`checkNotNull(value) { "binding is only available between onCreateView and onDestroyView" }`.

So the same posted-callback race on that screen produced a *different* fatal —
`IllegalStateException` from the binding delegate, not the Glide
`IllegalArgumentException`. Worth searching Crashlytics for that message to
confirm it was already happening in the field.

## Verification

- `./gradlew :app:installDevDebug` — built and installed on a device (SM-E156B,
  Android 15). `ktlintCheck` not run separately; the pre-commit hook will run it.
- Manual repro, per screen: open the page, tap a link in the body, and
  immediately press Back — `onPageStarted` lands after `onDestroy` /
  `onDestroyView`. Before the fix this crashes; after it the callback is a no-op.
  Worth running on all three: consent form, terms & conditions, privacy policy.
- No unit test added; the race is in framework message delivery and the guards
  are one-line lifecycle checks.
