# Opening clearing and iPhone locate status Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Show-only opening clearing on Android and iPhone, and the locate status on the iPhone.

**Architecture:** `OpeningClearing` (shared, pure, tested). Android draws it in `FogPainter`; iPhone adds it as a virtual spot in the mask build. iPhone locate status reuses `LocateRules`.

**Tech Stack:** Kotlin Multiplatform, Android views and Compose, Swift/UIKit/SwiftUI, Core Location, MapLibre.

**Spec:** `docs/superpowers/specs/2026-11-28-opening-clearing-and-ios-locate-design.md`

## Global Constraints

- The preview is never stored: no `TrailPoint`, no database write, no change to `FogStore.version` or the count.
- Radius = `FogSettings.startRadiusM`; animation 1500 ms ease-out; hidden when `PinRules.isCleared` at the position or the walk has a spot.
- JDK: `export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home`; shared tests `./gradlew :shared:testAndroidHostTest`; Xcode: `export DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer`; iOS simulator id `2FE95100-08CE-4D11-A278-CE425F1764C3` (iPhone 18 Pro).
- Devices: Pixel `57291FDCH000SR` Dev app only (focus check and fresh screenshot before every tap, never unlock); iOS simulator only. No upload to App Store Connect without asking.
- No all caps, no emoji, English and Dutch strings.

## Review Focus

- On cleared ground: no preview. Not recording, uncleared: preview. Recording with no spot yet: preview. Recording with a spot: none.
- Radius and fade: 0 at the start, full after 1500 ms, never above 1.
- Preview never reaches the database, the mist count, backups or the postcard.
- Position jumps (network to GPS): the preview follows without restarting the fade.
- iPhone: a cached old Core Location fix must not move the camera or show as "here".

---

### Task 1: OpeningClearing rules (shared)

**Files:** Create `shared/src/commonMain/kotlin/com/mistysteps/app/fog/OpeningClearing.kt`; Test `shared/src/commonTest/kotlin/com/mistysteps/app/fog/OpeningClearingTest.kt`.

**Interfaces:**
- Produces: `object OpeningClearing { const val FADE_MS = 1_500L; fun visible(hasPosition: Boolean, recording: Boolean, sessionHasSpots: Boolean, clearedHere: Boolean): Boolean; fun progress(elapsedMs: Long): Float }`

- [ ] **Step 1: Write failing tests** `noPositionHidesIt`, `clearedGroundHidesIt`, `idleOnFogShowsIt`, `recordingWithoutASpotShowsIt`, `recordingWithASpotHidesIt`, `progressStartsAtZero` (0 and negative give 0f), `progressIsHalfwayBeforeHalfTime` (at 750 ms strictly between 0.5 and 1), `progressEndsAtOne` (1500 and 9000 give 1f), `progressNeverDecreases` (steps of 50 ms).
- [ ] **Step 2: Run** `./gradlew :shared:testAndroidHostTest`. Expected: FAIL (unresolved reference).
- [ ] **Step 3: Implement** as signatured: `visible = hasPosition && !clearedHere && !(recording && sessionHasSpots)`; `progress` ease-out cubic `1 - (1 - t)^3`, `t` = elapsed / `FADE_MS` clamped to 0..1.
- [ ] **Step 4: Run tests.** Expected: PASS.
- [ ] **Step 5: Commit** `git commit -m "OpeningClearing: when the preview shows and how it fades in"`

### Task 2: Android preview

**Files:** Modify `app/src/main/java/com/mistysteps/app/data/FogStore.kt` (`val sessionHasSpots: Boolean get() = sessionPoints > 0`), `app/src/main/java/com/mistysteps/app/fog/FogPainter.kt`, `FogView.kt`, `app/src/main/java/com/mistysteps/app/ui/MapController.kt`.

**Interfaces:**
- Consumes: `OpeningClearing`, `LocateRules.pickTarget`, `PinRules.isCleared`, `FogSettings.startRadiusM`.
- Produces: `FogPainter.preview: PreviewSpot?` (`data class PreviewSpot(val lat: Double, val lon: Double, val radiusM: Double, val shownAt: Long)`, main thread); `FogView.setPreview(spot: PreviewSpot?)`; `MapController.updatePreview()`.

- [ ] **Step 1: In `FogPainter.draw`**, inside the `saveLayer`, after the mask cut-out, if `preview` is set draw `brush` with `cutPaint` into a rect centred on `proj.toScreen(lat, lon)` with half-size `proj.metersToPixels(radiusM, lat) * OpeningClearing.progress(now - shownAt)`; while progress < 1 call `host.postInvalidateOnAnimation()` so battery saver still animates.
- [ ] **Step 2: In `MapController`** add `updatePreview()`: position = `pickTarget(...)`; `visible(...)` with `PinRules.isCleared(FogStore.index, lat, lon)` and `FogStore.session != null`, `FogStore.sessionHasSpots`; set the spot (keep `shownAt` of the previous one while it stays visible, new `shownAt` when it becomes visible); call it on every GPS or network fix, when `FogStore.version` changes, when recording starts, and once a second while the map is visible. Pass the result to the fog view.
- [ ] **Step 3: Build** `./gradlew :shared:testAndroidHostTest :app:assembleDebug`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 4: Device check (Dev app):** at a spot with no cleared ground (or after panning the check to uncleared ground is not possible: use the real position), launch the app and confirm the clearing opens within about 1.5 s and that no new spot appears (`dumpsys`-free: compare the mist count pill and the number on the stats page before and after). Screenshot before, during and after.
- [ ] **Step 5: Commit** `git commit -m "Opening clearing: the mist opens around you when the app has a position (Android)"`

### Task 3: iPhone preview

**Files:** Modify `iosApp/MistySteps/FogModel.swift` (`var sessionHasSpots: Bool { sessionPoints > 0 }`), `iosApp/MistySteps/FogOverlayView.swift`, `iosApp/MistySteps/MapView.swift` or `ContentView.swift` (feed the position).

**Interfaces:** Consumes `OpeningClearing.shared`, `PinRules.shared.isCleared`, `FogSettings.shared.startRadiusM`. Produces `FogOverlayView.setPreview(lat: Double, lon: Double)?`.

- [ ] **Step 1:** In `FogOverlayView.request`, append one extra spot (mercator x, y, radius units times progress) to the `spots` data when a preview is visible; add `previewDirty` so `mapMoved` rebuilds when the preview is on and animating (a rebuild about every 100 ms until progress reaches 1; one rebuild per position change after).
- [ ] **Step 2:** Feed the position and recording state from `ContentView`/`MapView` (hidden while `fog.session != nil && fog.sessionHasSpots`, or cleared ground).
- [ ] **Step 3: Build** for the simulator (see Global Constraints). Expected: exit 0.
- [ ] **Step 4: Simulator check:** `xcrun simctl location <id> set 53.2194,6.5665` (Groningen), install, launch, screenshot before and after the fade; no spot saved (spot count unchanged in the debug strip, `-debugstrip 1`).
- [ ] **Step 5: Commit** `git commit -m "Opening clearing on the iPhone"`

### Task 4: iPhone locate status

**Files:** Modify `shared/src/iosMain/kotlin/com/mistysteps/app/ui/IosTexts.kt` (or the file that holds `showMyLocationText`), `iosApp/MistySteps/LocationModel.swift`, `ContentView.swift`, `HubView.swift`; strings in `shared/strings`.

**Interfaces:** Consumes `LocateRules.shared.status(fix:now:tappedAt:approx:)`, `LocateRules.shared.shouldFly(...)`, `Fix(...)` built from `CLLocation` (`time` = timestamp in ms, accuracy, no bearing or speed needed). Produces `LocationModel.freshFix: CLLocation?` (newest fix younger than 10 s) and `ContentView.locateStatus`.

- [ ] **Step 1:** Texts `locateLookingText()`, `locateImprovingText(meters)`, `locateNotFoundText()` (reuse the strings already added for Android).
- [ ] **Step 2:** `LocationModel` keeps `lastLocation` and only publishes `coordinate` for fixes younger than 10 s, so a cached old fix never moves the camera; `locate()` stamps `tappedAt`, polls every 500 ms (as Android), flies once per tap via `following = true`, sets `locateStatus`, clears after the message.
- [ ] **Step 3:** `HubView` locate button shows a `ProgressView` while status is Looking or Improving; the message uses the hint slot in `ContentView`.
- [ ] **Step 4: Build** for the simulator. Expected: exit 0.
- [ ] **Step 5: Simulator check:** with a set location the tap flies; with `simctl location clear` the tap shows looking then "can't find you" after 20 s. Screenshots.
- [ ] **Step 6: Commit** `git commit -m "iPhone: locate status like Android"`

### Task 5: Release notes, local archive, merge

**Files:** Modify `releases.md`.

- [ ] **Step 1:** Release notes lines (opening clearing on both; iPhone locate status).
- [ ] **Step 2: Run** all tests: `./gradlew :shared:testAndroidHostTest testDebugUnitTest :app:assembleDebug` and the simulator build. Expected: PASS and exit 0.
- [ ] **Step 3:** `tools/ios-testflight.sh` WITHOUT `--upload` (archive and export only), with a 10 minute limit; if the Gradle step hangs at 0 percent CPU, report it and stop.
- [ ] **Step 4: Commit** and merge into `main` (fast-forward), no push.
