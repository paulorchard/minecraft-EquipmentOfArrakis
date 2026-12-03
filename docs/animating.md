# The Cutter Ray's held pose

## Since 0.13.0: the PAL pose is the base again, and the beam is drawn with the device

`pal_pose` in `cutter_ray/tuning.json` is now **true** by default: the pose is the two animation files described
below (0.10.0), and the game's crossbow pose is only the fallback when it is false. The model is again long along
**Y** (the barrel end is the top, with the lighter cap), as the animation files expect.

The beam is no longer placed from the camera with offsets. It is a layer of the held device's own model
(`client/item/CutterBeam`): it starts at the middle of the cap, wherever the pose, the camera, the field of view and
the view bobbing have put the device, and ends at the point the holder's look ray meets a block (5 blocks out in the
air otherwise). There are **no muzzle offsets** any more: `first_person_muzzle` and `third_person_muzzle` are gone
from the file and ignored if present. To move where the beam starts, move the device (the animation files) or the
cap (the model and `BARREL_END`). The white square and its glow stay in the world, on the face that is hit.
`/arrakis_cutter debug on` puts a red cube on the beam's start and a yellow one on the hit.

## Since 0.11.0: the game's crossbow is the base, and the PAL pose is a switch

The held look is now the vanilla **charged crossbow** pose (`HumanoidModel.ArmPose.CROSSBOW_HOLD`, given by the item's
client extension) in every view, plus in first person the charged crossbow's hand transform. It needs no other mod.
Everything tunable is in **`assets/islandcraft_equipmentofarrakis/cutter_ray/tuning.json`**, read on every resource
reload (**F3 + T**); a resource pack with the same path replaces it, and a missing or broken file gives the compiled
defaults (and one log line). The pack `resourcepacks/cutterraytune` in the test instance carries a copy.

| Key | Meaning |
|---|---|
| `pal_pose` | **the PAL switch**, default `false`. Off: the PAL layer never plays and the vanilla pose is the whole pose. On: the 0.10.0 PAL pose and its first-person animation play, as described below |
| `first_person_hand.translation / rotation / scale` | the hand transform in first person: translation in blocks (x mirrored for a left hand), rotation in degrees, scale. Defaults are the crossbow's: (-0.081864, -0.52, -0.72), 10 degrees of y |
| `beam.thickness_px`, `beam.colour` | the white core: thickness in pixels, fractions allowed, colour `"#rrggbb"` (default 0.3, `#ffffff`) |
| `beam.ramp_ticks` | ticks for the beam (core, glow and squares) to grow in and shrink out, client only; 0 is instant (default 2) |
| `glow.thickness_px`, `glow.colour`, `glow.alpha` | the coloured box round the core: thickness, colour, opacity (default 0.9, `#ff6a2a`, 0.35). Only its back faces are drawn, behind the core, so the core stays white |
| `glow.muzzle_glow_px` | side of a small glow cube at the muzzle; 0 is off (default) |
| `impact.*` | **removed in 0.15.0**: nothing is drawn on the face the beam hits; an old file's keys are ignored (logged once) |

### The effects where the beam meets a block (since 0.14.0)

All in the `effects` object of the same file, client only, read on F3 + T like the rest. Units: px is 1/16 block, seconds, blocks per second; colours `"#rrggbb"`. One log line says when they load (`CutterRay effects tuning loaded (...)`). Defaults are the owner's previs numbers.

| Key | Meaning (default) |
|---|---|
| `sparks.per_tick` | sparks thrown each tick while the beam hits a block; fractions carry over (3) |
| `sparks.speed`, `sparks.speed_spread` | speed in blocks/s, times 1 ± spread; plus an upward push of 0.15 × speed (3.5, 0.5) |
| `sparks.life_s` | life in seconds, times 0.7 to 1.3 (0.2) |
| `sparks.cone_deg` | half-angle of the cone round the face's outward normal (42) |
| `sparks.gravity` | blocks/s²; air drag keeps 0.8 of the speed per second (12) |
| `sparks.streak_s`, `sparks.width_px` | the streak's length in seconds of travel and its width (0.035, 0.5) |
| `sparks.bounce` | vertical speed kept on the one bounce off the ground; sideways keeps 0.6 (0.35) |
| `sparks.colours` | over the spark's life, evenly spaced, birth to death; opaque until the last 15 % (5 colours, white to dark orange-red) |
| `drips.per_second` | drips per second, fraction kept across ticks, within 1.5 px of the hit point (9) |
| `drips.hang_s` | seconds a drip sticks before sliding, times 0.6 to 1.4 (0.35) |
| `drips.slide_speed` | blocks/s down the face, times 1 + min(age, 2), with a slight wobble (0.5) |
| `drips.detach_per_s` | chance per second a sliding drip comes loose; otherwise it falls at the face's lower edge (0.3) |
| `drips.cool_s` | seconds from full heat to cold while falling; on the face 0.45 as fast. Below 0 it fades out over 0.12 more, in the air (1.1) |
| `drips.size_px` | size, times 0.7 to 1.3 (1.2) |
| `drips.trail` | a sliding drip leaves a dot every 0.025 s: 0.6 its size, cooling 1.4 times as fast, gone below 0.15 (true) |
| `drips.colours` | over temperature 1, 0.8, 0.6, 0.38, 0.2, 0 (6 colours, yellow-orange to dark grey). Drips hotter than 0.35 have a soft glow round them |
| `burst.sparks`, `burst.molten_bits` | when the block breaks: sparks in an 85° cone at 1.2 × speed, and molten bits flung out that fall and cool like drips (22, 10) |
| `heat_glow.*` | **removed in 0.15.0** with the squares; ignored if present (logged once) |

Which way drips go: on a side face they slide down; on a top face (firing at the floor) they cool and fade where they are; on a bottom face (a ceiling) they fall at once. A falling drip that touches anything is gone at once, so nothing lands. At most 200 live particles per player. Debug view (`/arrakis_cutter debug true`) shows the crack stage, the live particle count and the playing sound count.

### The firing sound (since 0.15.0)

The `sounds` object of the same file: vanilla sound events (by id; no files are copied, so resource packs apply), played as layers on every client for every beam it draws, at the beam's end (the hit point, or the far end in the air), source PLAYERS, so others hear them. F3 + T reloads them; an unknown event id is skipped and logged once. Defaults are the owner's sound-board mix.

| Key | Meaning (default) |
|---|---|
| `sounds.pitch_jitter_every` | each `every` play's pitch is times 1 ± this (0.05) |
| `sounds.pitch_jitter_chance` | each `chance` play's pitch is times 1 ± this (0.1) |
| `sounds.layers[]` | the layers, each starting when firing starts |
| `layers[].event` | a sound event id, e.g. `minecraft:block.fire.ambient`; each play picks a random variant |
| `layers[].volume`, `layers[].pitch` | as for any vanilla sound (the game caps volume at 1 and pitch at 0.5–2) |
| `layers[].mode` | `every` (ticks N, 2N, 3N… after firing starts), `chance` (each tick, with this probability) or `loop` (plays, and when it ends plays again at once, a fresh variant; follows the beam's end; stops with a 3-tick fade) |
| `layers[].every_ticks` | N, for `every` |
| `layers[].chance_per_tick` | the probability, for `chance` |
| `layers[].needs_block` | plays only while the beam hits a block, not into the sky; a loop stops when the beam leaves the block (default false) |

The defaults: `block.fire.ambient` 0.3 / 1.55 every 3; `block.fire.extinguish` 0.1 / 0.65 chance 0.01 (block); `item.firecharge.use` 0.1 / 0.75 chance 0.01 (block); `block.campfire.crackle` 0.1 / 1.0 loop (block); `block.pointed_dripstone.drip_lava` 0.4 / 1.0 chance 0.09 (block); `block.conduit.ambient` 0.1 / 1.0 every 25. When firing stops (or the beam is hidden) the loop fades out, nothing new starts, and one-shots already playing finish. The block's own pickaxe sounds (hit every 4 ticks of mining, and the break) are not layers: they come from the block, as with a pickaxe.

The beam's range is not here: it is `CutterRay.RANGE` (5). Since 0.12.0 the box is 4 x 14 x 4 px with its long side along **Z** and the barrel towards -Z (north), so that with
no rotation it lies along the arm, in line with it, barrel forward, in both views (the hand frame's -Z is forward along
the arm; first person looks down -Z). The grip is 4.67 px from the rear, at the model centre. The lighter cap
(#8a7aa8, 4.4 x 4.4 x 1.6 px) closes the barrel end inside the 14 px. The display block of
`models/item/arrakis_cutter_ray.json` is therefore all zeros and scale 1 for both views; size and place in first person
are the `first_person_hand` numbers in `tuning.json`. `/arrakis_cutter debug on|off`
(operators) draws a red cube at the muzzle point, a yellow cube at the hit point and a line of text.

What follows is the PAL pose (0.9.0, 0.10.0). It matters only with `pal_pose` on.

---

Since 0.9.0, extended in 0.10.0. The pose is played by **Player Animation Library** (PAL, by ZigyTheBird) on everyone who
holds the Cutter Ray in the main hand. Every client needs PAL 1.2.10 or newer; a dedicated server does not. The method is
the same as in Weapons of Arrakis's `docs/animating.md`; the rig is the same.

| Animation name | File | Plays |
|---|---|---|
| `cutter_ray_hold` | `assets/islandcraft_equipmentofarrakis/player_animations/cutter_ray_hold.json` | for every player, in every view, except the local player's own first-person camera |
| `cutter_ray_hold_first_person` | `assets/islandcraft_equipmentofarrakis/player_animations/cutter_ray_hold_first_person.json` | only for the local player, while their camera is in first person |

Both are looped on their last frame (**Hold On Last Frame**) for as long as the item is in the main hand. In the repository
the files are under `src/main/resources/`. The **animation name** is what the game looks for; the file name is free, but a
resource pack replaces the mod's file only when its path and file name match.

Other players always see `cutter_ray_hold`, whatever your camera does. The two files differ only in the left arm: in first
person the left hand is placed for the camera, in third person for the body.

**Every number of the pose is in those two files.** Nothing is set in code. (The code decides when the pose is on, which of
the two shows, blends it in over 3 ticks, and turns the arms with the look angle; and one number is in code, see
"First-person view shift".)

## Bones keyed

| Bone | Keys | What it does here |
|---|---|---|
| `right_arm` | rotation | the grip arm, at the hip |
| `right_item` | rotation, position | the device in the right hand |
| `left_arm` | rotation, position, **scale** | the supporting arm, reaching to the barrel; stretched 1.2 on Y so that the hand arrives |

Not keyed, so left alone: `head`, `body`, the legs. A keyed bone stops doing its normal thing: a keyed `head` would no
longer look where you look, keyed legs would no longer walk. Left-handed players get a mirror image automatically (the
device is then in the left hand).

## What the numbers do

Rotations are in degrees, positions in pixels (sixteenths of a block), as in Blockbench. On `right_arm`:

| Value | Positive does |
|---|---|
| X | negative raises the arm forward (`-90` is straight out) |
| Y | turns outward; negative reaches across the body |
| Z | lifts away from the body, sideways |

On `right_item`: X tips the barrel down (negative tips it up), Y turns it outward, Z rolls it. `left_arm` is the mirror of
the right: **positive Y reaches across the body**, negative Z lifts it away.

**Position and scale are honoured** (checked in the library's code and in the running game, see the 0.10.0 report): on an
arm, position moves the arm's pivot and scale stretches the arm about its pivot; on `right_item`, position moves the
device in the hand and scale scales it. Position axes follow the library, which is not always the Blockbench picture: a
position's Y is up, and the previs's reading of the X of position was already known to be negated. If a hand sits wrong in
the game, look at the sign of the axis first.

Some things the numbers cannot do:

- A Minecraft arm is one stiff piece: there is no elbow. "Forearm forward at the hip" means the whole arm swung forward
  and down. Stretching it (scale Y 1.2) is how the left hand reaches the barrel.
- **One trap.** The library turns `right_item` in a different order from the usual one. While only one of Y or Z is
  non-zero, Blockbench and the game agree. With both, expect them to differ and trust the game. (The shipped
  `right_item` has both.)

The item itself is a plain box (`models/item/arrakis_cutter_ray.json`): 4 pixels thick and 14 long. Its long side points
along the barrel, away from the fist, which holds it 4.67 pixels from the rear end (9.33 ahead of the hand). With
`right_item` at zero rotation the long side points straight forward.

## 1. Install, rig, pose

Blockbench (<https://www.blockbench.net>) with the **GeckoLib Animation Utils** plugin, and the rig
<https://github.com/KosmX/emotes/blob/dev/blender/model_item.bbmodel>. It belongs to the Emotecraft project and is
**GPL-3.0**: use it to pose with, and never add it to this repository. The player faces **north (-Z)**, its right arm is
on **+X**, and the plate in `right_item` stands for the device.

In Blockbench each animation has the name in the table, **Loop mode: Hold On Last Frame**. The shipped files are 0.05 s long
with the same key at 0.0 and 0.05. You may add motion, but the mod blends the pose in and out only by weight, over 3 ticks.

## 2. Follows the look angle

The pose is drawn for a body that looks straight ahead, and turns with the look angle:

- **Third person (F5, and other players):** the mod turns both arms about the line through the shoulders by the look pitch
  (positions as well as rotations, so the arms, the device and the beam turn as one). It is applied after the animation,
  outermost, to `right_arm` and `left_arm` only; the device follows its arm. Looking up or down 30° keeps the left hand on
  the barrel because the whole arrangement turns rigidly.
- **First person:** PAL's own camera-following mode (`setFirstPersonFollowsCamera`) turns the whole model about the eye with
  the camera, so the arms already follow. The mod does not turn them again. (About the eye rather than about the shoulders:
  the difference is a small shift of the hands, about 2 pixels at 30°.)

## 3. First person

First person shows what the animation shows, drawn from the third-person model: both arms, the device in the main hand and
the chest armour, following the camera. PAL's `FirstPersonConfiguration` has an option for each arm, and the mod turns on
both (`setShowRightArm`, `setShowLeftArm`). The off-hand item is hidden in first person while the pose is on.

**Which animation:** while the local player's camera is in first person, `cutter_ray_hold_first_person` plays; in F5 views,
`cutter_ray_hold`. When the camera changes, the pose restarts with the other animation and blends in again over 3 ticks.

### First-person view shift

PAL shifts the model in the first-person view by one number, the position of the `body` bone (its
`FirstPersonOffsetModifier` does exactly this, with a default of 1.92). The **unit is pixels, sixteenths of a block**, the
unit of every bone position in the library. A positive value moves the model **up** (seen in the game: at 0 the arms are below the frame, at +4 they stand well up over the hotbar): the arms and the device come up into the view. The mod keeps its value in one place: `CutterPose.firstPersonOffset`, in
`src/main/java/com/paulorchard/islandcraft/equipmentofarrakis/client/CutterPose.java`. The shipped value is 2. (It is the only pose number outside the animation files, because a `body` key in the first-person animation would
need the owner to edit the shared file; it can be moved there later.)

## 4. Try a change in the running game, without rebuilding

The instance has a pack for this: `resourcepacks/cutterraytune` holds both files at the same paths:

```
resourcepacks/cutterraytune/
  pack.mcmeta
  assets/islandcraft_equipmentofarrakis/player_animations/cutter_ray_hold.json
  assets/islandcraft_equipmentofarrakis/player_animations/cutter_ray_hold_first_person.json
```

1. **Options → Resource Packs**, put `cutterraytune` on, and **above** any other pack that animates the player.
2. Edit a file (or export over it from Blockbench), then press **F3 + T**.
3. The animation is looked up each time the pose starts or the camera switches, so put the Cutter Ray away (change slot)
   and take it out again, or press F5.

**When you are done, turn the pack off.** A pack left on keeps overriding the mod. If nothing animates, search
`logs/latest.log` for `failed to load animation` (a typing mistake in the JSON) or `No animation` (the name is wrong).

**Careful with extra files in the pack.** The pack folder may also hold other files in `player_animations/` (for example a
Blockbench export such as `arrakis_cutter_ray.animation.json`). If one of them defines an animation with the same name
(`cutter_ray_hold`), two files then claim the name, and which one the game uses is the library's choice, not yours. Keep
one file per name.

## 5. Keep it

Copy the finished files over the two files in `src/main/resources/assets/islandcraft_equipmentofarrakis/player_animations/`
and build the mod.

## What else decides the look

- **Punchy** steps aside while the pose is on (through Punchy's public API; see `docs/reports/09-...`).
- **Left click** does nothing and does not swing, so the pose stays as drawn. **Right click, held, fires** the ray (see
  `docs/reports/10-...`): it has no use animation, so the pose does not change.
- **The beam** is a layer of the device's own model, so it follows the pose; it is not part of either animation.
- **The shield shimmer** covers the device and the arms as it covers any held item and PAL-drawn arm. The shield is off
  while firing.
- **A worm's death view** hides the gear and takes the pose and the beam off.
- **Other animation mods** (for example Not Enough Animations) and animation resource packs can pose the same arms.
- **Shader packs (Iris):** with a pack in use the beam, its glow and the impact squares are drawn with the beacon-beam
  render types (opaque core, translucent glow), which Iris has programs for; without one, with the debug quads as
  before (see `core/BeamPath`, `client/BeamTypes`). Vanilla's debug quads have no Iris program, so 0.13.0 drew no
  beam under shaders.
