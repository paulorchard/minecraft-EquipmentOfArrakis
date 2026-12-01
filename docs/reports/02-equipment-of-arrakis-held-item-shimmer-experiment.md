# Report — Prompt 02 Held item shimmer experiment

Status: done; the owner reports that all tests pass in their setup, with `shimmer` seen with Punchy and the Solas shader pack, though fainter under Solas. Tag `equipment-02` (the code; this report has later commits).

## What was built

0.2.0, still client only. Four item methods, switched by `/arrakis-shieldfx item <method>|off|list` (replacing `item on|off`). All follow the shield state: up (breathing with the glow), hit, dropped, break.

| Method | What it does | Reaches |
|---|---|---|
| `shimmer` | **the intended look**: an amber wash plus a pale-gold stripe sweeping along the item, alpha blended | every path that submits the item's render state |
| `glint` | our texture through vanilla's glint pipeline (additive); the same layer as `shimmer` | the same |
| `tint` | 0.1.0's multiply tint, now following the shield state | vanilla hand (replayed) and PAL's model; not F5 |
| `outline` | amber outline | F5 and PAL's model only |

- Applies to the local player's two hands, first and third person. Not to GUI icons, the inventory picture, frames, dropped items or others' items.
- Item tag `islandcraft_equipmentofarrakis:no_shield_shimmer`, empty.
- New `[item]` client config. Colours and breathing come from `[glow]`.
- Arm methods and glow unchanged; an arm method and an item method can be on together.
- Our own two textures, generated for this. No mixins. No new dependency.

**Hooks into vanilla**
- NeoForge's `ModelEvent.ModifyBakingResult` wraps every item model.
- Access transformer: `ItemStackRenderState.activeLayerCount` and `layers`; `LayerRenderState.quads`, `tintLayers`, `itemTransform`, `localTransform`, `specialRenderer`, `argumentForSpecialRendering`, `particleMaterial`.
- One custom render pipeline (vanilla's `position_tex_color` shader) and two render types with fixed buffers.

## Confirmed (tested, or read from code or the jar)

**Build and server**
- 19 unit tests pass (5 new: shimmer look and sweep).
- A dedicated server loaded the built 0.2.0 jar, reached `Done` and stopped.

**Dev client, 1920×1080, PAL 1.2.10, Weapons 0.4.0, Sodium 0.9.2, Iris 1.11.4 with shaders off.** No Punchy, no Movement. A temporary harness (not in the repository) drove it. Stills are in `run/stills-prompt-02/`, not committed.

| Case | `shimmer` | `glint` | `tint` | `outline` |
|---|---|---|---|---|
| Diamond sword, stone, wooden pickaxe, shield | yes | yes (fainter) | darkens; weak | not in vanilla first person |
| Trident | yes | logged, not examined | logged, not examined | not in vanilla first person |
| Enchanted sword | yes, own glint kept | not examined | not examined | — |
| Off hand (shield, torch) | yes | not run | not run | — |
| Weapons block (PAL) | yes, blade only in view | logged, not visible | logged, not visible | yes |
| F5 | yes | yes, partial | not reached by design | yes, very clear |
| First-person map | **no** | no | logged, not examined | no |
| Weapons stab | **not seen** (no item in the still) | not run | not run | not run |

- **Stays plain** with `shimmer` on: hotbar icons, inventory slots, the inventory's player picture (first person and F5), a dropped sword, a framed sword, a sword held by an armour stand.
- The tagged item (a feather, added to the tag for the run) stayed plain under `shimmer`.
- States with `shimmer`: stripe moving while up, whole item pale on hit, plain while dropped, back, pale flash on break, then plain.
- Arm method `hand` together with `shimmer` worked.
- The wash and stripe spacing were raised after the first stills (shield and sword were too faint), and `glint` brightened. The retaken stills cover sword, stone, wooden pickaxe and shield in both, and trident in `shimmer`.

**Shaders: could not be tested**
- The dev client crashed (`IllegalStateException: Missing sampler Sampler1`) as soon as a shader pack was in use, with Solas 3.9 and with Complementary Reimagined 5.10.
- It crashed the same way **with Equipment not loaded at all**, so it is not this mod's doing in that folder.
- Your instance's log shows Solas in use today on the same NeoForge, with no crash report. I did not find the difference.
- Retried later at the owner's request, nothing else playing: the same crash with Solas, both with PAL and Weapons present and with only Sodium and Iris.
- The owner, watching, noticed the crash around the shield and trident. In the log of the Solas retry with PAL and Weapons, `glint` was selected and the shield was the last item switched to when the shaders came on; the trident had not been switched to under `glint`. The first run crashed with an empty hand and a torch in the off hand, so I cannot tie the crash to one item.
- Iris accepted the `shimmer` pipeline at startup (`shimmer pipeline given to Iris`). Whether it then draws under a pack is unknown.

**The owner's test, in ArrakisTest01 (added afterwards)**
- The owner reports that it works well with their mod setup and that all tests pass. Which method and look they want, and whether glow plus item is enough, are not yet stated.
- Their stills (instance `screenshots`, 22.43–22.48; Punchy and Solas in the logs) show the shimmer on an iron sword in F5 and first person, on a shield and on a trident, with shaders on and off, and together with the `punchy` arm method.
- Logs, with Punchy present: **Punchy's first-person item is drawn from a third-person-context render state** (`drew … context=third_person_right_hand … camera=first`), including while PAL is animating. The route reaches it with no Punchy method.
- Logs, with Solas on: `shimmer`, `glint` and `outline` were drawn and there is no crash report. `tint` was logged only with shaders off.
- **Under Solas the amber is much fainter**: compare the trident at 22.44.16 (shaders off) and 22.44.20 (on), where mostly the pale stripe is left.
- The logs show Punchy loaded in every session; they cannot show whether its **Enable Punchy** setting was also tried off.

**Read from source**
- The facts in the first answer below.

## Inferred (not verified)

- **Why Solas weakens the amber**, and how other shader packs treat it.
- `outline` under Punchy: its third-person context lets it through the first-person gate, and it was logged as drawn, but I have no still of how it looks.
- Fabulous graphics: translucent items may not match, since our layer draws to the main target.
- Config reload without restart (same mechanism as before; not edited in a running game).
- The command text: the run called the code directly, not through commands.
- Left-handed play; items with several layers or custom renderers from other mods; banners on shields.

## Answers to the prompt's questions

### Does the render-state idea work, and which paths does it reach?

**Yes, with one correction to the idea.** The glint itself cannot be extended: it is a `FoilType` enum (`NONE`, `STANDARD`, `SPECIAL`) on each layer, carried to a fixed choice of render type. Tint layers only recolour quads a model already marks as tintable. What does travel is **a whole extra layer**.

- **Carried how:** `ItemStackRenderState` holds a list of layers, each with quads or a `SpecialModelRenderer`, its placing, tints and foil type. We add one layer per original layer, with the same placing and our renderer. Whoever submits the state submits ours.
- **Where a mod can add:** while the item's model fills the state in. NeoForge has no event at the resolve step itself, but lets a mod wrap the baked item models, which comes to the same.
- **Does it know who and where:** yes. `ItemModel.update` receives the `ItemDisplayContext` and the `ItemOwner`. `ItemInHandRenderer.renderItem` passes the player and a first-person context; `ArmedEntityRenderState` passes the entity and a third-person context.
- **Caching and leaks:** `updateForTopItem` clears the state before every fill, and vanilla's first-person hand makes a new state each time. We copy the quad list and never alter the baked model. The GUI caches icons by a model identity, and we add nothing in GUI contexts. The inventory's player picture **would** have leaked (it uses third-person contexts), so nothing is added while a screen or the HUD is being laid out.
- **Drawing it:** like the glint, at depth `EQUAL`, so only the item's own pixels take it. That needs it to be drawn after the item, so our render types have fixed buffers registered after vanilla's item sheets.

| Path | Reached |
|---|---|
| Vanilla first person | yes (seen) |
| PAL's first-person model | yes (seen) |
| Third person, F5 | yes (seen) |
| Vanilla first-person map | no: it is drawn as bare geometry, not as an item |
| Movement climbing arms | no item is drawn then |
| Punchy first person | yes (owner's stills and logs); it uses a third-person context |
| A mod that reads an item's quads or textures and draws them itself | no |

### Punchy's public wiki

- The wiki does not say whether Punchy draws items through Minecraft's render state, or mentions the glint.
- It documents item hooks, including `drawItem` ("Before Punchy! draws a held item", with pose, sink, light and overlay; returning false decorates it), `heldItemLook` and `leaveItemsToMinecraft`.
- It says third person "looks the way Minecraft draws it", and `keepItemUseVisuals` concerns item model properties, which suggests that Punchy resolves ordinary item models.

**No Punchy item method was added**: the general route can reasonably be expected to reach it. If your test says otherwise, the log says why (see below), and `drawItem` is the hook to use. Sources: wiki.punchymod.com root, API, item physics, compatibility rules, player rig and FAQ, read through a fetch agent; long pages only partly verbatim. Resource packs and settings pages were not read this time.

### What would a mod with fully custom item or arm drawing have to do?

If it submits the item's `ItemStackRenderState`, nothing. Otherwise it needs to ask us. The smallest call, **not built**:

```java
// …equipmentofarrakis.api.ShieldShimmer
/** ARGB of the local player's shield shimmer this frame; alpha 0 when there is none. */
public static int localColour();
```

Colour and strength already carry the pulse, hit, drop and break. The caller draws its own geometry a second time with that colour. **Movement's climbing arms** would do this in Movement, calling it only when Equipment is present; they would get the pulse but not the moving stripe.

### What would other players need synced to see this on someone else's item?

- Per player, to everyone tracking them: shield up or off, hit events, "dropped for N ticks" (resent per shot), break.
- The current state when tracking starts, and on join, respawn and dimension change.
- Each client would then keep a `ShieldState` per player id, and the item layer would look up the owner's instead of testing for the local player. The item needs nothing extra: held items are already synced.

## Numbers

| | |
|---|---|
| Colours | wash `#ffb02e`, stripe `#ffe9a8` (from `[glow]`) |
| `washOpacity` | 0.3 |
| `stripeOpacity` | 0.85 |
| `flashOpacity` | 0.7 |
| `sweepSeconds` | 1.6 |
| `stripeSpacing` | 1.2 item widths |
| Breathing | 3 s, dipping by 40%, in step with the glow |
| Hit, dropped, break | 0.15 s, 1 s, 0.6 s (first 0.12 s full flash, then 50 ms flicker) |
| Tests | 19 |
| Jar | 90 kB |

## Surprises, problems, deviations

1. **The dev client cannot run shader packs** (above), though the owner's instance can.
2. **More than one dev-client run:** one full run, which crashed when it turned shaders on; one that crashed at load with shaders still on; one without our mod to place the blame; one with the second shader pack, which also supplied the retaken stills.
3. A safety check refused one command because it cleared old crash reports with a wildcard. I did not delete them; they are in the git-ignored `run/crash-reports/`.
4. **No first-person map shimmer.** It would need a mixin into vanilla's map drawing; not cheap enough for this question.
5. The `glint` method ignores the configured colours (they are in its texture) and is scaled by the "Glint Strength" accessibility setting.
6. `shimmer` switches itself off under a shader pack only if Iris refused the pipeline at startup.
7. The trident shows faint banding on its shaft.
8. Every item model is wrapped. A mod that checks an item model's exact class would see our wrapper.
9. The spyglass held to the eye (a head context) does not shimmer.
10. A mod passing no owner with a first-person context is treated as the local player, in case an animator does that.

## How the owner can see it

`IslandCraft-EquipmentOfArrakis-0.2.0.jar` is in ArrakisTest01's `mods`; 0.1.0 was removed. Nothing else changed.

**Turn Iris shaders off first** (Solas is on). Then `/arrakis-shieldfx on`, `/arrakis-shieldfx arm off`, and for each method:

`/arrakis-shieldfx item shimmer` · `item glint` · `item tint` · `item outline` · `item off`

Cases: sword; block; flat item (a stick); shield or trident; empty off hand (nothing should appear there); Weapons block (hold right-click); stab (Left Ctrl + attack); F5; hotbar icon (**must be no**); dropped item (Q, **must be no**).

Answer **yes / no / wrong**. Do it with Punchy's **Enable Punchy on**, then **off**.

Punchy: ON / OFF

| Method | sword | block | flat item | shield / trident | empty off hand | Weapons block | Weapons stab | F5 | hotbar icon | dropped |
|---|---|---|---|---|---|---|---|---|---|---|
| `shimmer` | | | | | | | | | | |
| `glint` | | | | | | | | | | |
| `tint` | | | | | | | | | | |
| `outline` | | | | | | | | | | |

Then try `/arrakis-shieldfx hit`, `shot` and `break` with your favourite method.

**Shaders:** select `item off`, turn Solas on, check the game is steady, then try each method. If the game crashes, send the newest file in `crash-reports`.

**Then:** which method and look do you want, and is glow plus item enough without an arm effect?

### Log lines (`logs\latest.log`)

| Line contains | Means |
|---|---|
| `ShieldFX item method selected:` | your command took |
| `ShieldFX item attached method=… context=… owner=…` | a layer went into an item's render state |
| `ShieldFX item drew method=… hand=… item=… context=… owner=… camera=… palAnimating=… punchy=…` | that layer was drawn; once per combination |
| `ShieldFX item: shimmer pipeline given to Iris` / `Iris did not take` | startup, under Iris |

**If nothing shows with Punchy on**, look for lines with `context=first_person_…` after selecting a method:
- `drew`: it was drawn but is not visible (or Punchy draws over it);
- only `attached`: Punchy builds the state but draws the item its own way;
- neither: Punchy asks for the item some other way.

## Suggested next steps (IDEA's view)

1. Choose the method and look. `shimmer` is the one with the intended look on every path seen.
2. Raise `washOpacity` with Solas on and see whether the amber comes back; if it then looks too strong without shaders, use a second value under a shader pack.
3. Keep the hotbar glow as the reliable signal. The item is empty-handed at times, and no method covers that.
4. If glow plus item is enough, drop the arm methods and the `tint` replay code, which only exists for them and 0.1.0.
5. No Punchy item method is needed.
6. Add the colour call for Movement only when the real shield exists.

## Owner observations (human)
