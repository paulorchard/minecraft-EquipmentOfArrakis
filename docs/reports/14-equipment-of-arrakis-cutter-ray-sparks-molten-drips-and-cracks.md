# Report — Prompt 14 Cutter Ray sparks, molten drips and cracks

**Status:** done. Shaders and the multiplayer checks are for the owner. Version 0.14.0, tag `equipment-14`.

## What was built

- **Particle types.**
  - `islandcraft_equipmentofarrakis:cutter_spark` and `:cutter_molten`, registered in `EquipmentParticles` (common, types only).
  - Client providers in `client/effects/CutterEffectsClient`.
  - The particle files name vanilla's own texture `minecraft:spark_3` (white, so it takes the tint). Nothing is copied, so resource packs still apply.
- **Sparks** (`client/effects/SparkParticle`):
  - per tick at the hit point, lifted 0.03 block off the face;
  - uniform in a 42° cone round the face normal, at speed × (1 ± 0.5), plus 0.15 × speed upward;
  - life 0.2 s × (0.7..1.3), drag 0.8 per second, gravity 12;
  - one bounce off the ground: vertical speed × 0.35, sideways × 0.6;
  - colour over life through the five colours; opaque until the last 15 %.
- **Molten blobs** (`client/effects/MoltenParticle`), three kinds:
  - **Drips:** 9 per second, the fraction carried over, within ±1.5 px of the hit point. They hang 0.35 s × (0.6..1.4), slide down the face at 0.5 × (1 + min(age, 2)) with a slight wobble, and fall at the face's lower edge or loose at 0.3 per second. Falling, they drift out at 0.08–0.3 and drop at 9.8.
  - **Trail dots:** every 0.025 s of sliding; 0.6 × the drip's size; they start at the drip's temperature, cool 1.4 × faster, and are gone below 0.15.
  - **Burst bits:** flung out when the block breaks.
  - All of them cool through the six colours (stops 1, 0.8, 0.6, 0.38, 0.2, 0) and fade out over the last 0.12 below 0. Above 0.35 they carry a soft glow.
  - A falling blob that touches anything is removed at once, so nothing lands or pools.
- **Face rule:** on a side face drips slide; on a top face (the floor) they cool and fade where they are; on a bottom face (a ceiling) they fall at once. Drips still on a face fall when its block is gone.
- **Burst:** 22 sparks in an 85° cone at 1.2 × speed, and 10 molten bits flung across the face at 0.5–2, plus 0.8 up and 0.5–1.8 out.
- **Heat glow** in `BeamRender`. It replaces the fixed impact glow and uses the same lift, opacity and render path (beacon types with a shader pack, debug quads without):
  - width from 10 to 26 px with the break progress;
  - colour from `#ff6a2a` to `#ff2a10`;
  - a hot `#fff0c0` centre at 0.35 of the width, at 1.6 × the opacity.
  - It is drawn as frames round the white square, which is unchanged.
- **Cracks, break sound and crumbs for the firing player** (`server/CutterRayServer`). See the answers below.
- **Tuning:**
  - an `effects` object in `cutter_ray/tuning.json` (the defaults are the owner's numbers), the record `core/CutterEffects`, and the same object in the instance's `cutterraytune` pack;
  - one log line on load, e.g. `CutterRay effects tuning loaded (file): sparks 3.0/tick, drips 9.0/s cool 1.1 s, heat glow 10.0..26.0 px`;
  - documented in `docs/animating.md`. `impact.glow_px` is now unused; `impact.glow_alpha` and `impact.glow_lift` drive the heat glow.
- **Engine-free core with tests** (`core/MoltenColours`, `EffectMotion`, `DripMotion`, `SpawnCounter`; `EffectsTest`, 17 tests): the colour ramps over life and temperature, the spark alpha, the cone sampling, spark speed, bounce, molten-bit directions, the drip scatter, the face rule, the hang/slide/fall states, the trail dots, cooling and fade, the spawn counter, and the heat-glow ramp.
- **Test-only slowdown:** the system property `arrakis.cutter.slowdown` (default 1) divides the break speed. The dev harness set it in the integrated server's JVM to 6 and 40 for some stills. Players never set it.
- Version 0.14.0, and the mod description mentions the sparks and drips.

## Confirmed

- **Read from the 26.1.2 sources:**
  - `ServerLevel.destroyBlockProgress(id, pos, stage)` sends `ClientboundBlockDestructionPacket` to every player within 32 blocks whose entity id is not `id`.
  - `Block.playerWillDestroy`, which `ServerPlayerGameMode.destroyBlock` calls, sends level event 2001 through `levelEvent(player, …)`, and `ServerLevel.levelEvent` broadcasts it to everyone except that player.
  - So, as the owner suspected, the firing player saw neither the cracks nor the break crumbs, and heard no break sound.
- **The dedicated server** started once, with no client classes loaded ("Done", no errors). My `stop` on stdin came before the world was ready and threw a vanilla null error; the server then exited.
- **One dev-client run** (shaders off, 854 × 480, PAL in `run/mods`), with no errors. The stills are in `run/screenshots/f15-*.png`:
  - **First person at stone 3 blocks away (`fp-stone3-early`, `-mid`, `-late`):** vanilla cracks on the block as the firing player sees them; sparks; drips running down from the hit point in orange streaks; the heat glow growing and reddening.
  - **Night (`fp-stone3-night`):** the sparks, drips and glow are all full bright against the dark stone.
  - **F5 back (`back`):** sparks seen from behind; the beam unchanged.
  - **F5 front (`front`):** taken.
  - **The break (`break-t01`…`t14`):** stone broke three times in that sequence, in 8 ticks each. `t09` and `t10` show the burst's glowing molten bits with their halos, the stone crumbs (level event 2001, now sent to the firing player), and the next block being cut.
  - **Floor (`floor`):** glow and cracks on the top face; drips stay at the hit point and fade.
  - **Ceiling (`ceiling`):** drips fall straight down at once.
- **Live particle counts in the run** (from the debug counter, before the trail fix below):
  - 31 after 12 ticks;
  - 200 (the cap) after 30 and 40 ticks of a stone cut slowed six times;
  - 112 and 158 at 3 s and 5 s of a cut slowed 40 times;
  - 0 a second and a half after the break.
- Unit tests: 115 pass.

## Inferred

- **Trail dots:** in the run they started at full heat instead of the drip's temperature, so they lived too long and filled the cap. After the run:
  - dots now start at the drip's temperature;
  - dots stop at 160, so that sparks, drips and the burst always have room.
  - Estimate for a steady cut of stone after this: about 9 drips a second × about 20 dots each × about 1 s of life ≈ 160 dots (held at 160), plus about 12 sparks and a few drips, so about 175. Not measured: there was one run only.
- **Shaders:** the particles use the vanilla translucent particle sheet (`SingleQuadParticle.Layer.TRANSLUCENT`, particle atlas), which Iris draws as it draws vanilla's particles. Not tested with Solas, as the prompt said.
- **A second player:**
  - cracks reach them once, from `destroyBlockProgress`, with the firing player's id;
  - their client makes the same effects from the beam it draws;
  - the heat glow reads that same crack entry.
  - Not tested with a second client.

## Answers to the prompt's questions

- **Particle types, textures, render type, streaks:**
  - Two particle types of our own, `cutter_spark` and `cutter_molten`, both using vanilla's `minecraft:spark_3` (white, round, takes the tint).
  - Render type: the vanilla particle sheet, translucent layer, at full brightness (`LightCoordsUtil.FULL_BRIGHT`), not the debug pipeline.
  - The particle system only draws square billboards, so a streak is a row of up to 10 small camera-facing squares, `width_px` wide, laid from the spark back along its velocity for `streak_s` of travel. That is about 6 squares for a default spark.
  - The emitter makes the particles itself, from the providers' sprite sets, so that each knows its player, face and block. `/particle` with either type makes one loose spark or bit.
- **Break progress and the break, on the client:**
  - **Progress:** the game's own crack stage. The client reads the crack entry the server sent for the firing player's entity id, through a read-only accessor mixin on `LevelRenderer.destroyingBlocks` (`mixin/LevelRendererAccess`). Progress is (stage + 1) / 10, eased between ticks. No new signal.
  - **The break:** seen on the client. When the block the beam was on in the last tick has turned to air, it bursts. No payload.
- **The jar and what changed:** see Confirmed for what vanilla does. The changes:
  - The server now also sends the firing player the crack packet directly, with their own id: each stage, and the clear (−1) when firing stops, the target changes, the block breaks or the player leaves.
  - The others still get it once from `destroyBlockProgress`, which leaves the firing player out.
  - After a successful break, the firing player is sent level event 2001 directly, so they hear vanilla's break sound and see its crumbs. Others already got it once. No other sound was touched.
- **Cap and count:** 200 live particles per player; trail dots stop at 160. Steady stone cut: see Confirmed (the cap was reached before the fix) and Inferred (about 175 after it).
- **Floor and ceiling:**
  - Floor: drips gather at the hit point on the top face, cool and fade there, and nothing slides; sparks fly up and out.
  - Ceiling: drips fall at once, straight down, and cool on the way; nothing runs along the ceiling.

## Numbers

- Defaults: as in the prompt (see `docs/animating.md`).
- Fixed values in the code:
  - lift off the face 0.03 block;
  - spark drag 0.8 per second;
  - bounce sideways 0.6;
  - burst cone 85° at 1.2 × speed;
  - halo 2.6 × the size, at up to 0.35 opacity;
  - trail dot cap 160 of 200;
  - heat glow eased 0.35 of the way per tick;
  - hot centre 1.6 × the glow's opacity.
- Run: stone broke in 8 ticks (45 when slowed six times, as designed). The beam, battery drain and shield are unchanged.

## Surprises, problems, deviations

- `heat_glow` "radius" is taken as the glow's full width. At 26 px that is wider than a block face (16 px), so near the break the glow spills onto the next blocks, and the block's selection outline shows as a line across it. If the previs meant a radius, the glow would be twice this size. The owner can set `at_break_px` lower.
- The glow is a flat square frame in two colours, not a soft radial gradient; the hot centre is mostly under the 6 px white square until late in the break.
- A falling blob is removed when it touches anything, rather than fading in the air before landing. Over a 1–2 block drop most are still glowing when they reach the floor.
- Curios was not copied into `run/mods`: the build already puts it on the dev run's classpath, and a second copy would load twice. PAL was copied in for the run and removed afterwards.
- `SpawnCounter`: 20 ticks of 9 × 0.05 summed to 8.999…, which lost a drip every second. Fixed with a tiny epsilon; there is a test for it.
- The trail-dot fix and the 160 sub-cap came after the run, so they were not seen in game.

## How the owner can see it

1. Start ArrakisTest01; its mods folder has 0.14.0 only, and the `cutterraytune` pack has the `effects` object.
2. Fire at stone about 3 blocks away, then at the floor and a ceiling, then in F5, at night, with Solas on and off.
3. Edit `effects.*` in the pack's `tuning.json`, then press F3 + T.
4. `/arrakis_cutter debug true` shows the heat percentage and the live particle count.

## Suggested next steps (IDEA's view)

- Make the heat glow a soft radial sprite (a white disc texture with alpha falloff) in place of the square frames, and keep it within the face.
- Let drips that reach the ground fade over a few ticks in place, instead of vanishing, if the owner prefers.
- Sounds, when chosen: the burst and the cut are the natural hooks (the emitter already knows both moments).

## Owner observations (human)
