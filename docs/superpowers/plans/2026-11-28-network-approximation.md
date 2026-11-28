# Network approximation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** When GPS has no fresh fix, locate flies at once to a fresh network fix and says it is rough; GPS takes over when it arrives.

**Architecture:** Pure rules in `LocateRules` (shared). `LocationFeed` keeps a separate network fix. `MapController` exposes it and feeds the map target; `MistyScreen` drives the status.

**Tech Stack:** Kotlin, Compose, KMP `shared` with `commonTest`.

**Spec:** `docs/superpowers/specs/2026-11-28-network-approximation-design.md`

## Global Constraints

- Network fixes never reach recording, fog, pins or the character marker. No Play services.
- Fresh = `FixRules.isStale` (10 s) on fixes aged with `elapsedRealtimeNanos`. Window for the message and the GPS fly: 20 s (`LocateRules.TIMEOUT_MS`).
- No all caps, no emoji, English and Dutch strings. JDK: `export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home`; tests `./gradlew :shared:testAndroidHostTest`.
- Device: Pixel `57291FDCH000SR`, Dev app only; focus check and fresh screenshot before every tap; never unlock the phone.

## Review Focus

- Fresh GPS and fresh approx at once: GPS wins, no approximation message.
- Approx stale or missing and no GPS: Looking, as today.
- GPS arrives after the approximation fly, inside 20 s: flies again once, message gone.
- Approximation fly happens once per tap, not on every poll.
- Network provider missing or disabled: no crash, behaves as today.

---

### Task 1: LocateRules approximation

**Files:** Modify `shared/src/commonMain/kotlin/com/mistysteps/app/map/LocateRules.kt`; Test `shared/src/commonTest/kotlin/com/mistysteps/app/map/LocateRulesTest.kt`.

**Interfaces:**
- Produces: `LocateStatus.Approximate(val accuracyM: Int?)`; `status(fix: Fix?, now: Long, tappedAt: Long?, approx: Fix? = null): LocateStatus`; `shouldFlyApprox(gps: Fix?, approx: Fix?, now: Long, tappedAt: Long, flown: Boolean): Boolean`; `pickTarget(gps: Fix?, approx: Fix?, now: Long): Fix?`.

- [ ] **Step 1: Write failing tests** named: `freshApproxWithoutGpsIsApproximate` (accuracy 116.3f gives `Approximate(116)`), `approxWithNullAccuracyIsApproximateNull`, `staleApproxIsStillLooking`, `freshGpsBeatsApprox`, `approxAfterTimeoutEndsQuietly` (Idle), `noApproxAfterTimeoutIsNotFound`, `shouldFlyApproxWhenOnlyApproxIsFresh` (true), `shouldNotFlyApproxWhenGpsIsFresh`, `shouldNotFlyApproxTwice` (`flown = true` gives false), `shouldNotFlyApproxAfterTimeout`, `shouldNotFlyApproxToAStaleApprox`, `pickTargetPrefersFreshGps`, `pickTargetUsesFreshApproxWhenGpsIsStale`, `pickTargetFallsBackToStaleGps`, `pickTargetNullWhenNothing`.
- [ ] **Step 2: Run** `./gradlew :shared:testAndroidHostTest`. Expected: FAIL (compile error, missing members).
- [ ] **Step 3: Implement** the signatures above. `status` with no fresh GPS: within the timeout, a fresh approx gives `Approximate(accuracy rounded, null for NaN or none)`, otherwise `Looking`; after the timeout a fresh approx gives `Idle`, otherwise `NotFound`. A fresh GPS fix behaves exactly as before. `shouldFlyApprox`: not flown, `now - tappedAt < TIMEOUT_MS`, GPS not ready to fly, approx ready to fly. `pickTarget`: fresh GPS, else fresh approx, else `gps`.
- [ ] **Step 4: Run tests.** Expected: PASS (all of `LocateRulesTest`, whole shared suite).
- [ ] **Step 5: Commit** `git commit -m "LocateRules: fast network approximation before GPS"`

### Task 2: LocationFeed and MapController

**Files:** Modify `app/src/main/java/com/mistysteps/app/map/LocationFeed.kt`, `app/src/main/java/com/mistysteps/app/ui/MapController.kt`.

**Interfaces:**
- Consumes: `LocateRules.pickTarget`.
- Produces: `LocationFeed.lastApprox: Location?` (volatile, network only); `MapController.approxFix(now: Long): Fix?` (same rebasing as `currentFix(now)`); the `MistyMap` target lambda returns `pickTarget(currentFix(now), approxFix(now), now)` as a `LatLon`.

- [ ] **Step 1: In `LocationFeed.start()`** after the GPS registration, if `NETWORK_PROVIDER in manager.allProviders && manager.isProviderEnabled(NETWORK_PROVIDER)`, register `networkListener` (5 s, 0 m) and take `getLastKnownLocation(NETWORK_PROVIDER)` into `lastApprox` when newer; `networkListener.onLocationChanged` stores the newest; `stop()` removes it. Network fixes never touch `fix` or `lastLocation`.
- [ ] **Step 2: In `MapController`** add `approxFix(now)` and switch the `MistyMap` target lambda as above (keep `myLocation()` and markers on GPS only).
- [ ] **Step 3: Run** `./gradlew :shared:testAndroidHostTest :app:assembleDebug`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 4: Commit** `git commit -m "LocationFeed: keep a separate network fix; map target falls back to it"`

### Task 3: Screen, strings, notes, device check

**Files:** Modify `app/src/main/java/com/mistysteps/app/ui/MistyScreen.kt` (locate loop and pill text), `shared/strings/values/strings.xml`, `shared/strings/values-nl/strings.xml`, `releases.md`.

**Interfaces:** Consumes `LocateRules.status(..., approx)`, `shouldFlyApprox`, `MapController.approxFix(now)`; produces strings `locate_approximate` (`%1$d`) and `locate_approximate_unknown`.

- [ ] **Step 1: Loop:** add `flownApprox` state (reset in `startLocate`); pass `approx = map.approxFix(now)` to `status`, also in `startLocate`; call `map.flyToMe()` when `shouldFlyApprox(gps, approx, now, tapped, flownApprox || flown)` (then set `flownApprox = true`); keep the GPS `shouldFly` with `flown` as is, so a later GPS fix flies again and clears the message. Spinner shows for `Approximate` too; the banner steps aside for it like the other statuses.
- [ ] **Step 2: Strings** English "Roughly here (about %1$d m). Looking for GPS…" and "Roughly here. Looking for GPS…"; Dutch equivalents.
- [ ] **Step 3: Release notes** line under "Next release".
- [ ] **Step 4: Run** `./gradlew :shared:testAndroidHostTest :app:assembleDebug`. Expected: PASS.
- [ ] **Step 5: Device check (Dev app):** install, force-stop and launch, tap locate straight away. Expect the camera to fly to the network position with "Roughly here (about N m)…" when GPS has no fresh fix, and the message to go when GPS arrives. Screenshot each state.
- [ ] **Step 6: Commit** `git commit -m "Locate: fly to the network approximation first, then GPS"`
