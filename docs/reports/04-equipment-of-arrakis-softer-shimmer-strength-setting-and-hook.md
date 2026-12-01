# Report — Prompt 04 Softer shimmer, strength setting and hook

Status: partly; the softer defaults, the strength setting and the API are done and seen working in a dev client, but whether the new armour hook catches Punchy's armour is unknown until the owner runs it. Tag `equipment-04`.

## What was built

0.4.0, still client only. Colours, timing, stripe direction and coverage are unchanged.

1. **Softer defaults** (table under Numbers). Body shares the item's three strengths.
2. **"Shield effect strength"**, 25 to 150 percent, default 100, key `effectStrength` at the top of the client config. It multiplies wash, stripe and flash after everything else, so it covers items and body, both shader modes and every route, Punchy's wash and stripe included. Results are kept within 0 to 1. The hotbar glow does not use it.
   - Reached through **Mods → IslandCraft - Equipment of Arrakis → Config → Client Settings**, NeoForge's own screen. It gives a **real slider** for this range, so there is no custom screen. The slider shows the bare number; the tooltip says it is a percentage.
   - It applies while the slider moves; closing the screen saves it. Every other key now has a readable name on that screen.
3. **API** for other mods: `api/ShieldShimmerApi.wrap(SubmitNodeCollector)`, documented in `docs/api.md`.
4. **Armour hook experiment**, on by default, switch `[body] firstPersonArmour`.

**New vanilla mixins** (no new access transformer, no mixins into other mods)

| Mixin | Does |
|---|---|
| `EquipmentLayerRendererMixin` | `@ModifyVariable` on the collector of `EquipmentLayerRenderer.renderLayers` (the longest overload) |
| `GameRendererMixin` | `@WrapMethod` on `renderItemInHand`: marks the first-person hand pass |
| `ItemInHandRendererMixin` | `@WrapMethod` on `renderHandsWithItems`: the same mark, for a shader loader that draws the hands without `GameRenderer` |

`LivingEntityRendererMixin` is as before. `WrapMethod` is MixinExtras, which NeoForge ships. The whole method is wrapped so that another mod cancelling it cannot leave the mark set.

**When the hook adds a shimmer:** only inside the hand pass; only for a stack equal to one of the four armour pieces the local player wears; never into a collector that already shimmers (the F5 body's, or one from the API); and only while the shield is up and body shimmer is on. Mobs, stands, other players and the inventory picture are drawn outside the hand pass.

## Confirmed (tested, or read from code or the jar)

**Build and server**
- 25 unit tests pass (4 new: strength factor, clamping, the lowest setting still visible).
- A dedicated server loaded the built 0.4.0 jar, reached `Done` and stopped.

**One dev-client run**, shaders off, 1920×1080, with Sodium 0.9.2 and Iris 1.11.4. No Punchy, PAL or Weapons. A temporary harness (not in the repository) drove it. Stills are in `run/stills-prompt-04/`, not committed.

| Case | Result |
|---|---|
| All mixins | applied, no errors |
| Config screen factory | registered; the screen shows "Shield effect strength" with a slider |
| Strength 25, 100, 150 on a held sword and in F5 with armour | visibly different, no restart. At 25 it is faint |
| Hotbar glow in those stills | unchanged to the eye |
| API, bare arm plus trimmed chestplate (two arms, drawn as Movement draws them) | arm and armour shimmer, smooth |
| API, dyed trimmed leather; bare arm only | shimmer |
| API, hit; dropped; body off | pale; plain; plain |
| API, invisible: with armour; without | armour shimmers; nothing |
| Inventory picture | plain |
| F5 with armour | looks single; the log shows no armour-hook route there |
| Speckling | none in the enlarged stills |
| Hook, chest armour worn and nothing drawing it in hand | logged `has NOT run` |
| Hook, armour drawn in the hand pass by the harness, copy of the worn stack | logged `ran … shimmer added` |
| Hook, a stack not worn; body off | logged `ran … no shimmer added` |

**Instance config** (`ArrakisTest01`). Backed up as `islandcraft_equipmentofarrakis-client.toml.backup-before-0.4.0`. All six keys still held their old defaults and all six were updated; **you had changed none**. The `[arm]` section was already gone.

**Read from code**
- NeoForge's screen makes a slider for a whole number whose range is under 256, and setting a value changes what is read at once.
- Vanilla draws no armour on first-person arms, so without another mod the hook adds nothing.

## Inferred (not verified)

- **Everything about Punchy.** Whether its armour goes through vanilla's renderer at all, and during the hand pass.
- **The hook's shimmer on screen.** The harness placed its test armour behind the hand camera, so those stills are empty. The log shows the hook ran and wrapped the drawing, and it uses the same collector that was seen working for the API.
- **Shader packs**, including whether the new values suit Solas, and the hand pass as Iris runs it.
- The config screen reached by clicking through the mod list: the run opened the section screen directly and checked only that the factory is registered. The slider was not dragged by hand.
- Movement itself calling the API, and the Gradle lines in `docs/api.md`.
- PAL, Weapons and Not Enough Animations with 0.4.0.

## Answers to the prompt's questions

### Which API shape did you choose, and what should the Movement prompt say?

**The collector wrapper**, not `drawOver(collector, pose, part)`.
- One call covers the bare arm **and** the armour, with its layers, dye, glint and trim, because `renderLayers` draws into whatever collector it is given. `drawOver` covers one model part; armour would need Movement to repeat vanilla's layering and depth offset.
- Movement changes one variable, not two drawing paths.
- The shimmer takes its geometry from Movement's own submission, so the two cannot drift apart.
- Its cost: everything drawn as a model through it shimmers, so only arms may go through it.

Suggested text for the Movement prompt:

> Put Equipment of Arrakis's shield shimmer on the first-person climbing arms. Follow `EquipmentOfArrakis/docs/api.md`. Copy `IslandCraft-EquipmentOfArrakis-0.4.0.jar` to `libs/`, add it as `compileOnly`, and declare an optional, client-side dependency with version range `[0.4.0,)`. Add the guarded bridge class from that document; no other class may mention Equipment's API. In `client/ArmRenderer.submit`, wrap `event.getSubmitNodeCollector()` once, before the loop, and use the result both for `submitModelPart` and for `submitArmour`. Keep the pose, order and render types unchanged. Nothing else changes. Movement must start and climb as before without Equipment installed.

### Did the vanilla armour hook run with Punchy, and what does it cover?

**Not known yet.** Punchy runs only in your instance. The log answers it:

- `ShieldFX armour hook ran in the first-person hand pass (punchy=present): shimmer added` — it works.
- `… (punchy=present): no shimmer added` — Punchy uses vanilla, but with a stack that is not equal to the worn one, or body shimmer is off.
- `ShieldFX armour hook has NOT run in the first-person hand pass (punchy=present)` — about 300 hand frames with a chest piece on and the shield up, and nothing. **Then Punchy does not go through vanilla there.** The hook should be removed (or `firstPersonArmour = false`), and the armour stays untinted.

If it works, it covers whatever is drawn through `renderLayers` in the hand pass: base layers, dye, glint and trim of the worn pieces. It does not cover armour drawn any other way.

### Is anything drawn twice anywhere?

Not in anything seen. By case:
- **F5 body:** its armour is drawn into the shimmering collector outside the hand pass; the hook leaves it alone.
- **API arms:** already a shimmering collector; the hook leaves it alone.
- **Layers, trim, glint:** one shimmer per model and pose.
- **Punchy stripe and wash:** on the skin, under the armour, so hidden where the armour shimmers.
- **Possible, unverified:** if something calls vanilla's armour drawing twice in separate calls for the same arm, the hook shimmers both, which would look stronger. Look for armour brighter than the arm beside it.

## Numbers

| | Normal, was → now | Shader pack, was → now |
|---|---|---|
| `washOpacity` | 0.3 → 0.22 | 0.55 → 0.28 |
| `stripeOpacity` | 0.85 → 0.6 | 0.85 → 0.43 |
| `flashOpacity` | 0.7 → 0.55 | 0.9 → 0.5 |

| At strength | 25 | 100 | 150 |
|---|---|---|---|
| Wash, normal | 0.055 | 0.22 | 0.33 |
| Stripe, normal | 0.15 | 0.6 | 0.9 |
| Wash, shader pack | 0.07 | 0.28 | 0.42 |
| Stripe, shader pack | 0.11 | 0.43 | 0.65 |

Wash and stripe also dip by up to 40% as they breathe. Tests: 25.

## Surprises, problems, deviations

1. **The stripe still goes to full strength at a hit or break** (times the setting). No key governs it and I did not change it, as timing and behaviour stay. If the flashes still burn out under Solas, that is why.
2. **At 25 the shield is faint**, especially the wash. Judge whether the minimum should be higher.
3. **A correction to report 03:** it said the stripe on a first-person arm travels up the screen. Reading vanilla's hand pass, the poses are in world-aligned space, so it travels up in the world; the two match only when looking level. Behaviour is unchanged.
4. The hook compares stacks by equality, not identity, because vanilla itself often draws a copy of what is worn.
5. A mod that wraps our collector in its own and then draws armour in the hand pass would get two shimmers. None is known to.
6. The section names on the config screen are new text; one was shortened to fit after the run.

## How the owner can see it

`IslandCraft-EquipmentOfArrakis-0.4.0.jar` is in ArrakisTest01's `mods`; 0.3.0 was removed. Answer **yes / no / wrong**.

| Step | Shaders off | Solas on |
|---|---|---|
| `/arrakis-shieldfx on`, hold a sword, then F5: softer than before, and still clearly there? | | |
| `/arrakis-shieldfx hit` and `break`: not burnt out? | | |
| Esc → Mods → Equipment of Arrakis → Config → Client Settings: is there a "Shield effect strength" slider? | | |
| Set 25, Done, look. Then 100. Then 150. Three visibly different, no restart? | | |
| Hotbar glow the same at 25 and 150? | | |
| **Punchy on**, `/give @s diamond_chestplate` and wear it, empty hand: does the **arm armour** shimmer? | | |
| Same with a leather chestplate (below) | | |
| Same with the trimmed chestplate (below) | | |
| Armour on the arm no brighter than the bare arm (no double shimmer)? | | |
| F5 with armour: a single shimmer as before? | | |
| Inventory picture plain (**must be yes**) | | |

```
/arrakis-shieldfx on
/give @s diamond_chestplate
/give @s leather_chestplate[dyed_color=3355647]
/give @s diamond_chestplate[trim={material:"minecraft:gold",pattern:"minecraft:silence"}]
/arrakis-shieldfx state
```

To try the armour hook again after changing something: `/arrakis-shieldfx body off`, then `body on`; the log lines are written afresh.

**Log lines** (`logs\latest.log`)

| Line contains | Means |
|---|---|
| `armour hook ran in the first-person hand pass (punchy=present): shimmer added` | it works |
| `armour hook ran … no shimmer added` | send me the line |
| `armour hook has NOT run in the first-person hand pass (punchy=present)` | Punchy does not use vanilla there |
| `body drew route=armour-hook` | the hook's shimmer was submitted |
| `Mixin apply` with `islandcraft_equipmentofarrakis` | send me the lines around it |

## Suggested next steps (IDEA's view)

1. Run the Punchy chestplate test. If the log says `has NOT run`, have the hook and its three mixins removed and accept untinted armour.
2. Settle the strengths, and say whether the hit and break stripe should get its own limit.
3. Then the Movement prompt above.
4. After that, the server-driven state for other players.

## Owner observations (human)
