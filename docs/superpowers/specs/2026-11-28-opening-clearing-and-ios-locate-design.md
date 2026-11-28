# Opening clearing and iPhone locate status (design, approved 2026-11-28)

## Intent and why
1. You open the app somewhere new and nothing happens: the map is mist until you press Start wandering. It feels dead.
   The mist should open around you straight away. Decision (user): show only, nothing is saved.
2. The iPhone must ship with the same features as Android (user's rule): the locate status (spinner and message, no fly to
   an old position) comes to the iPhone too.

## Goals
- A soft clearing of start-of-walk size (`FogSettings.startRadiusM`) opens around your position within about 1.5 s of the
  app having one, on both platforms, while you are not already standing on cleared ground.
- It is only drawn: never written to the trail, the mist count, walks or backups.
- When you start wandering it is replaced seamlessly by the real start spot (same size); once the walk has recorded its first
  spot the preview never shows again for that walk.
- iPhone locate: spinner on the locate button, a status message (looking, getting a better fix, can't find you), and no
  flying to an old position.

## Non-goals (anti-goals)
- No saving of the preview. No clearing by opening the app. The preview never extends cleared ground when you are already on it.
- iPhone gets no separate network fix: Core Location already blends Wi-Fi, cell and GPS.

## Constraints
- Rules live in `shared` (`OpeningClearing`), tested in `commonTest`; drawing is per platform.
- English and Dutch strings; no all caps, no emoji; sizes from `MistyType`.

## Approaches considered
1. Draw the preview as an extra soft cut-out each frame (Android) / as a virtual spot in the mask build (iPhone) (chosen):
   same brush as real spots, so the swap to the real spot does not jump.
2. Save a real start spot on open: rejected by the user (show only).
3. A separate glow image above the mist: cannot remove mist, so it would look pasted on. Rejected.

## Design (my calls where marked)
- `OpeningClearing.visible(hasPosition, recording, sessionHasSpots, clearedHere)`: true when there is a position, you are not
  on cleared ground, and the walk has not recorded a spot yet. `progress(elapsedMs)`: ease-out over 1500 ms, 0 to 1.
- Position: Android `LocateRules.pickTarget` (recent GPS, else network); iPhone the Core Location position. The preview follows it.
- Android: `FogPainter` draws the brush bitmap with `DST_OUT` at the position, radius = start radius in pixels times progress.
  `MapController` refreshes the preview about once a second and on fix, version and recording changes.
- iPhone: `FogOverlayView` adds the preview as one extra spot when it builds the mask, and rebuilds about 10 times a second
  while the preview animates (my call).
- `FogStore` and `FogModel` expose `sessionHasSpots`.
- iPhone locate: `LocateRules` and `LocateStatus` from `shared` (Swift can call them); the Core Location fix time is the fix
  time; fixes older than 10 s do not move the camera; a published `locateStatus` drives the spinner and the message. New
  strings in `IosTexts`.
- Release notes: lines under "Next release".

## Left to the builder
Exact animation easing curve constants, where the iPhone message sits (same slot as the other banner), Dutch wording.
