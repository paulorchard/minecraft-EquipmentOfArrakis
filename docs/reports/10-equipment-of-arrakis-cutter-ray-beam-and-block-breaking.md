# Report — Prompt 10 Cutter Ray beam and block breaking

Status: partly. The server side (fire, power, shield drop, breaking) is done and was seen working; the pose numbers are shipped as given and PAL honours them; the beam was seen in first person only, and a fix for third person and other players (a render-state identity) was made after the run and is **not seen**. Version 0.10.0, tag `equipment-10`.

## What was built

1. **The tool.** `CutterRayItem` (`item/`): main hand only, a long right-click hold (`getUseDuration` 72000, no use animation), `use` starts it only with a worn battery holding at least 5, else a short action-bar reason (`Cutter Ray: no battery worn` / `battery N, it needs 5`, at most one per second). While used the player walks and sprints as normal (a `use_effects` component, speed 1.0; the default would slow to a fifth).
2. **Server rules** (`server/CutterRayServer`, which owns everything), every tick while the ray is used:
   - **Power:** `CutterPower` accumulates 0.25 a tick and takes a whole point every 4th tick (the battery stores whole numbers), through the shield's drain routine `ShieldRules.drain` (a new `quiet` overload: no log line per point), so the 1 s recharge delay restarts and the 10 per second recharge follows. Creative: no drain.
   - **Stop:** `CutterFire` ends the fire on release, put away, death, spectator, battery removed or empty (it then releases the use itself).
   - **Shield:** on start `rules.off(..., "cutter ray")` — the same route as taking it off by hand but not a "key"/"command" reason, so no sound; no break, no emptied battery, nothing pending. It does not return. H while firing (and the shield off) is refused: `Shield: not while the Cutter Ray is firing`.
   - **Breaking:** the block the player's **look ray** hits within 5 blocks (`player.pick`, fluids counted so water is a target that is refused), progress from vanilla's `BlockState.getDestroyProgress` with an iron pickaxe, `CutterMining` adds it per tick, resets on another target, nothing, or release; crack stages via `destroyBlockProgress`; the break through `ServerPlayerGameMode.destroyBlock` (break event, drops, `playerDestroy`). Not mined: air, liquids, bedrock (progress 0), blocks that need a tool the iron pickaxe is not (obsidian and up), anything in spawn protection (`isUnderSpawnProtection`), `mayInteract` refusals, adventure (`blockActionRestricted`). Adventure still drains.
   - **Iron pickaxe:** an iron pickaxe is put in the main hand for the length of each game call (`getDestroyProgress`, `destroyBlock`) and the real item put back in a `finally`. So the game's own speed, harvest check (`requiresCorrectToolForDrops` and the tool rules), break event and drops are the ones that run. Left click is still cancelled on both sides.
   - Log lines: `CutterRay fire started (battery N) [name]`, `CutterRay fire stopped (released | put away | dead | battery empty | battery removed | logout) [name]`, `CutterRay broke <block> at x y z in N ticks [name]` (server). Fire lines are server lines, so they work on a dedicated server too.
3. **Constants** in one place: `core/CutterRay` (range 5, 5 per second, minimum 5, beam 3 px, colour #ffffff, use ticks, message gap). The rules `CutterFire`, `CutterPower`, `CutterMining` are engine-free; 8 new tests (79 in all).
4. **The beam** (`client/item/CutterBeam`): one more layer of the Cutter Ray's own held item model. Its model `arrakis_cutter_beam` is a 3 px cuboid (white, `light_emission` 15, `shade` false, its own item definition) from the device's end face (17.33 px) 12 px long, stretched by a local transform to 5 blocks (80 px). It takes the device's own item transform, so it follows the pose by construction, in every view, with no pose maths. It is added while the holder is using the ray (and for the local player only with a battery that has charge); the held item is not resolved at all in the worm death view, so the beam goes with the gear. It is wrapped outside the shield shimmer (the baking-result listener runs last), so it is never shimmered; the shield is off while firing anyway. It is not shortened to the crosshair target (allowed, not done): always 5 blocks.
5. **The model.** The box is now 4 × 14 × 4 px with y from 3.33 to 17.33 so that vanilla's hand point (y 8) is 4.67 from the rear and 9.33 from the end. Orientation: long side along +Y, as in 0.9.0, which is straight forward at zero `right_item` rotation; I did not change display transforms. Colour and size unchanged.
6. **The pose.** Two files, `cutter_ray_hold.json` and `cutter_ray_hold_first_person.json`, with the owner's numbers exactly, in the keyframed form 0.9.0 used (two identical keys, 0 and 0.05; the same numbers as the owner's shorthand export). The local player in first person plays the `_first_person` one, everyone else, and the local player in F5 views, `cutter_ray_hold`; on a camera change the pose restarts with the other and blends in over 3 ticks (`HeldPose.restart`, tested). Log: `CutterRay pose switched to the first-person|third-person animation` (local only).
7. **Follows the look angle.** In the blend modifier (outermost, after the animation and the mirror) the arms `right_arm` and `left_arm` are turned about the shoulder line by the look pitch: position (y, z) and rotation (the matrix turn re-expressed as ZYX Euler angles), and the device follows its arm. Third person and other players. In first person PAL's `setFirstPersonFollowsCamera(true)`, kept from 0.9.0, already turns the whole model about the eye with the camera, so the modifier does nothing there (see answers).
8. **First-person shift:** `CutterPose.firstPersonOffset` = **2** (pixels).
9. **Docs/pack:** `docs/animating.md` rewritten for two animations, the switch, the keys, the look follow and the offset. The tuning pack `cutterraytune` now has both files with these numbers (its empty `cutter_ray_hold.json` replaced, the first-person file added). **It also holds an owner file `arrakis_cutter_ray.animation.json` that defines the same animation name `cutter_ray_hold`** (shorthand format, the same numbers). I left it alone as asked; two files with one name may fight, see surprises.
10. Version 0.10.0, description updated, jar in the instance, 0.9.0 jar removed.

## Confirmed (tested, or read from code or the jar)

Dedicated server, no PAL: starts (`Done (0.239s)`), 0.10.0 listed. Build and 79 tests pass.

One dev-client world run (shaders off, 854×480, daylight, PAL and Curios only), log and stills in `run/stills-prompt-10` (not committed):

| Row | Seen |
|---|---|
| Pose keys | the layer's bones in the log: first-person animation `left_arm` pos(-2.75 -5.75 -4), rot(-124 37 -82), scale(1 1.2 1); third-person pos(-2 -2 -3.25), rot(-126.96 45.65 -79.84), scale(1 1.2 1); `right_item` pos(0 -1 -2) in both. So PAL reads position and scale on these bones. |
| Camera switch | `pose switched to the third-person animation` and back, on F5 |
| Fire on obsidian | `fire started (battery 100)`, shield `up -> off (cutter ray)`, charge 100→97 in 14 ticks, 82 after about 3 s (5 a second), obsidian not broken |
| H while firing | `ShieldFX server Dev: refused (firing)` |
| Release, recharge | 80 at release, 83 after 1.2 s, 96 about 1.3 s later (wait, then 10 a second) |
| Stone | broke in **8 ticks** (iron pickaxe: 6 / 1.5 / 30) |
| Sand | **15 ticks** (a pickaxe is slow on sand; sandstone would be 4) |
| Dirt | **15 ticks** |
| Bedrock | not broken, power still drained (78→70) |
| Adventure | stone not broken, power drained (70→66) |
| Creative | stone broke in 8 ticks; **power drained (66→61): a bug, fixed afterwards** (`isCreative` skip), unrun |
| Battery rows | no battery worn: did not start. Fire from 8: `stopped (battery empty)` at 0 |
| Slot switch mid-fire | `fire stopped (put away)`, pose blended out |
| Beam, first person | a white straight beam from the low right of the view toward and across the crosshair, parting from the crosshair line (parallax), obsidian target in the picture |
| Shield | dropped on start, did not come back |

From code: the 0.9.0 left-click cancel is intact; `ServerPlayerGameMode.destroyBlock` fires the break event and runs the drops; spawn protection and `mayInteract` are checked by me as vanilla does at the start of a break.

## Inferred (not verified)

- **The beam in third person and for other players.** In the run the beam showed in first person only: F5 back and front shots while firing showed none. Cause as I read it: an entity's held-item render state is reused unless its identity changes, and my wrapper added no identity element. I added `appendModelIdentityElement(firing)` after the run. **Not seen.**
- **The box, the hand-on-grip and left-hand-on-barrel judgement.** In F5 front shots (level, ±30°) the pose is a stable rigid arrangement, the left (stretched) arm crossing to the right side of the body, but the device is dark on a dark pad and I could not judge whether the left hand sits on the barrel or the right on the grip, nor whether any axis looks flipped. First person at offset 0 shows no arm or device (below the frame). So I cannot say anything about flipped position axes; the owner's picture decides.
- **Rotation order of `right_item`** (Y and Z both non-zero): the log gives PAL's numbers back as keyed; how the order looks I did not see.
- **Look-angle follow at ±30°** is code; the F5 shots at ±30° show the same arrangement, no break, but the barrel line is not visible.
- **First-person offset 2.** Seen at 0 (arms out of view), +4 (the arm and chest armour well up over the hotbar at the lower right) and −4 (nothing). **Positive raises the model; the 0.9 doc I wrote said lowers, which was wrong.** 2 is my guess for "arm barely visible behind the hotbar"; it was not itself rendered.
- **Creative no-drain, the new quiet drain log, the identity fix**: compiled and unit-tested where rules, unrun in the game.
- Sand at 15 ticks surprised me: the prompt's "4 on sandstone" is sandstone; sand is shovel stuff and an iron pickaxe is slow on it (it is the pickaxe's own rule).

Not run: low charge (the test's `power 4` was recharged to 8 before the key went down, so the 4-refusal path was not exercised), a second player, the worm death view, Punchy, Iris, Fresh Animations, Not Enough Animations, a dedicated server with the ray, wood, water, claims.

## Answers to the prompt's questions

**Does PAL honour position and scale keys on these bones? How did you check?** Yes. In the library's code: arm positions and scales are written to the model part (`RenderUtil.translatePartToBone`: `part.x/y/z` and `xScale/yScale/zScale`), the item bone's position is a translate and its scale a `poseStack.scale` in the item-in-hand mixin. In the running game: the layer's bones read back with the keyed position and scale (table above).

**Did the left hand sit on the barrel and the right on the grip? What looks flipped?** Not judged: the shots do not show it (dark device on a dark pad, first person out of frame at offset 0). Position axes in PAL: bone Y is up (the part's y is negated), item position is `(x, -y, z)` in the arm's frame, so the Blockbench Y and the game's could differ in sign from the previs; I did not change numbers and cannot say which axis is off.

**How does the pose follow the look angle; does the left hand stay on the barrel at ±30°?** The blend modifier turns both arm bones about the shoulder line: y' = y cos θ + z sin θ, z' = −y sin θ + z cos θ for the position (θ the look pitch, positive down, the shoulders on the line y = 2 px) and `Rx(θ)·Rz·Ry·Rx` re-expressed as ZYX angles for the rotation; the device follows its arm; it applies in third person and to other players. In first person PAL's follow-the-camera turns the whole model about the eye, which keeps everything rigid; the difference from turning about the shoulders is a hand shift of about 2 px at 30° (the shoulder line is about 4 px below the eye; the exact fix is a translation of the body bone by (I − R⁻¹)·(eye − shoulder line)), not done. A rigid turn keeps the left hand on the barrel by construction; seen only as "the F5 pose looks the same at ±30°".

**FirstPersonOffsetModifier's units, and the number?** Pixels (sixteenths of a block), the unit of all bone positions (`body.position.y += offset` in the first-person pass; the renderer divides by 16). Default 1.92. In this game **positive moves the model up** into the view. I used 2 (my reproduction of its two lines inside the blend, reading `CutterPose.firstPersonOffset`).

**How is the first-person animation chosen; what does another client see?** Per tick, the local player with a first-person camera gets `cutter_ray_hold_first_person`, otherwise `cutter_ray_hold`; on a change the pose restarts with the other one, blended in over 3 ticks. Other players always see `cutter_ray_hold`, with the arms turned by their look pitch, from their main-hand item (no packet).

**What did firing do to the shield, and is there something better?** `ShieldRules.off` with reason "cutter ray": the log shows `up -> off`, no break signal, no battery emptied, nothing pending. It never returns by itself. Better: remember "was up" at fire start and turn it back on at release once the battery is full (the existing waiting mode would do it); the owner's starting decision is kept.

**Beam route, and what could go wrong with other mods?** A layer of the item's own render state (the same hook family as the shimmer, `ModelEvent.ModifyBakingResult`), because it gets the item's placing for free in every view. Why not a render layer or hand hook: those would need the pose maths. Risks: Iris/shader packs treat `light_emission` quads their own way (the beam may be dimmer or get bloom); Fresh Animations and Not Enough Animations also pose the arms, and can move the arm and the device under the beam, though the beam still follows the device; a held-item-render replacement mod (anything that rebuilds the held model) would drop the extra layer.

**Which vanilla routine for iron-pickaxe speed and drops? Break events? Spawn protection?** `BlockState.getDestroyProgress` (which uses `Player.getDestroySpeed` and the harvest check) and `ServerPlayerGameMode.destroyBlock` (which fires NeoForge's `BlockEvent.BreakEvent`, runs `playerDestroy` with the tool for drops), with an iron pickaxe in the main hand for those calls. Spawn protection: `isUnderSpawnProtection` and `mayInteract` are checked before each target; `blockActionRestricted` covers adventure. Other protection mods that hook only `LeftClickBlock` do not see our breaks (we cancel that event for the ray and do not fire it); those that hook the break event do, and see an iron pickaxe in hand.

**What would the particles and sounds step need?** A hook on each tick's target and on each break: `CutterRayServer.mine` already knows the target, the stage and the break (one place to emit a packet or a sound); a client-side hum would key off the same use state the beam uses (`isUsingItem` on the ray), so it needs no new network message. Vanilla's crack stages and block-break particles are already coming through `destroyBlock`.

## Numbers

| What | Value |
|---|---|
| Range, power, minimum | 5 blocks, 5 a second (1 point per 4 ticks), 5 |
| Full battery | 400 ticks of firing (tested) |
| Beam | 3 px square, white, bright, 80 px long, from the end face at 17.33 px |
| Box | 4 × 14 × 4 px, y 3.33–17.33, `#4A3F5C` |
| Stone / sand / dirt (seen) | 8 / 15 / 15 ticks |
| First-person offset | 2 px, positive raises |
| Tests | 79 (was 71) |
| Dev-client launches | 2: the first died at mod construction (below), the second was the run |

## Surprises, problems, deviations

- **First launch crashed at mod construction** (`Components not bound yet`): I had made the iron pickaxe stack a static field in `CutterRayServer`. A dedicated-server start would have caught it first; I launched the client before it. No world was reached; fixed (a stack made at use). That makes two client launches against the cap of one run; the first produced nothing but the crash (its crash report is in `run/crash-reports`, untouched).
- **The creative no-drain bug** and **the third-person beam** came out of the run; both fixed after it, neither seen again.
- **The test scene's floor was dark** and the device a dark purple, so the pose is hard to read in the F5 shots.
- **The owner's pack file** `arrakis_cutter_ray.animation.json` defines `cutter_ray_hold` too. With `cutterraytune` on, two files claim one name. Which wins is PAL's choice; if tuning one number shows nothing, that is why. Rename or remove one.
- **Left-handed play** is mirrored by `MirrorModifier` and not seen.
- **Right-click on a block with its own use** (chest, door): vanilla tries the block first, so it opens and the ray does not fire; on a plain block the ray fires. Unseen (the game's order, not run).
- **The 4-charge refusal** was not exercised (see above).
- The harness (`DevShots`, a temporary server access class) is not in the jar or the repository; PAL's jar was copied into `run/mods` for the run and removed.

## How the owner can see it

Survival, cheats on. Logs: `logs/latest.log`, search `CutterRay`. Answer **yes / no / wrong**.

`/give @s islandcraft_equipmentofarrakis:arrakis_cutter_ray`, `/give @s islandcraft_equipmentofarrakis:arrakis_holtzman_shield`, `/give @s islandcraft_equipmentofarrakis:arrakis_shield_battery`; wear the shield and battery; `/arrakis_shield power 100` (and `power N` to set a charge; note it recharges at once, wait 1 s after a drain for the 4-charge row, or take the battery off and on). `/arrakis_shield on`.

| # | Do | Expect | Log |
|---|---|---|---|
| 1 | No battery worn, hold right click | Nothing; action bar "no battery worn" | no `fire started` |
| 2 | Battery at 4 (set it, then right click at once) | Refused, "battery 4, it needs 5" | none |
| 3 | Full battery, shield on, hold right click on stone | Beam; shield drops quietly (no break sound); stone breaks in about 8 ticks; drops cobblestone | `fire started (battery 100)`, `up -> off (cutter ray)`, `broke minecraft:stone ... in 8 ticks` |
| 4 | Same on sand, dirt, oak log | sand and dirt about 15 ticks; wood slowly (iron pickaxe on wood) | `broke ... in N ticks` |
| 5 | Obsidian, bedrock | Nothing breaks; power still falls | |
| 6 | Water, air | Nothing; power still falls | |
| 7 | Watch the number above the XP level | falls 5 a second (100 → 0 in 20 s); stops at 0 by itself | `stopped (battery empty)` |
| 8 | Release; wait | after 1 s it rises 10 a second | `stopped (released)` |
| 9 | While firing press H | Refused "not while the Cutter Ray is firing"; the shield does not come back after release (H turns it on) | `refused (firing)` |
| 10 | Look level, +30°, −30°; F5 front and back; first person | the pose as the owner tuned, both arms, left hand on the barrel, beam along the barrel, parting from the crosshair (parallax) | `pose started`, `pose switched to the first-person animation` |
| 11 | First person: is the arm barely visible behind the hotbar, the tip low in view? | If not, change `CutterPose.firstPersonOffset` (positive raises) | |
| 12 | Beam seen in F5 views and by a second player (if a second client) | beam on the device, in every view | |
| 13 | Switch slot mid-fire | Stops at once, pose blends out | `stopped (put away)` |
| 14 | Adventure: fire at stone | Nothing breaks; power falls | |
| 15 | Creative: fire at stone | Breaks; **power does not fall** | |
| 16 | Spawn-protected block, a claimed chunk | Does not break | no `broke` |
| 17 | Worm death view holding it (`/arrakis_worm_test hunt trigger self small strike crash`) | Gear, pose and beam vanish | `pose stopped (gear hidden (worm death view))` |
| 18 | Tuning: `cutterraytune` on, above other animation packs, **and move or rename its owner file `arrakis_cutter_ray.animation.json`**; change one number in each of the two files, F3+T, put the ray away and take it out (and press F5 once) | the new pose | |

## Suggested next steps (IDEA's view)

1. Look at the beam in F5 and for a second player first: the third-person fix is unseen.
2. Judge the pose in daylight on a light floor; the first-person offset (2) and the hands on grip and barrel are the owner's eyes' work; then decide whether the first-person rotation should be about the shoulders (a body translation, described above).
3. Decide the shield's return after release (offered above).
4. Shorten the beam to the target if the owner wants it; then particles and sounds from `CutterRayServer.mine`.
5. Fire a real test with a second client and a dedicated server.

## Owner observations (human)

