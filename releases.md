# Releases

One release every two weeks (reminder in Todododo, every other Thursday from 2026-12-10). New work is
kept for the next release: add each change under "Next release" as it lands, in the same commit when
you can. At release time, `/fdroid-release` turns the list into the user-facing changelog, then moves
the section down under its version and date. Older releases: see "Releases" in `workflow.md`.

## Next release (planned 2026-12-10, probably 1.9.0)

Merged into main on 2026-11-28 (branch `clear-radius-typography`, now deleted). Not pushed to GitHub yet.

- **New: "Curious places" teaser (Android and iPhone).** A card under Your maps on the You page says small, odd places picked by local guides are coming, shown above the mist. It is only a teaser: five pixel icons, a "Coming soon" tag and two lines of text, English and Dutch. It loads nothing, sends nothing and does nothing when tapped. `CuriousPlacesCard` and `SightTeaser` in `shared`.
- **Fixed: the mist no longer glitches while you zoom (Android and iPhone).** The drifting swirl in the mist was placed from the map's world position, which jumps by millions of pixels per zoom step, so during a pinch the swirl landed somewhere new every frame. It now follows the map by how far the middle of the screen moved, so panning carries it along and zooming leaves it still. `SwirlAnchor` in `shared`, with tests. Checked on the Pixel by pinch-zooming in the Dev build; not yet on an iPhone.
- **New: Mist cleared setting.** You > Settings has a slider from 5 to 25 m under one big circle that grows and shrinks as you drag, with the distance under the circle. New steps only; old spots keep their size. Android and iPhone.
- **Changed default:** a step now clears at most 25 m (was a fixed 50 m); the default is 25 m. Everyone starts at 25 m until they move the slider. Say so in the changelog.
- **Changed: type.** All text follows one golden-ratio scale (9.9, 16, 25.9, 41.9) and nothing is in all caps. Card titles and section headers are body size, semibold. Fine print (hints, small labels) is smaller than before.
- **Changed: locate button shows what it is doing (Android).** A spinner on the button and a short message while it finds you ("Looking for you in the mist...", "Getting a better fix (about 40 m)", or "Can't find you yet" after 20 s). It no longer flies to an old position (for example Groningen after a trip to Leeuwarden); it flies once a fresh fix arrives. Also: if Location was off when the app opened, tapping locate registers GPS again. iPhone: the same spinner and message, and an old cached position no longer moves the camera (the network step is Android only: iOS blends Wi-Fi, mobile network and GPS itself).
- **Changed: locate is fast again (Android).** When GPS has no fresh position yet (indoors, or after a long trip) the map goes at once to a rough position from Wi-Fi and the mobile network, says "Roughly here (about 110 m). Looking for GPS...", and moves to the real GPS position as soon as it arrives. Only the map uses the rough position: walks, the mist and pins still use GPS only. Uses the phone's network location (on most phones that is provided by Google), nothing is added to the app.
- **New: the mist opens around you when you open the app (Android and iPhone).** As soon as the app has your position, a soft clearing opens around your character, so it does not feel dead before you press Start wandering. It is only a picture: nothing is saved, the trail and the mist count do not change, and it never shows on ground you already cleared. At least 40 dp wide at any zoom; once the walk has its first real spot, the real spots are what you see.
- **Internal:** recorder places spots at most one radius apart, so a small radius leaves no gaps. `FogSettings` and `MistyType` in `shared`.
- **Tried (2026-11-28):** on the Pixel (Dev app): the slider card (5 m small, 25 m fills the width), the locate feedback and the opening clearing (with the debug mock location). In the iPhone simulator: the opening clearing and the locate spinner and message. Not yet: the ring and the type on the S21, a real iPhone, the iPhone slider card, and the locate timeout message on the iPhone.

## 1.8.0 (versionCode 14), 2026-11-26

- Note when you tap Start wandering: lock your phone and put it in your pocket, it keeps recording.
- Notification after 10 minutes standing still while wandering.
- Fun facts compare you with Dutch things only.
- Release builds use R8 shrinking and obfuscation (not visible to users).
