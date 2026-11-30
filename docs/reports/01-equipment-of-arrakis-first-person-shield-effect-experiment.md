# Report — Prompt 01 First-person shield effect experiment

Status: partly; the glow is done and seen in a dev client, the arm routes are built, but Punchy and Iris were never run, two results were not seen on screen, and your test has not happened. Tag `equipment-01`.

## What was built

- **A new mod**, `islandcraft_equipmentofarrakis` 0.1.0, built like Weapons of Arrakis (Minecraft 26.1.2, NeoForge 26.1.2.127, All Rights Reserved). No dependency on Curios, Water, Weapons, Punchy or PAL.
- **The hotbar glow**, our own HUD layer drawn from code (no textures, nothing copied). States: up (breathing), hit, dropped, break. Hidden with F1 and in spectator.
- **Client config** `config/islandcraft_equipmentofarrakis-client.toml`: colours, thickness, opacity, pulse, durations, and the test tint.
- **Seven arm methods**, switched by command, plus a separate held-item tint.
- **Commands** `/arrakis-shieldfx on|off|hit|shot|break|arm <method>|arm off|arm list|item on|off|state`, and unbound keys for hit, shot and break.
- One access transformer (vanilla's `ItemInHandRenderer.renderArmWithItem`). No mixins.

| Method | Route | Meant for |
|---|---|---|
| `overlay` | `RenderArmEvent`: an extra glowing layer on vanilla's arm | vanilla arm |
| `tint` | `RenderArmEvent`: cancels, redraws the arm tinted | vanilla arm |
| `hand` | `RenderHandEvent`: cancels, replays vanilla's hand drawing through a tinting collector | vanilla arm |
| `layer` | a render layer on the player model | PAL's first-person model |
| `outline` | vanilla's glowing outline on that model | PAL's first-person model |
| `punchy` | Punchy's public API `armOverlays` | Punchy's arms |
| `punchy-draw` | Punchy's public API `drawOnArm` | Punchy's arms |
| `item on` | held item: same replay as `hand`, or the layer in PAL's pass | the item |

## Confirmed (tested, or read from code or the jar)

**Build and server**
- 14 unit tests pass (9 state timing, 5 glow geometry and motion).
- A dedicated server loaded **the built jar** from `mods`, reached `Done` and stopped.

**One singleplayer dev-client run** (1920×1080, PAL 1.2.10 and Weapons 0.4.0 in the dev folder, no Punchy, no Iris; driven by a temporary harness that is not in the repository). Stills are in `run/stills-prompt-01/` (not committed).
- Glow at GUI scales 2, 3, 4 and Auto, with and without the off-hand slot, in survival with armour. Icons, counts, a durability bar, the selection frame, XP bar and level, hearts, food and armour are all drawn over it.
- Hit: brighter, paler, wider. Dropped: nothing at all. Back by itself. Break: flash, then pieces, then nothing. F1 and spectator: no glow.

| Method | Seen on screen | Logged as drawing, not seen |
|---|---|---|
| `overlay` | empty hand: bright magenta arm | map |
| `tint` | empty hand: crimson-magenta arm | map |
| `hand` | empty hand: bright magenta arm | map |
| `layer` | **nothing** | Weapons block (`palAnimating=yes`) |
| `outline` | Weapons block: magenta outline round the sword | the arm in that pose |
| `item on`, in PAL's pass | Weapons block: blade turns navy (subtle) | |
| `item on`, vanilla hand | **nothing, a bug** (below) | sword, stone block |

- `overlay`, `tint` and `hand` did nothing to a held sword (vanilla draws no arm with one).
- In that window the Weapons block shows **only the blade**; the arm is out of frame. So `layer`'s arm tint has never been seen by anyone.
- In the map stills the view was nearly level and the arms were below the screen.
- **The vanilla item-tint bug:** vanilla's item sheets are fixed buffers, flushed after our layer in the hand pass, so the item painted over it (`RenderBuffers`, `MultiBufferSource.endBatch`). Fixed by replacing the item instead of covering it. **The fix builds but has not been run.**

**Read from source (Minecraft, NeoForge, PAL 1.2.10)**
- The facts in the first answer below.

## Inferred (not verified)

- **Punchy: everything.** I did not open, list or decompile it. The two API methods are written from the wiki and called by name; they have never run against Punchy or a stand-in. If the signatures differ, the log says `could not register`.
- **Iris:** not run. Emissive and outline rendering may look different or vanish under a shader pack.
- The vanilla item-tint fix.
- Config reload without restart: it relies on NeoForge's file watching and reading each value at use. I did not edit the file in a running game. New durations apply from the next trigger.
- The three key mappings and the command text: the dev run called the state and method code directly, not through commands or keys.
- Left-handed (off-hand slot on the right): unit-tested geometry only.
- Movement's climbing arms: from its source only.

## Answers to the prompt's questions

### Which arm routes exist, and which first-person cases does each reach?

- **Vanilla draws an arm only** for an empty main hand and for maps. With a sword, block or other item it draws the item alone; an empty off hand draws nothing.
- **`RenderArmEvent`** fires from `AvatarRenderer.renderRightHand`/`renderLeftHand`, so exactly in those cases.
- **`RenderHandEvent`** fires for each hand before anything is drawn, whatever is held. It carries no arm and no item placing, so using it means drawing the hand again ourselves.
- **Render layers do not run for vanilla's first-person arm.** `renderHand` submits a single model part.
- **PAL's first-person model** is the whole player model drawn by the entity renderer, with head, body and legs hidden. PAL lets only item-in-hand and armour layers run, tested by class. An ordinary layer is skipped; ours is a subclass of the item-in-hand layer so that it passes.
- While PAL animates, it cancels vanilla's hand drawing, so neither event fires.
- **Movement's climbing arms** are world geometry from `SubmitCustomGeometryEvent`, with Movement's own model parts, and it cancels `RenderHandEvent` meanwhile. **No route here reaches them.**

| Case | `overlay` / `tint` / `hand` | `layer` / `outline` | `item on` |
|---|---|---|---|
| Empty hand | yes | no | nothing held |
| Sword, block item (still) | no arm exists | no | yes (vanilla path, fix untested) |
| Map | yes | no | no (map is not tinted) |
| Weapons block, stab | no | yes, if the arm is in frame | yes |
| Movement climb | no | no | no |

A chest piece's sleeve would cover the `layer` tint (it is drawn larger than the arm).

### What can be said about Punchy's arms from public documentation, and what only your test can show?

From https://wiki.punchymod.com/ (home, API, settings, compatibility rules, player rig, FAQ; read through a fetch agent, parts of the long pages only as summaries; the resource-packs page was not read):

- The settings page implies Punchy draws the hands itself while enabled; with **Enable Punchy** off, "the game draws your hands the vanilla way".
- The API documents `armOverlays` (extra layers on its arms), `armTexture` (can tint), `drawOnArm` (an arm event of its own) and `useMinecraftHands` (draws through Minecraft's hand code, so `RenderArmEvent` works).
- Registrations by a mod can be switched off by the player under Punchy → Compatibility → "Mods using Punchy's API".
- The wiki does not say whether Punchy fires `RenderArmEvent` or `RenderHandEvent` normally, how it treats maps or block items, or anything about Iris.

**Only your test can show:** whether `punchy` and `punchy-draw` appear; whether the vanilla-route methods do anything with Punchy on; whether `hand` or `item on` then draws a second pair of hands or items (they cancel and replay vanilla's drawing); and whether a Punchy arm shows with a sword or block in hand.

### Is anything in the glow layout at risk from other HUD mods?

- The glow is registered **below** the hotbar layer, so anything drawn there covers it, and it covers nothing.
- It assumes vanilla's position and size. A mod that moves, widens, doubles or replaces the hotbar would leave the glow where the vanilla one was.
- A mod that cancels the whole HUD hides it.
- Above the hotbar there is little room in survival: only a 2-pixel strip shows between hotbar and XP bar. The sides carry the signal. A mod putting something beside the hotbar would take most of it.
- Vanilla's hotbar attack indicator sits on the right-hand glow while recharging.
- In your instance I know of no mod that moves the hotbar, but I did not run them together.

### What would the real shield need to send to the client to drive these states?

To the wearer only, for first person:

| When | Content |
|---|---|
| Shield raised or lowered | up or off |
| Hit absorbed | a "hit" event |
| Shot drops it | "dropped" and how many ticks; sent again on each shot |
| Break or battery empty | which of the two, since only a break should shatter |
| Join, respawn, dimension change | the current state and ticks left |

Durations that matter to play (the 1 s drop) should come from the server's config; looks (hit pulse, break) stay client-side. Your own shot could be predicted at the click, as the stab is, so the glow does not lag by a round trip. A third-person effect would later need the same sent to players tracking the wearer.

## Numbers

| | |
|---|---|
| Colours | base `#ffb02e`, flash `#ffe9a8` |
| Glow | 7 GUI px (10 at the height of a flash), opacity 0.85 |
| Breathing | 3 s, dipping by 40% |
| Hit | 0.15 s |
| Dropped | 1 s after the last shot |
| Break | 0.6 s, the first 0.12 s a flash |
| Test tint | `#ff20ff` at 0.75 |
| Tests | 14 |
| Jar | 53 kB |

## Surprises, problems, deviations

1. **The test tint is magenta, not amber**, so a yes cannot be mistaken for torchlight. `testColour` changes it.
2. **A selected arm method draws whatever the shield state is**, so a "no" never means "I forgot to raise the shield".
3. **The item-tint fix is unverified.** I kept to one dev-client run.
4. **The item tint is weak on dark items.** It multiplies colour: stone should go clearly magenta, a diamond sword only navy.
5. **Two Punchy API methods were added** beyond what the prompt asked, because the wiki documents them. By name only, no dependency, nothing from the jar.
6. **`layer` and `outline` depend on PAL's internals** (found by name: its first-person flag and, for `layer`, its class filter). A PAL update could break them.
7. `hand` and `item on` cancel `RenderHandEvent` at the lowest priority. A mod listening after us would miss it.
8. A hit while the glow is dropped is ignored. `on` does not cut a drop short. `hit`, `shot` and `break` do nothing during a break.
9. The break's falling pieces are faint and short in stills, and pass behind the XP bar and hearts. Judge it in motion.
10. The folder held an IntelliJ Java template (Kotlin build, nothing committed). I replaced its build files and took `.idea/` out of git; the folder is still on disk.

## How the owner can see it

`IslandCraft-EquipmentOfArrakis-0.1.0.jar` is in ArrakisTest01's `mods`. There was no older Equipment jar. Nothing else there was changed.

Your instance currently has Iris shaders **on** (Solas). Turn shaders **off** for parts 1 to 3. Use a survival world with cheats for `/give`.

### 1. The glow (your normal GUI scale)

| Do | Look for |
|---|---|
| `/arrakis-shieldfx on` | steady amber glow, slow pulse |
| `/arrakis-shieldfx hit` | quick pale flash, then steady |
| `/arrakis-shieldfx shot` (again within a second) | glow out; back 1 s after the last shot |
| `/arrakis-shieldfx break` | flash, falling pieces, nothing |
| hold something in the off hand (F) | glow round that slot too |
| F1 | gone |

Bind the three keys under Controls → Equipment of Arrakis to trigger them while blocking or looking around.

### 2. The arms

`/arrakis-shieldfx arm list`, then `/arrakis-shieldfx arm <method>`, and `/arrakis-shieldfx arm off` when done. Keep `item off` while judging arms.

Cases: map (`/give @s filled_map`, then use it, and look down); block (sword, hold right-click); stab (sneak, which is Left Ctrl for you, + attack); climb (hang on a ledge). If the block shows only the blade, try FOV 110 for `layer` and `outline`.

Answer **yes / no / wrong**. Do the table once with Punchy's **Enable Punchy on** and once with it **off**.

Punchy: ON / OFF

| Method | empty hand | sword | block item | map | Weapons block | Weapons stab | climbing arms |
|---|---|---|---|---|---|---|---|
| `overlay` | | | | | | | |
| `tint` | | | | | | | |
| `hand` | | | | | | | |
| `layer` | | | | | | | |
| `outline` | | | | | | | |
| `punchy` (Punchy on only) | | | | | | | |
| `punchy-draw` (Punchy on only) | | | | | | | |
| `arm off` + `item on` (judge the item) | | | | | | | |

With Punchy on, first check Punchy → Compatibility → "Mods using Punchy's API" has this mod switched on. "Wrong" includes a second arm or item, a flicker, or a tint in the wrong place.

### 3. Shaders

Turn Solas back on and repeat whichever cells were "yes", plus part 1.

### 4. In a fight

Is the glow alone enough to tell whether the shield is up?

### Log lines (`logs\latest.log`)

| Line contains | Means |
|---|---|
| `Equipment of Arrakis loaded` | the mod is in |
| `ShieldFX registered with Punchy's armOverlays` / `drawOnArm` | Punchy accepted us |
| `ShieldFX could not register with Punchy's` / `ShieldFX Punchy … failed` | send me the line |
| `ShieldFX arm method selected:` | your command took |
| `ShieldFX drew method=… hand=… item=… palAnimating=… punchy=…` | that route submitted something; once per combination |
| `ShieldFX state:` | `/arrakis-shieldfx state` |

A `drew` line with nothing visible is itself a result. For `punchy`, the line reads `punchy(layer-handed-over)`: Punchy asked for the layer; only your eyes can say it showed.

## Suggested next steps (IDEA's view)

1. Do part 1 first and answer part 4. If the glow is enough, the arm shimmer is optional polish.
2. If you want a shimmer, pick one route per case from your table; vanilla, PAL and Punchy will likely each need their own.
3. Expect no arm with a sword unless Punchy shows one. A shimmer on the item is then the candidate; it needs a better look than a colour multiply.
4. If climbing arms should shimmer, that belongs in Movement, through a small hook between the two mods.
5. Before the real shield, decide what a hit during a drop does (nothing, here).

## Owner observations (human)
