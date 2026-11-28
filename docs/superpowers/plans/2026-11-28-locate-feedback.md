# Locate feedback Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Tapping the locate button on Android never flies to an old fix and always shows what is happening while a fresh fix is fetched.

**Architecture:** A pure `LocateRules` in `shared` decides the status from the newest fix, the clock and the tap time. `LocationFeed` registers GPS reliably. `MistyScreen` keeps `tappedAt`, shows a spinner on the locate button and a pill, and flies once a fresh fix exists.

**Tech Stack:** Kotlin, Jetpack Compose (Android app), Kotlin Multiplatform `shared` module with `commonTest`.

**Spec:** `docs/superpowers/specs/2026-11-28-locate-feedback-design.md`

## Global Constraints

- No all caps, no emoji, text sizes from `MistyType`, English and Dutch strings in `shared/strings/values/strings.xml` and `values-nl/strings.xml`.
- No Play services; GPS provider only (`LocationManager.GPS_PROVIDER`).
- Stale fix = `FixRules.isStale(fix, now)` (older than 10 s). Timeout 20 s. Poor accuracy = worse than 35 m.
- Android only. iPhone locate is out of scope for this plan.
- Test device: Pixel `57291FDCH000SR`, Dev app `com.potloodgum.mistysteps.debug`. Before every injected tap check `dumpsys window | grep mCurrentFocus` and take a fresh screenshot; never touch the release app; restore any setting you change.

## Review Focus

- Fix exactly 10 s old: counts as fresh (`isStale` is strictly greater than).
- Fix from the future (clock skew, `fix.time` > now): treated as fresh, not an error.
- Tap while a previous tap is still waiting: restarts the 20 s timer, no second fly.
- Fresh fix but accuracy null: counts as poor, so the pill shows without a number.
- Location switched on after the app opened, then locate tapped: GPS gets registered and a fix arrives.

---

### Task 1: LocateRules in shared

**Files:**
- Create: `shared/src/commonMain/kotlin/com/mistysteps/app/map/LocateRules.kt`
- Test: `shared/src/commonTest/kotlin/com/mistysteps/app/map/LocateRulesTest.kt`

**Interfaces:**
- Consumes: `Fix`, `FixRules.isStale(fix: Fix, now: Long): Boolean` (`Fix.kt`).
- Produces:
  - `sealed interface LocateStatus { data object Idle; data object Looking; data class Improving(val accuracyM: Int?); data object NotFound }`
  - `object LocateRules { const val TIMEOUT_MS = 20_000L; const val GOOD_ACCURACY_M = 35f; fun readyToFly(fix: Fix?, now: Long): Boolean; fun status(fix: Fix?, now: Long, tappedAt: Long?): LocateStatus }`

- [ ] **Step 1: Write the failing tests** in `LocateRulesTest`, named: `noTapIsIdle`, `noFixWithinTimeoutIsLooking`, `noFixAfterTimeoutIsNotFound`, `staleFixIsLooking`, `freshGoodFixIsIdle`, `freshPoorFixIsImprovingWithAccuracy` (accuracy 41.6f gives `Improving(42)`), `freshFixWithNullAccuracyIsImprovingNull`, `poorFixAfterTimeoutIsIdle`, `fixExactlyTenSecondsOldIsReadyToFly`, `futureFixIsReadyToFly`, `nullFixIsNotReadyToFly`. Use a helper `fix(time, accuracy)` and `now = 100_000L`.

- [ ] **Step 2: Run** `./gradlew :shared:allTests --tests '*LocateRulesTest*'` (or the project's usual shared test task, see `workflow.md`). Expected: FAIL, `LocateRules` not defined.

- [ ] **Step 3: Implement** `LocateRules` as signatured above. `status`: `tappedAt == null` gives Idle. Fresh fix (`readyToFly`) with accuracy at or under `GOOD_ACCURACY_M` gives Idle; fresh poor or null accuracy gives `Improving(accuracy rounded)` while `now - tappedAt < TIMEOUT_MS`, else Idle. No fresh fix gives Looking within the timeout, else NotFound.

- [ ] **Step 4: Run the tests again.** Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add shared/src/commonMain/kotlin/com/mistysteps/app/map/LocateRules.kt shared/src/commonTest/kotlin/com/mistysteps/app/map/LocateRulesTest.kt
git commit -m "Add LocateRules: status of a locate tap from fix age and accuracy"
```

### Task 2: LocationFeed registers reliably

**Files:**
- Modify: `app/src/main/java/com/mistysteps/app/map/LocationFeed.kt:46-62` (`start`, listener, `stop`)

**Interfaces:**
- Consumes: `LocationSource.start()/stop()`.
- Produces: `LocationFeed.start()` is safe to call repeatedly and retries registration when not registered; `listening` is true only after `requestLocationUpdates` was called.

- [ ] **Step 1: Change `start()`:** if `listening` return. If GPS is enabled, register (`requestLocationUpdates`, offer `getLastKnownLocation`) and only then set `listening = true`. If GPS is disabled, leave `listening` false.
- [ ] **Step 2: Make `onProviderEnabled(provider)`** call `start()` for `GPS_PROVIDER`. To receive it while not registered, register a second lightweight listener only when GPS is off is not needed: instead `MistyScreen`'s locate tap (Task 3) calls `map.enableLocation()` each time, which calls `start()`.
- [ ] **Step 3: Build** `./gradlew :app:assembleDebug`. Expected: success.
- [ ] **Step 4: Verify on the Pixel (Dev app):** note `settings get secure location_mode` (was 3). Set mode off (`settings put secure location_mode 0`), force-stop and open the Dev app, set mode back to 3, tap locate, expect the character to appear within about 30 s. Restore mode 3 and tell the user.
- [ ] **Step 5: Commit** `git commit -m "LocationFeed: set listening only after registering; retry on every start"`

### Task 3: Spinner, pill and fly-when-fresh in MistyScreen

**Files:**
- Modify: `app/src/main/java/com/mistysteps/app/ui/MistyScreen.kt:372-380` (`locate`), `:~452` (locate FAB), pill area `:~387`
- Modify: `shared/strings/values/strings.xml`, `shared/strings/values-nl/strings.xml` (new `locate_looking`, `locate_improving` with `%1$d` and a no-number variant `locate_improving_unknown`, `locate_not_found`; keep `toast_looking` only if still used elsewhere, else remove)
- Modify: `releases.md` (line under "Next release")

**Interfaces:**
- Consumes: `LocateRules.status`, `LocateRules.readyToFly`, `map.myLocation()`/`feed.fix`, `map.flyToMe()`, `map.enableLocation()`.
- Produces: state `tappedAt: Long?` in `MistyScreen` (via `remember { mutableStateOf<Long?>(null) }`), cleared when status becomes Idle.

- [ ] **Step 1: `locate` lambda:** keep the permission check. Otherwise call `map.enableLocation()`, set `tappedAt = System.currentTimeMillis()`; if `LocateRules.readyToFly(map.lastFix()?.toFix(), now)` call `map.flyToMe()` and mark flown for this tap; else wait. A second tap simply resets `tappedAt` and the flown flag.
- [ ] **Step 2: Tick:** a `LaunchedEffect(tappedAt)` loop every 500 ms recomputes `status`; the first time `readyToFly` is true for this tap, call `map.flyToMe()`. Stop the loop when status is Idle (after a fly) or after NotFound is shown.
- [ ] **Step 3: UI:** locate FAB shows a `CircularProgressIndicator` (about 24 dp, `Ink`) instead of the icon in Looking and Improving. A pill (`Surface`, same shape and `MistyType.body` as the existing one, below the mist counter, `AnimatedVisibility`) shows the status text; it is hidden in Idle.
- [ ] **Step 4: Strings** in English and Dutch ("Looking for you in the mist…", "Getting a better fix (about %1$d m)", "Can't find you yet. Try going outside, or check that Location is on."; Dutch equivalents, no caps).
- [ ] **Step 5: Verify on the Pixel (Dev app only):** build and install with `./gradlew :app:installDebug -- ` to the Dev package, confirm foreground and a fresh screenshot, pan the map away, tap locate: expect the camera to fly to you and the pill to show only briefly or not at all with a warm fix. Then force a slow case by stopping the app, waiting, and tapping locate right after launch to see the spinner and pill. Screenshot each state.
- [ ] **Step 6: Release notes:** add under "Next release" in `releases.md`: **Changed: locate button shows what it is doing.** Spinner and a short message while it finds you; never flies to an old position; says so if it cannot find you. Android only.
- [ ] **Step 7: Run all shared tests and `:app:testDebugUnitTest`.** Expected: PASS.
- [ ] **Step 8: Commit** `git commit -m "Show locate progress: spinner, status pill, fly only to a fresh fix"` (include `releases.md` and strings).
