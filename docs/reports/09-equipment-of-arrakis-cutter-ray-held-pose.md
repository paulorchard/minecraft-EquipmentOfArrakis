# Report — Prompt 09 Cutter Ray held pose

Status: partly. The item, the pose, PAL and the tuning loop work; the one allowed dev-client run was spoiled by a model-file mistake (fixed afterwards, not re-run), so the box, both arms in first person and the shimmer on them are not seen. Version 0.9.0, tag `equipment-09`.

## What was built

1. **The item** `islandcraft_equipmentofarrakis:arrakis_cutter_ray`, "Cutter Ray": stack size 1, in the Combat creative tab beside the shield items, works with `/give`. No recipe, durability, power or use.
2. **The model:** one box, 4 by 14 pixels (3.5 times as long as thick), long side along +Y, a flat colour `#4A3F5C` from my own 16×16 texture. The fist holds it a third of the way from the rear. Nothing of vanilla is copied.
3. **The pose:** one PAL layer, `client/CutterPose`, plays the animation `cutter_ray_hold` (`player_animations/cutter_ray_hold.json`) on every player holding the item in the main hand. Keyed bones: `right_arm`, `right_item`, `left_arm`. Shipped numbers: `right_arm` -42, -28, 0; `right_item` 52, 25, 0; `left_arm` -62, 24, -4. A first guess, worked out by hand from the arm geometry.
4. **When the pose is on:** `core/HeldPose` (no engine types, 7 tests). It starts when the main hand holds the item, blends in over 3 ticks, and blends back over 3 ticks when it is put away. Dead, removed, spectator, a worm's death view (`WormAttack.gearHidden`) and a respawn or logout stop it at once.
5. **Left click does nothing:** the client cancels the attack key for the item (no swing, no mining, no attack, `stopDestroyBlock`), and the server cancels `AttackEntityEvent` and `LeftClickBlock` for it. Right click has no use, so it does nothing.
6. **Punchy** is asked to step aside through its public `PunchyApi.disable(String, BooleanSupplier)`, found by name, only when `punchy` is loaded, with "the pose is on the local player" as the condition. Same call and same mod-id style as Weapons' `PunchyCompat`; I read nothing of Punchy.
7. **PAL dependency** (what I wrote):
   - `neoforge.mods.toml`: `modId="player_animation_library"`, `type="required"`, `versionRange="[1.2.10,2)"`, `reason="Plays the Cutter Ray's held pose. Get Player Animation Library from CurseForge or Modrinth."`, `ordering="AFTER"`, `side="CLIENT"`. The same as Weapons, apart from the reason text.
   - `build.gradle`: the `RedlanceMinecraft` maven repository (`https://repo.redlance.org/public`, limited to `com.zigythebird.*` and `org.redlance.*`) and `compileOnly("com.zigythebird.playeranim:PlayerAnimationLibNeo:${pal_version}") { transitive = false }` plus the same for `PlayerAnimationLibCore`. `gradle.properties`: `pal_version=1.2.10+mc.26.1`. Never bundled.
   - A client without PAL logs a warning and the item is only a box; PAL's classes are loaded only from `CutterRayClient` after `palPresent()`.
8. **Docs:** `docs/animating.md`. **Tuning pack** (not in the repository): `resourcepacks/cutterraytune` in the ArrakisTest01 instance.
9. **Log:** `CutterRay pose started (held in the main hand)`; `CutterRay pose stopped (put away, blend over)`; stopped with `dead`, `removed`, `spectator`, `gear hidden (worm death view)`, `respawn: the old player is gone` or `logout`. Local player only.
10. 0.9.0, description updated.

## Confirmed (tested, or read from code or the jar)

Dedicated server, no PAL: starts, "Done", no error, 0.9.0 listed.

Dev client (single run, shaders off, 854×480, PAL and Curios only), logs and stills in `run/stills-prompt-09` (not committed):

| Case | Seen |
|---|---|
| Sword held | `palAnimating=no`; no pose |
| Cutter Ray taken in hand | `CutterRay pose started`; `palAnimating=yes` |
| Third person, back and front | both arms forward at the body's front, the object held low; the pose is on (the object drawn was the engine's missing-model cube, see below) |
| Slot away and back | stopped (`put away, blend over`), then started again |
| Hand emptied, ray given back | stopped, started |
| Left click and right click | `swinging=false` after each; the pose stays |
| Shield up | the body and the held object are tinted; looks single |
| Tuning loop | a pack with `right_arm` X -20, then F3+T equivalent and re-raise: the third-person pose is visibly different |
| Death | the respawned player has a fresh layer and the pose (`started`) |

From code or the jar: PAL's `FirstPersonConfiguration` has `setShowLeftArm` (default false) and the mixin hides items by that configuration; the death view and worm-held players strip held items in `WormAttack` and the pose is now also taken off for them; the item model parser needs 3-number arrays for `display` (`ItemTransform`).

## Inferred (not verified)

- **The box itself.** My first model file had `display` scales as single numbers, which the game rejects (`Expected scale to be a JsonArray`), so the run drew the engine's 16-pixel missing-model cube instead of the 4×14 box. I fixed the file by reading `ItemTransform`'s parser and did not run again, because the limit was one run. The box, its size in the hand and its look are therefore unseen.
- **Both arms in first person.** In the frames I took, at eye level and looking 35° down, the arms were not in the picture (the hip is below the frame; only the lower edge of the cube showed). So that the left arm shows in first person is confirmed only as far as PAL's own settings go.
- **The pose is right.** The numbers are a hand-worked first guess, and with the cube I could not judge the barrel angle or whether the left hand meets the device.
- **Respawn/stop line:** I added the `Clone` listener after the run; it compiles and is unrun. The dev run's death produced no stop line because the old player object went at once with an instant respawn.
- Punchy, the worm death view and other players: not run (see answers).
- Single shimmer on the arms and the device: judged by eye on a cube, not counted.

## Answers to the prompt's questions

### What does PAL offer for the off arm in first person, and which route?

PAL's first-person mode `THIRD_PERSON_MODEL` draws parts of the third-person model, controlled by `FirstPersonConfiguration`: `showRightArm`, `showLeftArm`, `showRightItem`, `showLeftItem`, `showArmor` (docs page "Animating the first person hand"; the arms default to off). **Route: PAL.** I turn on both arms and the main-hand item (and hide the off-hand item while posing), and `setFirstPersonFollowsCamera(true)`. So Weapons' note ("off arm in third person only") was about its own configuration, which only turns on the sword arm. I did not draw an arm myself, so there is no `ShieldShimmerApi.wrap` use and no arm-number class. If the left arm turns out not to show, the fallback is the Movement-style drawn arm.

PAL also has `FirstPersonOffsetModifier`, which lifts the body in first person by an offset (default 1.92); I did not use it, because its number would live in code.

### How was Punchy made to step aside, and what could go wrong?

By `PunchyApi.disable(modId, BooleanSupplier)`, called through reflection at client setup when `punchy` is loaded, true while the pose is on the local player. The log line is `Asked Punchy to step aside while the Cutter Ray pose is on screen`. Only the owner can see: that Punchy's own arms or swing really are off in first person while the pose is on; a flicker on the 3 blend-out ticks; Punchy's clip on a left click (our click cancel may come after Punchy has started one); and whether Punchy's rule is by mod id, which would let Equipment and Weapons both register.

### How do other players see the pose, and what could not be tested?

The layer is registered for every player, and each client sets it from what vanilla already tells it, the main-hand item. No packet is needed. It needs PAL and this mod on every client. With one client I could not see: another player's pose, a second player with or without PAL, the pose through a real server, or a worm-held player.

### What would the real tool need next?

The beam would start at the front end of the barrel: about 9 pixels ahead of the right hand along the item's +Y, a little below the hand's height, pointing forward and about 10° down with the shipped numbers. The pose leaves that space clear (the left hand is behind the front end). A held click should be the **right** click used as a long hold (`use` with a long duration and no use animation), because the server then knows the player is using the item, nothing is sent every tick, and no swing happens. The left click stays cancelled. Charging, power and a beam origin would read the barrel direction from the player's look, not from the pose.

### The PAL clock risk Weapons notes

Weapons sets PAL's clock through two protected fields of its controller, for the stab; a PAL update could break it. This pose does not: it is a constant pose and never sets the clock. The risk remains in Weapons.

## Numbers

| What | Value |
|---|---|
| Pose | `right_arm` -42, -28, 0; `right_item` 52, 25, 0; `left_arm` -62, 24, -4 |
| Animation length | 0.05 s, hold on last frame |
| Blend | 3 ticks in and out |
| Layer priority | 1400 (Weapons uses 1500) |
| Box | 4 × 14 × 4 pixels, `#4A3F5C` |
| Tests | 71 (was 64, +7) |
| Dev-client runs | 1 |

## Surprises, problems, deviations

- **The model file mistake** above cost the one run most of its value. It is fixed in the jar, but not seen.
- **The harness needed PAL in `run/mods`** (copied from the instance's own jar, removed again), because PAL is `compileOnly`.
- **The scene is dark** (midnight, small window), so I brightened crops to look at it.
- **A put-away fades over 3 ticks** rather than ending at once; gone, dead, spectator and gear hidden stop at once.
- **Left click is blocked outright** (client and server), including mining and attacking. That goes beyond "does not spoil the pose"; it is what "does nothing" means to me.
- **The owner's instance has Not Enough Animations and a Fresh Animations pack**, which also animate players. They were not in my run, so how they interact with this pose is unknown. Put `cutterraytune` above Fresh Animations.
- No Water, Weapons, Worms, Punchy or Iris in the run.

## How the owner can see it

Survival, cheats on. Logs: `logs/latest.log`, search `CutterRay`. Answer **yes / no / wrong**.

`/give @s islandcraft_equipmentofarrakis:arrakis_cutter_ray`, `/give @s minecraft:diamond_sword`, and (for row 8) `/give @s islandcraft_equipmentofarrakis:arrakis_holtzman_shield`, `/give @s islandcraft_equipmentofarrakis:arrakis_shield_battery`.

| # | Do | Expect | Log |
|---|---|---|---|
| 1 | Take the Cutter Ray in hand, look level, then 30° down | A dark box held low; both arms; first with Punchy off | `CutterRay pose started (held in the main hand)` |
| 2 | Same with Punchy on | Punchy's arms and swing are off | `Asked Punchy to step aside ...` at startup |
| 3 | F5 once, then again: back, front | Both arms and the box visible, low at the hip, barrel forward and a little down | |
| 4 | Sword in hand | Normal, no pose; other items as before | `pose stopped (put away, blend over)` |
| 5 | Switch away and back, slot 1 to slot 2 and back | Pose off, then on, a short blend | stopped, started |
| 6 | Left click, hold left click, right click, on air and on a block | Nothing: no swing, no mining, the pose stays steady | |
| 7 | Hit a mob with it | No damage | |
| 8 | Wear the shield and battery, shield on (H) | Arms and the box shimmer once | |
| 9 | Drop it (Q), die, `/gamemode spectator` | Pose off at once | `stopped (...)` |
| 10 | Worm death view (`/arrakis_worm_test hunt trigger self small strike crash`) holding it | Gear and pose vanish | `stopped (gear hidden (worm death view))` |
| 11 | Tuning: `cutterraytune` on, above other animation packs; edit one number, F3+T, change slot away and back | The new pose | |

## Suggested next steps (IDEA's view)

1. Run the item once again with the fixed model and look at the pose in daylight, first person at a few angles; then tune in Blockbench.
2. Decide whether the first-person view needs the hip pose raised or `FirstPersonOffsetModifier`.
3. If the left arm does not show in first person, draw it as Movement does, through `ShieldShimmerApi.wrap`.
4. Then the real tool: right-click hold, beam from the barrel tip, power.

## Owner observations (human)
