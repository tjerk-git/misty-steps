# Locate feedback (design, approved 2026-11-28)

## Intent and why
After a long trip (Groningen to Leeuwarden) the locate button felt slow: the app held the phone's last known fix
(old, in Groningen) and flew to it, or showed a short toast, then moved again when a fresh GPS fix finally arrived.
Nothing on screen said what was going on. Show the user what is happening while a fix is fetched.

## Goals
- Tapping locate never flies to an old position; it flies to a fresh one.
- While waiting, the user sees the state: looking, getting a better fix (with accuracy), or not found.
- A tap re-checks that GPS is registered, so switching Location on after opening the app also recovers.

## Non-goals
- No network or fused provider (no Play services, on purpose).
- No change to recording, the follow camera, or the character marker.
- Slider redesign is a separate, not yet approved, change.

## Constraints
- Compose UI in `shared` where possible (iPhone shares it); Android location code in `LocationFeed`.
- Strings in English and Dutch in `shared/strings`. No all caps, no emoji, sizes from `MistyType`.

## Approaches considered
1. Spinner and pill driven by a small state machine in `shared` (chosen): testable decision logic, same look on both platforms.
2. Toast only: cheap, but a toast cannot show progress or a timeout. Rejected.
3. Request a single `getCurrentLocation` fix: API 30+ only and still needs the UI state. Not needed.

## Design
- `LocateState` in `shared`: `Idle`, `Looking`, `Improving(accuracyM)`, `NotFound`. Pure function of
  (fix, now, tapTime, accuracy) using `FixRules.isStale` (10 s) and a 20 s timeout.
- Tap with a fresh fix: fly at once. Tap with a stale or missing fix: enter `Looking`; fly when a fresh fix arrives.
- Locate button shows a small spinner in `Looking` and `Improving`.
- A pill under the mist counter shows the text for the state; it disappears on arrival.
- `NotFound` after 20 s: "Can't find you yet..." stays until the next tap or a fix.
- `LocationFeed.start()`: set `listening` only after a successful register; `onProviderEnabled` registers.
- Release notes: line under "Next release" in `releases.md`.

## Left to the builder
Exact wording of the Dutch strings, spinner size, pill placement details, and how the pill is animated.
