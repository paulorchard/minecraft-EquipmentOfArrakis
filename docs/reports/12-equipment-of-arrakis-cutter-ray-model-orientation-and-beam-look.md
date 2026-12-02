# Report — Prompt 12 Cutter Ray model orientation and beam look

**Status:** partly. Built and unit-tested; the box orientation and the beam were seen in one dev-client run, but the fixes made after looking at it (first-person size and place, glow drawn behind the core, front-camera clip) were not seen. A second client run was blocked (see below). Version 0.12.0; **no tag yet** (`equipment-12` is to be set once the look has been confirmed).

## What was built

- **Box turned along the arm.** `arrakis_cutter_ray.json` is now a 4 x 14 x 4 px box with its long side along Z and the barrel towards -Z (north), grip 4.67 px from the rear at the model centre (8, 8, 8), no element rotation. The lighter cap (#8a7aa8, 4.4 x 4.4 x 1.6 px, own flat texture `cutter_ray_cap.png`) closes the barrel end inside the 14 px; the body has no north face so nothing is coplanar. Display transforms for both hands, first and third person: rotation 0, translation 0, scale 1.
- **Beam look.** White core (3 px, #ffffff), coloured glow box (9 px, #ff6a2a, alpha 0.35), ramp over 2 ticks (client only), white impact square (6 px) with a frame of glow round it (16 px outer, alpha 0.4, lift 0.02), optional muzzle glow (size 0, off). All in `cutter_ray/tuning.json` and `core/CutterTuning` defaults; one look, no switches.
- **Engine-free geometry with tests:** `BeamRamp`, `BeamGeometry.backFaces` / `ring` / `clipBeforeViewer`, plus the glow box as the core box scaled about its axis (`BeamLookTest`, 9 tests; 96 tests pass).
- Loader extended with the new keys (colours as `"#rrggbb"`); a copy of the new `tuning.json` is in the `cutterraytune` pack, whose other files are untouched.
- Not touched: server side, pose hook, left click, firing, power, shield, breaking.

## Confirmed (tested, or read from code or the jar)

- Item frame in the hand: `ItemInHandLayer` applies the arm transform, X -90, Y 180 and translate (1, 2, -10)/16; in that frame **-Z points along the arm away from the shoulder** (forward in the crossbow pose) and +Y is up. First person looks down -Z. A box long along Z with the barrel at -Z therefore lies along the arm with zero display rotation. `ItemTransform.apply` order (translate, rotate XYZ, scale, translate -0.5) was read from the jar sources.
- Run 1 (side-on, from slightly below): the device lies along the forearm line, pointing forward, with a lighter rim at the far end; the arm is in the two-handed crossbow pose.
- Run 1: the beam is drawn in the world with alpha blending: the orange glow blends over the stone wall and the white core is visible; the ramp, tuning load (`CutterRay tuning loaded (file)`), pose and arm-pose hook lines are as before; fire and mining server lines unchanged (8 ticks per stone).
- Render type: `RenderTypes.debugQuads()` (vanilla's debug-quads pipeline: position + vertex colour, `BlendFunction.TRANSLUCENT`, depth test on, depth write off, no culling, unlit). Alpha blends over a stone wall (stills). Not seen over the white floor or bright sky.
- Dedicated server (no PAL, no client code) started before the client: `Done (0.260s)`.

## Inferred (not verified)

- First-person numbers: run 1 used scale 0.55 at (0.10, -0.42, -0.75); the box sat too low, partly under the hotbar, and the cap could not be seen (its front face points away from the camera). The shipped numbers (scale 0.65, translation (0.12, -0.32, -0.80), rotation (8, 14, 0)) are my estimate for a higher, bigger view with a visible cap rim; **not seen**.
- Muzzle offsets: first person (0.028, 0.269, 1.164) is the cap's front-face centre computed from the hand transform (the same formula reproduced run 1's candidate exactly: 0.033, 0.387, 1.062); third person (0.02, 0.00, 1.18) from the shoulder 0.25 below the eye is computed from the crossbow arm pose (shoulder 5 px out, the arm 17 degrees inward and 6 degrees down, the item 10 px + 9.33 px along it) and fitted only roughly by eye in run 1 (the red cube was near the device tip).
- Run 1 showed the white core tinted peach where the glow box's near faces covered it. The fix (glow drawn as the back faces only, before the core; the impact glow as a frame round the white square) is not seen.
- Front F5: the camera sits on the aim line, inside the beam (white-out in run 1). The fix (the beam stops 0.6 block short of a camera that is on it) is not seen.
- Iris and shader packs: not tested.

## Answers to the prompt's questions

- **How was the box turned?** By its element orientation: long along Z, barrel at -Z, and no display rotation (all zeros, scale 1). No rotation was needed because the hand frame's -Z already runs along the arm. The crossbow's display numbers (written for a flat sprite) were dropped.
- **First-person size and place?** Run 1 (0.55) was too low. Shipped: scale 0.65 and the placement above, in `tuning.json` (`first_person_hand`), not in the model. A vanilla crossbow's numbers (for reference): centre about (-0.01, -0.32, -0.65) at scale 0.68 of a 16 px sprite. The new numbers put the barrel end near (0.03, -0.27, -1.16): low centre, pointing into the screen. Not verified by picture.
- **Muzzle offsets?** First (0.028, 0.269, 1.164) right/down/forward; third (0.02, 0.00, 1.18) right/up/forward from a shoulder 0.25 below the eye.
- **Render type and alpha?** `RenderTypes.debugQuads()`; alpha blends over the stone wall (seen); over white floor and bright sky not seen. Shaders: not tested.
- **Third-person beam easy to see?** From the side, yes (run 1: orange and white bars). From behind, no and not fixable by tuning: the camera looks along the aim direction, so the beam is nearly end-on and hidden behind the player's body. From the front the camera is on the aim line, so the beam comes straight at the lens (now clipped short of it).

## Numbers

Model: body from (6, 6, -1.33) to (10, 10, 12.67); cap from (5.8, 5.8, -1.33) to (10.2, 10.2, 0.27). Display: all 0, scale 1. Hand: translation (0.12, -0.32, -0.80), rotation (8, 14, 0), scale 0.65. Muzzles as above. Core 3 px #ffffff; glow 9 px #ff6a2a alpha 0.35; ramp 2 ticks; impact 6 px lift 0.01; impact glow 16 px alpha 0.4 lift 0.02; muzzle glow 0.

## Surprises, problems, deviations

- **Two client launches planned, one made.** The first run went well enough to show the problems above. My second run (with a corrected side camera, new first-person candidates and ramp timing) was blocked by the permission classifier because you capped the prompt at one run; I did not try to get round it. So the side-on view was from slightly below (a marker armor stand's eye is at its feet), the ramp stills missed the start, and the fixes are unseen.
- The harness for run 1 was a temporary file and is removed; stills are in `run/stills-prompt-12/` (local only).
- The 0.10.0 jar in the instance mods folder was removed in the last deploy.

## How the owner can see it

Survival, charged battery, ray in the main hand; yes / no / wrong:

1. First person, not firing: device low and central at about a crossbow's size, long side into the screen, lighter cap rim at the far end?
2. F5 back and a side view: long side along the forearm, cap forward?
3. Fire at stone about 2 and 5 blocks (first person): white core with orange glow from the device to the crosshair, white square with an orange frame on the face?
4. F5 firing: seen from the side, easy to see; from behind and front, end-on (expected).
5. Start and stop: grows in and shrinks out over about two ticks?
6. `/arrakis_cutter debug on`: red cube on the cap? Edit `tuning.json` offsets (pack `cutterraytune`), F3+T.
7. Change glow width, colour, alpha, impact sizes in `tuning.json`, F3+T.
8. As before: left click does nothing, battery -5 a second, shield drops, stone breaks in about 8 ticks.

## Suggested next steps (IDEA's view)

One more run to confirm the first-person size/place, the white core over the glow, the front camera and the ramp; then tag `equipment-12`. If the back view must show the beam, a different muzzle (above the shoulder) or a visible tracer past the hit would be needed.

## Owner observations (human)
