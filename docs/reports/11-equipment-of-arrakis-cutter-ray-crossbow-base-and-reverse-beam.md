# Report — Prompt 11 Cutter Ray crossbow base and reverse beam

**Status:** done as a probe, with gaps in what was seen (third-person beam and debug cubes not clearly visible in the stills). Version 0.11.0, tag `equipment-11`.

## What was built

- **Pose from the vanilla crossbow.** `client/CutterHold` registers an `IClientItemExtensions` for the ray: `getArmPose` returns `CROSSBOW_HOLD` for the main hand in every view (null when gear is hidden, dead, spectator), and `applyForgeHandTransform` applies the charged crossbow's first-person transform from the tuning file. The model's display block is the crossbow's numbers, copied.
- **World-space beam.** `client/BeamRender` draws, on `SubmitCustomGeometryEvent`, a 3 px white cuboid from a muzzle point to the exact `Level.clip` hit (5 blocks, fluids ignored), and a 6 px white square on the hit face lifted 0.01. Every client, every player using the ray; the local player only with a charged worn battery. `RenderTypes.debugQuads()` (unlit, no cull, vertex colour).
- **Debug view.** `/arrakis_cutter debug on|off` (client command, permission level gamemasters): red cube at the muzzle, yellow cube at the hit, one line of text in the overlay.
- **Tuning.** `cutter_ray/tuning.json`, read by `CutterTuningLoader` on every resource reload; defaults in `core/CutterTuning`. Added to the `cutterraytune` pack.
- **Engine-free geometry** `core/BeamGeometry` (+ `BeamGeometryTest`, 8 tests; 87 tests in all pass).
- **PAL switch** `pal_pose` (default false). `CutterPose` only plays when it is on. Punchy's step-aside and the pose start/stop logging moved to `CutterHold`, which needs no PAL.
- Removed: `client/item/CutterBeam` and the beam model, item definition and texture. Server side untouched.

## Confirmed (tested, or read from code or the jar)

- `AvatarRenderer.getArmPose` consults `IClientItemExtensions.getArmPose` first, so the Neo hook reaches the third-person pose; logged: `CutterRay arm-pose hook asked for the local player (MAIN_HAND)`.
- Vanilla for a charged crossbow in the main hand (read from `ItemInHandRenderer`): arm offset `translate(±0.56, -0.52 - 0.6*inverseArmHeight, -0.72)`, then `translate(±-0.641864, 0, 0)` and `YP rotate ±10°`. Combined: x = −0.081864 (mirrored for the left hand), y = −0.52, z = −0.72, 10° about y. These are the starting values.
- `CROSSBOW_HOLD` is two-handed; the other arm follows head pitch.
- Dedicated server (no PAL, no client code) starts: `Done (0.316s)`.
- Dev client (854×480, daylight, white-concrete floor, stone walls): tuning loaded from file, pose started, fire/mining server lines as before (8 ticks per stone, battery falling), no errors.
- First person: the device sits low and central, and the beam runs from its right end to the white impact square exactly on the crosshair, at ~2.5 blocks and ~4.5 blocks (stills 2, 3), and 5 blocks out into the sky with no square (still 4).
- Third person: both arms are held forward in the crossbow pose (stills 5, 6).

## Inferred (not verified)

- The third-person beam is probably drawn but hidden: from behind the camera sees it almost along its length, behind the head; over the white floor (still 6) it is white on white. Not seen as a white line in any F5 still.
- The debug cubes were 0.04 block, too small to find in the stills; raised to 0.08 after the run (unseen).
- The front F5 still (7) is the camera clipped into the stone wall: a harness fault. Still 8 is the front view looking down, device visible, beam not distinguishable from the floor.
- Iris/shaders: not checked. The geometry uses vanilla's debug-quads pipeline, which a shader pack may draw with its own program.

## Answers to the prompt's questions

- **Does `getArmPose` reach the third-person pose?** Yes (code and log).
- **What does `ItemInHandRenderer` do for a charged crossbow, and how close is the recreation?** See Confirmed. The recreation applies the same numbers but no swing and no `attack` branch; the still shows the device low and central, but I did not put a vanilla crossbow beside it.
- **Did the model inherit the crossbow's display block?** No: its parent is `item/generated`, which would bring flat item generation; the four first/third-person display entries were copied into `arrakis_cutter_ray.json` (the crossbow's `[-90,0,-60] [2,0.1,-3] 0.9` and `[-90,0,-55] [1.13,3.2,1.13] 0.68`, mirrored for left). In the first-person still the box is a large dark slab at the bottom centre, bigger than a crossbow would be.
- **Muzzle offsets:** first person (right, down, forward) 0.20, 0.22, 0.55; third person (right, up, forward) 0.30, 0.00, 0.85 from a shoulder 0.30 below the eye; pitch rule: the up and forward parts rotate about the shoulder by the look pitch (`up' = up·cos − fwd·sin`, `fwd' = up·sin + fwd·cos`). First person: the beam appears to leave the right end of the device's top face, not its far end. Third person: the beam start is close to the device's tip in the stills but it is not verified. **The exact route** (muzzle from the held item's transform at render time) needs the item's render transform captured in the item-in-hand renderer or the player model's hand part; I would estimate a mixin or a render-state hook plus per-view handling, noticeably harder than offsets.
- **Where in the frame is the beam drawn?** In the level's custom geometry stage, before the hand layer, so in first person the hand and the device draw over it. In the stills the beam starts behind the device's top edge.
- **Iris:** not checked.
- **Offhand:** vanilla draws the offhand in first person unless a charged crossbow is held; here both hands are rendered (empty offhand shows nothing). In third person the two-handed pose forces the offhand pose to EMPTY (or ITEM if something is held). Not changed. Punchy and other animation mods: nothing was seen to fight the pose; Punchy was absent in the run.

## Numbers

First-person hand: translation (−0.081864, −0.52, −0.72), rotation (0, 10, 0), scale 1. First muzzle (0.20, 0.22, 0.55). Third muzzle (0.30, 0.00, 0.85), shoulder drop 0.30. Beam 3 px, impact 6 px, lift 0.01. Range 5. Run: ~100 battery → 79 after the whole sequence.

## Surprises, problems, deviations

- The first client launch did not reach the game: the mod requires PAL on the client (`mandatory`), and the PAL jar had to be put in `run/mods`. So two client launches, against the cap of one; the first never loaded.
- The test world was a light floor with stone walls; breaking changes the scene within 8 ticks, so shots were taken at ~4 ticks.
- The old 0.10.0 jar could not be removed from the instance mods folder (in use: "Device or resource busy"). Both 0.10.0 and 0.11.0 are there; delete the 0.10.0 one before starting.
- The first-person box looks too big and high; the display scale/translation in the model are the numbers to adjust.

## How the owner can see it

Survival, a charged battery worn, ray in the main hand. Answer yes/no/wrong:

1. Held, not firing: first-person device low and central? F5: both arms forward?
2. Look level, +30, −30: arms follow?
3. Hold right click at stone ~2 and ~5 blocks: beam from the muzzle to the crosshair point, white square on the face?
4. Sky: beam ends 5 blocks out, no square?
5. F5 back and front firing at a block: beam from the device's front end to the face?
6. `/arrakis_cutter debug on`: red cube at the muzzle, yellow at the hit, text line? Change `tuning.json` offsets, F3+T.
7. Left click does nothing; battery falls 5 a second; shield drops; stone breaks in ~8 ticks.
8. `pal_pose` true/false in tuning.json, F3+T.
9. Worm death view: gear, pose and beam hidden.

Log lines: `CutterRay tuning loaded (file|defaults)`, `CutterRay arm-pose hook asked for the local player`, `CutterRay pose started/stopped`, and the prompt-10 fire lines.

## Suggested next steps (IDEA's view)

Adjust the first-person display scale of the box; fix the third-person muzzle after looking at it from the side (a side-on F5 mod would help); consider the exact muzzle route if offsets prove fragile; check Iris.

## Owner observations (human)
