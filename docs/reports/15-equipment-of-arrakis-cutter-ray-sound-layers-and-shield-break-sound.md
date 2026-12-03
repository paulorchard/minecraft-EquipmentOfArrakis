# Report — Prompt 15 Cutter Ray sound layers and shield break sound

**Status:** done. The sound itself is for the owner to judge; the second-player check is not done. Version 0.15.0, tag `equipment-15`.

## What was built

### The firing sound

- **Engine-free core:**
  - `core/CutterSounds` holds the layers, the pitch jitter and the owner's defaults.
  - `core/SoundSchedule` decides, on each tick of firing, which layers start and which loops stop:
    - `every` plays on ticks N, 2N, 3N…;
    - `chance` plays each tick with its probability;
    - `loop` plays again when the last play has ended;
    - `needs_block` layers are silent into the sky, and their loop stops there;
    - `stop()` ends the count and lists the loops to stop.
  - The pitch jitter is × (1 ± 0.05) for `every`, × (1 ± 0.1) for `chance`, and none for loops, as on the board.
- **Client** (`client/effects/CutterSoundsClient`):
  - It plays the layers on every client for every player whose beam that client draws (`BeamRender.firing`, the same rule as the beam and the particles).
  - Source PLAYERS, at the beam's end: the hit point, or the far end in the air.
  - One-shots are `SimpleSoundInstance`s placed where they start and left to finish.
  - Each loop play is a `LoopSound` (an `AbstractTickableSoundInstance`, not repeating itself). It follows the beam's end, and when it ends the next tick starts a new one with a fresh variant. When stopped, it fades out over 3 ticks.
  - When firing stops, the beam is hidden, the gear is hidden or the player dies: the loop fades, nothing new starts, and one-shots already playing finish.
  - An unknown event id is skipped and logged once.
  - F3 + T reloads the layers.
- **Tuning:** `sounds.layers`, `sounds.pitch_jitter_every` and `sounds.pitch_jitter_chance` in `cutter_ray/tuning.json`, in the `cutterraytune` pack, and in `docs/animating.md`.
- **Count:** `/arrakis_cutter debug true` shows the count of playing sounds on the debug line, and logs it once a second; nothing is logged otherwise.

### Pickaxe effects on the block

In `client/effects/CutterEffectsClient`, while the server's crack stage for the firing player is on the block the beam hits:

- **Hit sound:** the block's own `SoundType.getHitSound()` on every 4th tick of mining, at the block's centre, volume (v + 1) / 8, pitch p × 0.5, source BLOCKS. NeoForge's `IClientBlockExtensions.playHitSound` hook is asked first, as vanilla does.
- **Hit crumbs:** `ClientLevel.addBreakingBlockEffect(pos, face, hit)` each tick on the struck face, the call vanilla's `Minecraft.continueAttack` makes.
- **Cracks and break:** unchanged from 0.14.0. The server sends the crack stages and level event 2001 (break sound and crumbs) to the firing player directly, and to everyone else once.

### Squares removed

- Removed:
  - the white impact square, the impact glow and the heat glow: geometry, `BeamGeometry.impact` and `ring`, and the heat-glow colour rules;
  - the tuning keys and their defaults, the pack copy's keys, the docs rows, and the five tests that covered only them.
- An old `tuning.json` with `impact` or `effects.heat_glow` loads; those keys are ignored with one log line.
- Kept: the beam, ending at the hit point; the sparks, drips, trail and burst; the cracks; the debug cubes.

### Shield break sound

- `server/ShieldSounds.SHATTER` is now `SoundEvents.RESPAWN_ANCHOR_DEPLETE.value()`, volume 1.0, pitch 1.0.
- It is still played by the server at the player, source PLAYERS, so others hear it.
- Nothing else in the shield sounds changed.

## Confirmed

- **Read from the 26.1.2 sources:**
  - `MultiPlayerGameMode.continueDestroyBlock`: hit sound when `destroyTicks % 4 == 0`, the numbers above, the hook first.
  - `ClientLevel.addBreakingBlockEffect(BlockPos, Direction, HitResult)`: hit crumbs.
  - `SoundEvents.RESPAWN_ANCHOR_DEPLETE` is a `Holder.Reference<SoundEvent>`.
  - `com.mojang.blaze3d.audio.Library`: the static pool is the device's source count minus the streaming ones, clamped 8..255. A full pool logs "Maximum sound pool size N reached" and the new sound does not start. `SoundEngine` caps volume at 1 and pitch at 0.5–2.
- **Vanilla `sounds.json`:** none of the six events streams (the streaming pool has only 8 channels). `block.conduit.ambient` has an attenuation distance of 8 blocks.
- **The dedicated server** started and stopped once, with no errors and no client classes.
- **One dev-client run** (shaders off; OpenAL Soft on a real device):
  - Tuning loaded with "6 sound layers"; there were no unknown events and no "Maximum sound pool size" warning.
  - **Sounds playing for one ray, steady cut of stone:** 8 at 0.7 s, 12 at 1.7 s, 13–15 from 2.5 to 5.5 s, 15–17 from 5.5 s on.
  - **After release:** the loop fades. 16–17 still playing at 0 s (one-shots finishing), 3 at 1 s, 2 at 2 s, 1 at 4 s.
  - **Into the sky:** 9–10 playing (the roar and the hum only); on release, no loop to fade ("0 loop(s) fading").
- **Stills** (`run/screenshots/f16-*.png`):
  - **Stone, sand, oak planks and dirt:** no square on the face; the sparks, drips, vanilla cracks and hit crumbs show.
  - Sand, dirt and stone broke as normal and the drops were picked up. Oak planks showed only crack 0 when the still was taken (slowed four times), and its break was not checked.
- The cracks still reach the firing player: the debug line showed "crack 4" mid-cut of stone. The break crumbs and sound are the 0.14.0 path, unchanged.
- Unit tests: 118 pass, 7 of them new in `SoundScheduleTest`.

## Inferred

- **Channels with several players:**
  - About 17 ray sounds per firing player, plus about 2 block hit sounds.
  - With three players firing near each other, a client has about 57 playing. The usual OpenAL Soft device has 255 sources, so 247 static. The actual pool size is not logged, so this is not read from the run.
  - It should not run out. If a device reported few sources (the fallback is 30 when the device gives none), the fire ambient's copies would be what fills it; see Suggested next steps.
- **Remote players:** a remote player's ray is heard from their beam's end on every other client, by the same rule as their beam. Not tested with a second client.
- **The sound itself** has not been judged; I could not hear the run.

## Answers to the prompt's questions

- **Where the layers are played from:**
  - On the client: `client/effects/CutterSoundsClient`, every client, every drawn beam.
  - One-shots are `SimpleSoundInstance`s at the beam's end, source PLAYERS.
  - The loop is `CutterSoundsClient.LoopSound`, an `AbstractTickableSoundInstance` with `looping = false`. It follows the beam's end, and when it ends a new one starts on the next tick, so each round is a fresh variant. It stops with a 3-tick fade.
- **Instances at once:**
  - 15–17 for one player in a steady cut (measured), and 9–10 into the sky.
  - Plus the block's hit sound every 4 ticks, which is not counted above.
  - No running out was seen, and none is expected with several players (Inferred).
- **`RESPAWN_ANCHOR_DEPLETE`:** a `Holder.Reference<SoundEvent>` in 26.1.2. It is played with `.value()` through `level.playSound(null, x, y, z, event, SoundSource.PLAYERS, 1.0F, 1.0F)` on the server at the player.
- **Pickaxe effects for everyone, without doubles:**
  - Every client makes the hit sounds and hit crumbs for every firing player whose beam it draws, while that player's crack stage is on the block.
  - The cracks come from the server: to the firing player directly, and to the others from `destroyBlockProgress`, which leaves the firing player out.
  - The break sound and crumbs come as level event 2001: to the firing player directly, and to the others from vanilla's broadcast, which leaves the breaker out.
  - The Cutter Ray never mines locally: its left click is cancelled. So nobody gets doubles and nobody is missing any.
- **Changes to the owner's numbers:** none. All six layers and both jitters are as exported, and all are within the game's caps (volume ≤ 1, pitch 0.5–2 even after jitter).

## Numbers

| Layer | Volume | Pitch | Mode | Value | Needs block |
|---|---|---|---|---|---|
| block.fire.ambient | 0.3 | 1.55 | every | 3 | no |
| block.fire.extinguish | 0.1 | 0.65 | chance | 0.01 | yes |
| item.firecharge.use | 0.1 | 0.75 | chance | 0.01 | yes |
| block.campfire.crackle | 0.1 | 1.0 | loop | — | yes |
| block.pointed_dripstone.drip_lava | 0.4 | 1.0 | chance | 0.09 | yes |
| block.conduit.ambient | 0.1 | 1.0 | every | 25 | no |

- Jitter 0.05 (every) and 0.1 (chance).
- Loop fade 3 ticks.
- Block hit sound every 4 ticks of mining.
- Measured: 15–17 ray sounds at once for one player.

## Surprises, problems, deviations

- **Tail after release.** The owner's test expects "nothing keeps playing for more than a second or two". The conduit hum's one-shots last 4.55 s and, as the prompt says, are left to finish. In the run, 1 sound was still playing 4 s after release, and 3 at 1 s. That is the hum at volume 0.1, with an attenuation distance of 8 blocks. I did not change the mix. If the tail is heard, a choice is needed: let the "every" layers stop at release, perhaps with the same 3-tick fade, or keep the tail.
- The first fire ambient starts on tick 3 and the first hum on tick 25 (1.25 s), as "ticks N, 2N…" says. So the hum comes in a little after the roar.
- **The hit point looks bare without the squares.** The beam's thin white core ends on the face, and only the sparks, drips and cracks mark it; the face itself no longer glows. Nothing was added back.
- **Curios:** the prompt said to put Curios in `run/mods` again, but the build already puts it on the dev run's classpath, and a second copy would load twice. Only PAL was copied in for the run, then removed.
- **Pickaxe hit sounds and crumbs start once the server's first crack stage reaches the client** (about one tick in), as they key off the server's mining.

## How the owner can see it

1. Start ArrakisTest01. Its mods folder has 0.15.0 only, and the `cutterraytune` pack has the new `sounds` object, with no `impact` or `heat_glow`.
2. Fire at stone, sand, dirt and wood, then into the sky. Release and listen for the tail.
3. Break the shield to hear the respawn anchor deplete.
4. Change a layer's `volume` or `needs_block` in the pack and press F3 + T.
5. `/arrakis_cutter debug true` shows the crack stage, live particles and playing sounds.

## Suggested next steps (IDEA's view)

- Decide on the release tail: an optional per-layer `stop_on_release` (fade the layer's one-shots at release) would keep the mix and shorten the tail.
- If many players fire together on low-source devices, cap the fire ambient's overlapping copies per player (e.g. 8), as an opt-in key.
- A soft glow at the hit point (a particle, not a square) if the bare end bothers the owner.

## Owner observations (human)
