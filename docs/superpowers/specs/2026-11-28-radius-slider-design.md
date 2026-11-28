# Mist cleared slider: one big circle (design, approved 2026-11-28)

## Intent and why
The Mist cleared card (You > Settings) felt crowded: pixel art at both ends, three labels and a three-stop slider.
Replace it with one large circle that grows and shrinks as you drag a plain slider, and a single label under the circle.

## Goals
- The circle takes the card's full width at the maximum and animates smoothly while dragging.
- Range 5 to 25 m in whole metres. The label under the circle shows the value ("12 m").
- The slider has no labels and no text.

## Non-goals
- No change to how a step clears mist, to old spots, or to the recorder rules (spots at most one radius apart).
- No pixel art in this card any more.

## Constraints
- Compose in `shared` (Android and iPhone share the card). English and Dutch strings. No all caps, no emoji, sizes from `MistyType`.
- Saved values from the old slider (10, 25, 50 m) must still load: 50 becomes 25, 10 stays 10.

## Approaches considered
1. Plain `Slider` over a continuous range, snapping to whole metres, circle drawn in a square `Canvas` (chosen).
2. Keep stops and just restyle: does not give the 5 to 25 m range asked for.
3. Custom drag gesture on the circle itself: more to build, and the user asked for a slider underneath.

## Design (my calls where marked)
- `FogSettings`: `MIN_M = 5.0`, `MAX_M = 25.0`, `DEFAULT_M = 25.0`, `normalize(radiusM)` rounds to whole metres and clamps to the range. `LEVELS`, `LITTLE_M`, `MEDIUM_M`, `LOT_M`, `levelOf` go away. Both platforms run saved values through `normalize` at start.
- `ClearRadiusCard`: title, one body line (kept), a square `Canvas` of full inner width, the value label, the slider. Circle diameter = radius / `MAX_M` times the canvas width, animated with a spring. Circle fill is the old green (`0xFF9CC48B`) with a dark dot in the centre (my call). Label uses `MistyType.title`, semibold (my call). Slider: `valueRange = 5f..25f`, `steps = 19`, same round thumb and gapless track as now.
- Strings: add `radius_value` ("%1$d m") in both languages; remove `radius_little`, `radius_medium`, `radius_lot`.
- Release notes: update the "Mist cleared setting" lines in `releases.md`.

## Left to the builder
Spring parameters, exact padding, and whether the circle animates the first time the card appears (my call: no, start at the saved value).
