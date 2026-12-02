# The Cutter Ray's held pose

Since 0.9.0. The pose is one animation, played by **Player Animation Library** (PAL, by ZigyTheBird) on everyone who holds
the Cutter Ray in the main hand. Every client needs PAL 1.2.10 or newer; a dedicated server does not. The method is the
same as in Weapons of Arrakis's `docs/animating.md`; the rig is the same.

| Animation name | File | Plays |
|---|---|---|
| `cutter_ray_hold` | `assets/islandcraft_equipmentofarrakis/player_animations/cutter_ray_hold.json` | looped on its last frame (**Hold On Last Frame**) for as long as the item is in the main hand |

In the repository the file is under `src/main/resources/`. The **animation name** is what the game looks for; the file
name is free, but a resource pack replaces the mod's file only when its path and file name match.

Every number of the pose is in that file. Nothing is set in code. (The code only decides when the pose is on, and
blends it in and out over 3 ticks.)

## Bones keyed

| Bone | What it does here |
|---|---|
| `right_arm` | the grip arm, swung forward to the hip and a little across the body |
| `right_item` | the device in the right hand: tips the barrel down from where the arm points it |
| `left_arm` | the supporting arm, reaching forward to the front of the device |

Not keyed, so left alone: `head`, `body`, the legs. A keyed bone stops doing its normal thing: a keyed `head` would no
longer look where you look, keyed legs would no longer walk.

Left-handed players get a mirror image automatically (the device is then in the left hand).

## What the numbers do

As for Weapons' sword arm. Rotations are in degrees. On `right_arm`:

| Value | Positive does |
|---|---|
| X | negative raises the arm forward (`-90` is straight out) |
| Y | turns outward; negative reaches across the body |
| Z | lifts away from the body, sideways |

On `right_item`: X tips the barrel down (negative tips it up), Y turns it outward, Z rolls it.
`left_arm` is the mirror of the right: **positive Y reaches across the body**, negative Z lifts it away.

The shipped pose (a first guess, to be tuned): `right_arm` -42, -28, 0; `right_item` 52, 25, 0; `left_arm` -62, 24, -4.

Some things the numbers cannot do:

- A Minecraft arm is one stiff piece: there is no elbow. "Forearm forward at the hip" means the whole arm swung forward
  and down.
- An arm is about 10 pixels long. Both hands have to be within that reach of their own shoulders, so at the hip they end
  up close together and the device extends forward from them.
- **One trap.** The library turns `right_item` in a different order from the usual one. While only one of Y or Z is
  non-zero, Blockbench and the game agree. With both, expect them to differ and trust the game.

The item itself is a plain box (`models/item/arrakis_cutter_ray.json`): about 4 pixels thick and 14 long. Its long side
points along the barrel, away from the fist; the fist holds it a third of the way from the rear.

## 1. Install, rig, pose

Same as Weapons: Blockbench (<https://www.blockbench.net>) with the **GeckoLib Animation Utils** plugin, and the rig
<https://github.com/KosmX/emotes/blob/dev/blender/model_item.bbmodel>. It belongs to the Emotecraft project and is
**GPL-3.0**: use it to pose with, and never add it to this repository. The player faces **north (-Z)**, its right arm is
on **+X**, and the plate in `right_item` stands for the device.

In Blockbench the animation is named `cutter_ray_hold`, **Loop mode: Hold On Last Frame**. The shipped file is 0.05 s with
the same key at 0.0 and 0.05. You may add motion, but the mod blends the pose in and out only by weight, over 3 ticks.

## 2. First person

First person shows what the animation shows, drawn from the third-person model: both arms, the device in the main hand
and the chest armour, following the camera. PAL's `FirstPersonConfiguration` has an option for each arm, and the mod
turns on both (`setShowRightArm`, `setShowLeftArm`). The off-hand item is hidden in first person while the pose is on.

At the hip the device is low in the picture: look down a little to see it. The same file is used for first and third
person, so a pose raised for first person is raised for third.

## 3. Try a change in the running game, without rebuilding

The instance has a pack for this: `resourcepacks/cutterraytune` holds a copy of the file at the same path:

```
resourcepacks/cutterraytune/
  pack.mcmeta
  assets/islandcraft_equipmentofarrakis/player_animations/cutter_ray_hold.json
```

1. **Options → Resource Packs**, put `cutterraytune` on, and **above** any other pack that animates the player.
2. Edit the file (or export over it from Blockbench), then press **F3 + T**.
3. The animation is looked up each time the pose starts, so put the Cutter Ray away (change slot) and take it out again.

**When you are done, turn the pack off.** A pack left on keeps overriding the mod. If nothing animates, search
`logs/latest.log` for `failed to load animation` (a typing mistake in the JSON) or `No animation` (the name is wrong).

## 4. Keep it

Copy the finished file over `src/main/resources/assets/islandcraft_equipmentofarrakis/player_animations/cutter_ray_hold.json`
and build the mod.

## What else decides the look

- **Punchy** steps aside while the pose is on (through Punchy's public API; see `docs/reports/09-...`).
- **Left click** does nothing and does not swing, so the pose stays as drawn. Right click has no use.
- **The shield shimmer** covers the device and the arms as it covers any held item and PAL-drawn arm.
- **A worm's death view** hides the gear and takes the pose off.
- **Other animation mods** (for example Not Enough Animations) and animation resource packs can pose the same arms.
