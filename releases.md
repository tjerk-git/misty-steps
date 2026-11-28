# Releases

One release every two weeks (reminder in Todododo, every other Thursday from 2026-12-10). New work is
kept for the next release: add each change under "Next release" as it lands, in the same commit when
you can. At release time, `/fdroid-release` turns the list into the user-facing changelog, then moves
the section down under its version and date. Older releases: see "Releases" in `workflow.md`.

## Next release (planned 2026-12-10, probably 1.9.0)

Merged into main on 2026-11-28 (branch `clear-radius-typography`, now deleted). Not pushed to GitHub yet.

- **New: Mist cleared setting.** You > Settings has a slider from 5 to 25 m under one big circle that grows and shrinks as you drag, with the distance under the circle. New steps only; old spots keep their size. Android and iPhone.
- **Changed default:** a step now clears at most 25 m (was a fixed 50 m); the default is 25 m. Everyone starts at 25 m until they move the slider. Say so in the changelog.
- **Changed: type.** All text follows one golden-ratio scale (9.9, 16, 25.9, 41.9) and nothing is in all caps. Card titles and section headers are body size, semibold. Fine print (hints, small labels) is smaller than before.
- **Changed: locate button shows what it is doing (Android).** A spinner on the button and a short message while it finds you ("Looking for you in the mist...", "Getting a better fix (about 40 m)", or "Can't find you yet" after 20 s). It no longer flies to an old position (for example Groningen after a trip to Leeuwarden); it flies once a fresh fix arrives. Also: if Location was off when the app opened, tapping locate registers GPS again. iPhone: not yet.
- **Changed: locate is fast again (Android).** When GPS has no fresh position yet (indoors, or after a long trip) the map goes at once to a rough position from Wi-Fi and the mobile network, says "Roughly here (about 110 m). Looking for GPS...", and moves to the real GPS position as soon as it arrives. Only the map uses the rough position: walks, the mist and pins still use GPS only. Uses the phone's network location (on most phones that is provided by Google), nothing is added to the app.
- **Internal:** recorder places spots at most one radius apart, so a small radius leaves no gaps. `FogSettings` and `MistyType` in `shared`.
- **Tried on the Pixel (Dev app, 2026-11-28):** the slider card (5 m small, 25 m fills the width) and the locate feedback. Not yet: the ring and the type on the S21, and the iPhone (shared Kotlin compiles for the simulator; needs an Xcode build and a TestFlight build).

## 1.8.0 (versionCode 14), 2026-11-26

- Note when you tap Start wandering: lock your phone and put it in your pocket, it keeps recording.
- Notification after 10 minutes standing still while wandering.
- Fun facts compare you with Dutch things only.
- Release builds use R8 shrinking and obfuscation (not visible to users).
