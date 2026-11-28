# Mist cleared slider Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the three-stop Mist cleared slider with a 5 to 25 m slider under one large animated circle and a single value label.

**Architecture:** `FogSettings` in `shared` gets a range and `normalize`; both platforms normalize saved values at start. `ClearRadiusCard` (shared Compose) draws the circle in a square Canvas and a plain Slider.

**Tech Stack:** Kotlin Multiplatform, Compose Multiplatform, `commonTest`.

**Spec:** `docs/superpowers/specs/2026-11-28-radius-slider-design.md`

## Global Constraints

- Range 5 to 25 m, whole metres, default 25 m. Old saved 50 m becomes 25 m; 10 m stays 10 m.
- No all caps, no emoji, sizes from `MistyType`; English and Dutch strings; no text or labels on the slider itself.
- JDK: `export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home`. Shared tests: `./gradlew :shared:testAndroidHostTest`.
- Device: Pixel `57291FDCH000SR`, Dev app only (`com.potloodgum.mistysteps.debug`); confirm foreground and a fresh screenshot before every tap; never unlock the phone.

## Review Focus

- Saved value 50.0: loads as 25.0. Saved 0 or negative or NaN: loads as 5.0 or default, never crashes.
- Saved value 12.4: loads as 12.0 (whole metres).
- Slider at the minimum: circle is a fifth of the width, still visible.
- Fractional slider values during a drag: stored radius is always a whole number.
- Recorder spacing at 5 m: 100 m of walking gives 20 spots, not a gap.

---

### Task 1: FogSettings range and normalize

**Files:**
- Modify: `shared/src/commonMain/kotlin/com/mistysteps/app/data/TrailPoint.kt:12-29` (`FogSettings`)
- Create: `shared/src/commonTest/kotlin/com/mistysteps/app/data/FogSettingsTest.kt`
- Modify: `shared/src/commonTest/kotlin/com/mistysteps/app/record/WalkRecorderTest.kt:112-132`
- Modify: `app/src/main/java/com/mistysteps/app/data/FogStore.kt:87`, `iosApp/MistySteps/FogModel.swift:44-45`

**Interfaces:**
- Produces: `FogSettings.MIN_M: Double = 5.0`, `MAX_M: Double = 25.0`, `DEFAULT_M: Double = 25.0`, `fun normalize(radiusM: Double): Double`, `var clearRadiusM: Double = DEFAULT_M`, `startRadiusM` unchanged. Removes `LITTLE_M`, `MEDIUM_M`, `LOT_M`, `LEVELS`, `levelOf`.

- [ ] **Step 1: Write failing tests** in `FogSettingsTest`: `fiftyBecomesTwentyFive` (`normalize(50.0) == 25.0`), `tenStaysTen`, `belowMinimumBecomesFive` (`normalize(3.0)` and `normalize(-4.0)` equal 5.0), `fractionsRoundToWholeMetres` (`normalize(12.4) == 12.0`, `normalize(12.6) == 13.0`), `nanBecomesDefault` (`normalize(Double.NaN) == FogSettings.DEFAULT_M`), `defaultIsTwentyFive`. Change `WalkRecorderTest.theChosenRadiusIsUsedForEverySpot` to use `FogSettings.MIN_M`: first spot radius 10.0 (start radius), step of 100 m gives 20 points of radius 5.0.
- [ ] **Step 2: Run** `./gradlew :shared:testAndroidHostTest`. Expected: FAIL (compile error, `normalize` and `MIN_M` missing).
- [ ] **Step 3: Implement** the constants and `normalize` (NaN gives `DEFAULT_M`; otherwise round to whole metres with `kotlin.math.roundToInt`, clamp to the range); remove the old constants, `LEVELS` and `levelOf`; `clearRadiusM = DEFAULT_M`. `FogStore.init` loads with `FogSettings.normalize(prefs.getFloat(KEY_CLEAR_RADIUS, FogSettings.DEFAULT_M.toFloat()).toDouble())`; `FogStore.setClearRadius` stores `FogSettings.normalize(radiusM)` and sets `clearRadiusM` to it. `FogModel.swift`: `if saved > 0 { FogSettings.shared.clearRadiusM = FogSettings.shared.normalize(radiusM: saved) }`. `StatsIos.kt` setter also stores the normalized value.
- [ ] **Step 4: Run** `./gradlew :shared:testAndroidHostTest :app:assembleDebug`. Expected: PASS. (The card still references removed names until Task 2: if it fails to compile, do Task 2's card change in the same commit; ledger the ruling.)
- [ ] **Step 5: Commit** `git commit -m "FogSettings: 5 to 25 m range with normalize; old saved values still load"`

### Task 2: The circle card

**Files:**
- Modify: `shared/src/commonMain/kotlin/com/mistysteps/app/ui/ClearRadiusCard.kt`
- Modify: `shared/strings/values/strings.xml`, `shared/strings/values-nl/strings.xml` (`radius_value` = `%1$d m`; remove `radius_little`, `radius_medium`, `radius_lot`)
- Modify: `releases.md`

**Interfaces:**
- Consumes: `FogSettings.MIN_M`, `MAX_M`, `normalize`.
- Produces: `ClearRadiusCard(radiusM: Double, onRadiusChange: (Double) -> Unit)` (unchanged signature; callers in `AndroidYouScreen.kt` and `StatsIos.kt` keep working).

- [ ] **Step 1: Implement** the card: `Surface`/`Column` as now with title and body line; then a `Canvas` with `Modifier.fillMaxWidth().aspectRatio(1f)` drawing a circle of diameter `animateFloatAsState(radius / MAX_M, spring)` times the canvas width, centred, green `0xFF9CC48B`, with a dark `Ink` dot of about 3 percent of the width in the centre; below it the label `stringResource(Res.string.radius_value, radius.toInt())` in `MistyType.title`, `FontWeight.SemiBold`, `Ink`, centred; then the `Slider` (`valueRange = MIN_M.toFloat()..MAX_M.toFloat()`, `steps = 19`, `onValueChange = { onRadiusChange(FogSettings.normalize(it.toDouble())) }`) with the existing round thumb and gapless track and no labels. Remove `ClearingArt`, `RadiusLabel` and the old strings' uses.
- [ ] **Step 2: Strings and release notes:** add and remove strings as listed; rewrite the "New: Mist cleared setting" and "Changed default" bullets in `releases.md` (slider from 5 to 25 m with a circle that grows as you drag; default 25 m; former 50 m choice becomes 25 m; Android and iPhone).
- [ ] **Step 3: Run** `./gradlew :shared:testAndroidHostTest :app:assembleDebug`. Expected: PASS, no unresolved references.
- [ ] **Step 4: Verify on the Pixel (Dev app):** install with `adb -s 57291FDCH000SR install -r app/build/outputs/apk/debug/app-debug.apk`, launch by explicit component, open the You page (character button) and scroll to the card, screenshot at the saved value, drag the slider to both ends and screenshot each (circle fills the width at 25 m, a fifth at 5 m, label matches). Restore the slider to 25 m afterwards (that is the Dev app's setting) and tell the user.
- [ ] **Step 5: Commit** `git commit -m "Mist cleared card: one animated circle and a 5 to 25 m slider"`
