# Network approximation for locate (design, approved 2026-11-28)

## Intent and why
GPS often has no fix indoors or on a cold start, so the locate button waited and then gave up ("failing so much").
The phone usually has a network (Wi-Fi and cell) position within seconds, about 50 to 150 m accurate. Users expect locate
to just work, and using the internet when it is there is fine. So: show a fast approximation first, then GPS.

## Goals
- Tap locate: fresh GPS fix goes first. If there is none, fly at once to a fresh network fix and say it is rough.
- A GPS fix that arrives later takes over: fly again, message gone; follow mode keeps tracking it after that.

## Non-goals (anti-goals)
- Recording, fog clearing, pins and the character marker stay GPS-only. A rough fix never clears mist or places a pin.
- No Play services; the network provider is the platform's own (`LocationManager.NETWORK_PROVIDER`).
- No satellite counter and no longer timeout.

## Design (my calls where marked)
- `LocationFeed` also listens to `NETWORK_PROVIDER` (every 5 s, my call, to spare battery) and seeds from its last known
  location, in the same start and stop as GPS. Its fixes go to a separate `lastApprox`, never into `fix` or `lastLocation`.
- `LocateRules` (shared): `pickTarget(gps, approx, now)` (fresh GPS, else fresh approx, else the old GPS fix as today);
  `shouldFlyApprox(...)`; new status `Approximate(accuracyM)` while there is no fresh GPS but a fresh approx, within the 20 s window;
  after 20 s with an approx the status ends quietly (Idle), without one it is NotFound as before.
- The map camera target (`MistyMap` target lambda) uses `pickTarget`, so locate and follow use the approximation while GPS is stale
  and glide to GPS once it is fresh.
- Freshness of both fixes uses the monotonic clock, like the GPS fix does now.
- Pill text "Roughly here (about 110 m). Looking for GPS…" (English and Dutch, no caps, no emoji); spinner stays on.
- Release notes line under "Next release".

## Left to the builder
Exact Dutch wording; the network listener is skipped when the provider is missing or disabled (`allProviders`, `isProviderEnabled`).
