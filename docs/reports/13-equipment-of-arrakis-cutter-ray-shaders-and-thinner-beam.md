# Report — Prompt 13 Cutter Ray shaders and thinner beam

**Status:** 0.13.0 (renumbered from 0.14.0 to match the prompt) is built, the 98 unit tests pass, and it is deployed to ArrakisTest01 for the owner to test by hand. The
shader fix comes from the owner's log and has **not** been seen in game: the one dev-client launch crashed before any
stills were taken.

## What was built

- `core/BeamPath`: an engine-free rule for the render path. With a shader pack in use it picks the beacon-beam types;
  without one, the debug quads as before. Candidates kept for testing: DEBUG, BEACON, LIGHTNING, EYES.
- `client/BeamTypes`: the render types for each path.
  - Core and white square: `beaconBeam(white, false)`, which is opaque.
  - Glow and ring: `beaconBeam(white, true)`, which is translucent.
  - The texture is the mod's existing plain white texture, so the vertex colour shows unchanged.
- `client/BeamRender.quads`: every vertex now gets colour, UV, overlay, full-bright light and a normal; formats that
  lack one of these ignore it.
  - With the culling types, each face is written both ways round.
  - The shadow pass is still skipped, as before.
- Beam thickness:
  - `beam.thickness_px` is 0.3 and `glow.thickness_px` is 0.9, in the code, in `tuning.json` and in the instance's
    `cutterraytune` pack.
  - The impact squares are unchanged.
- Version 0.13.0, renumbered from 0.14.0 so the version matches the prompt number; it replaces the earlier 0.13.0 build of Prompt 12. `docs/animating.md` has the new defaults and a note on shader packs.

## Confirmed

- From the owner's `logs/latest.log` (the Prompt 12 build of 0.13.0, Solas switched on at 14:33:25), Iris logged this while the ray fired:
  `Missing program minecraft:pipeline/debug_quads in override list. This is likely an Iris bug!!!`. The beam, the glow
  and the impact squares all used vanilla's debug quads, which have no Iris program, so with shaders on they were not
  drawn.
- The same log shows no error for the device itself while Solas was switched on and off.
- The build is green, with 98 tests, 0 failures and 0 errors. The new tests:
  - `aShaderPackGetsATypeItHasAProgramFor` checks the path choice;
  - `aFractionOfAPixelIsAThinBox` checks that a 0.3 px core is a box 0.15/16 block from its axis.
- The deployed jar contains no test harness. The instance's mods folder holds only this Equipment jar; the older one was
  removed and no file was locked.

## Inferred

- Iris has a BEACON_BEAM program, so beacon-beam types should draw under shader packs. Not seen yet.
- With shaders off, nothing changes from the Prompt 12 build apart from the thickness: the beam takes the same debug-quads path.

## Answers to the prompt's questions

- **What failed per case?** Not observed case by case. The dev run crashed before any stills. From the owner's log, every
  case that fires lost the beam and the impact squares under Solas, and the device was not affected.
- **What caused each failure?** The debug-quads pipeline has no Iris program.
- **Which render types, and why?** The beacon beam: opaque for the core, translucent for the glow. Iris maps it to a
  program of its own, and the type is unlit, full bright and coloured by its vertices. Lightning and eyes are kept as
  candidates in `BeamPath`, untested.
- **One path or two?** Two, decided per frame. With a shader pack: beacon beam. Without one: debug quads.
- **Does the 0.3 px core draw steadily?** The geometry is correct (unit test). Flicker near the device and at 5 blocks,
  shaders on or off, has not been observed; the owner's test will show it.
- **Which packs?** None was seen in game. Solas and Complementary were loaded in the dev run, but it crashed first.

## Numbers

- Core 0.3 px = 0.01875 block. Glow 0.9 px = 0.05625 block.
- Tests: 98 pass.

## Surprises, problems, deviations

- The single dev-client launch (Iris 1.11.4, Sodium 0.9.2, PAL, Solas) crashed on the first frame after the PAL pose
  started:
  - Error: `IllegalStateException: Missing sampler Sampler1` in `GlCommandEncoder.trySetup`, from `LevelRenderer`'s
    endBatch after the solid features.
  - The beam had not drawn yet.
  - Crash report: `run/crash-reports/crash-2026-12-02_14.59.34-client.txt` (kept).
  - The owner's instance does not crash with the same mods plus others, so the cause is likely in the dev setup. Its
    cause is unknown; one suspect is the shield shimmer's pipeline, which Iris matched to TEXTURED_COLOR.
  - The prompt allowed one launch, so no second launch was made.
- Deviation: the stills and the pack comparison were not done. The owner asked to deploy for manual testing instead.
- First manual test (owner, 22:49): the owner reports the beam does not show with shaders on. In that session's log,
  Solas was on when the world loaded (22:49:28) and was switched off at 22:49:30; all firing came after that, with
  shaders off, and Iris logged no missing program. The beam with shaders on is therefore still unexplained. The build
  now logs `CutterRay beam drawn with the ... render types (shader pack in use: ...)` each time the path changes, so the
  next test log shows which path drew.
- Second manual test (owner, 23:19): the log shows `CutterRay beam drawn with the BEACON render types (shader pack in
  use: true)`, so with Solas the beam path runs. The owner saw the held device sit lower with shaders on (screenshots
  `2026-12-02_23.23.06` and `23.23.09`); the world view is the same in both. Iris draws the first-person hand pass
  itself (`pathways/HandRenderer`: the same 70° hud FOV, but the view bob put into the projection and a fresh pose
  stack) instead of vanilla's; why that lowers the PAL-drawn device is not yet found.
- Owner request: with Movement of Arrakis, a climb or vault hid the ray but left the pose's arms, so two pairs of arms
  showed. The hold now counts a climb (Movement's public `api.Climbing.isClimbing`, by reflection, optional) as a reason
  the gear is off: the pose and the beam stop for the climb and come back after it.

## How the owner can see it

1. Start ArrakisTest01; it now has this 0.13.0.
2. Turn on Solas and fire at stone about 3 blocks away, then at the sky, then in F5 back and front.
3. Check the log for `Missing program`. Then turn shaders off and repeat.
4. To compare render types, `beam.thickness_px` and `glow.thickness_px` can be raised in the `cutterraytune` pack
   (F3+T reloads it).

## Suggested next steps (IDEA's view)

- If the beacon beam looks wrong under a pack, try lightning or eyes; it is a one-line change in `BeamPath.SHADERS`.
- If Iris logs a missing program for anything of this mod, `IrisApi.assignPipeline` can map the pipeline to a program.
- Find the `Sampler1` crash in the dev setup if it ever shows up in a real instance.

## Owner observations (human)
