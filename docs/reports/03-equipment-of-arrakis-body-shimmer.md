# Report — Prompt 03 Body shimmer

Status: partly; the body shimmer works for vanilla's arm, PAL's first-person model and third person in a dev client, but Punchy's arms and shader packs are untested, and a fix for speckling under Sodium has not been seen in the game. Tag `equipment-03`.

## What was built

0.3.0, still client only. The amber wash and pale-gold stripe now go on the player's body as well as on held items. Both are **on by default** and follow the shield state: breathing, pale on hit, gone while dropped, flash then gone on break. The hotbar glow is unchanged.

| Case | Route |
|---|---|
| F5, and anywhere else the player is drawn in the world | a mixin swaps the collector the player is drawn into; every model drawn is drawn once more as shimmer |
| PAL's first-person model (Weapons block, stab) | the same |
| Vanilla's bare arm (empty hand, map) | `RenderArmEvent` |
| Punchy's arms, wash | Punchy's API `armOverlays` |
| Punchy's arms, moving stripe | Punchy's API `drawOnArm`, drawn by us over the arm part |
| Held items | as in 0.2.0 (`shimmer`) |

- **Covered by the mixin route:** skin and its outer layers, armour, trims, elytra, cape, worn heads, an item worn on the head.
- **Left out on purpose:** arrows and bee stingers stuck in you, a parrot on your shoulder, the riptide swirl. Held items are left to the item shimmer, so they get one shimmer, not two.
- **Stripe on a body:** level, travelling **up**, in world height from your feet, so it crosses all limbs together. On a first-person arm it travels up the screen. Same clock and period as the item's stripe.
- **State is looked up per player** (`ShieldControls.stateOf(uuid)`); only the local player has one.
- **One place decides the look of a frame:** `client/shimmer/ShieldShimmer.frame(uuid)`.
- **Shader packs:** separate `[shaderPack]` strengths, used while Iris reports a pack in use, for item and body.
- **Commands:** `/arrakis-shieldfx on|off|hit|shot|break|state`, `body on|off`, `item on|off`.
- **Removed:** the seven arm methods and their magenta config, the tint replay code, and the item methods `glint`, `tint` and `outline`. `outline` had its own code, so keeping it would not have been free.

**Hooks into vanilla**
- **One mixin:** `LivingEntityRendererMixin` modifies the `SubmitNodeCollector` argument of `LivingEntityRenderer.submit`. No event can replace it. It does nothing except for a player with a shield.
- **Access transformer:** the 0.2.0 fields of `ItemStackRenderState` (now without `tintLayers`), plus `RenderType.state` and `RenderSetup.layeringTransform`. `renderArmWithItem` is gone.
- NeoForge: `RegisterRenderStateModifiersEvent`, `RenderArmEvent`, `ModelEvent.ModifyBakingResult`.
- No mixins into other mods. No new dependency; Sodium, Iris, PAL and Punchy are all asked by name.

## Confirmed (tested, or read from code or the jar)

**Build and server**
- 21 unit tests pass (2 new: body stripe, and wash and item coordinates).
- A dedicated server loaded the built 0.3.0 jar, reached `Done` and stopped.

**One dev-client run**, shaders off, 1920×1080, with PAL 1.2.10, Weapons 0.4.0, Sodium 0.9.2 and Iris 1.11.4. No Punchy, no Movement. A temporary harness (not in the repository) drove it. Stills are in `run/stills-prompt-03/`, not committed. **The run was made before the speckle fix.**

| Case | Seen |
|---|---|
| Empty hand | yes; clearly different from the `body off` still |
| Map | yes, both arms |
| Weapons block | blade only at FOV 70; at FOV 110 the arm is in view and shimmers |
| Weapons block with iron chestplate | armour sleeve shimmers |
| Weapons stab with iron chestplate | armour sleeve shimmers; a bare arm in the stab was not captured |
| F5 back and front, no armour | yes, skin and outer layers; stripe in a different place between stills |
| F5 back and front, four armour pieces | yes |
| Carved pumpkin, skeleton skull, leather chestplate | yes |
| Elytra | logged as drawn; only partly visible in the stills |
| Hit, dropped, break, after break | pale; plain; flash; plain |
| Invisible with armour | armour shimmers, nothing else |
| Invisible without armour; spectator | nothing |
| Armour stand with armour, mannequin | plain |
| Inventory picture (first person and F5), hotbar | plain |

- No double shimmer on held shield or trident: the body route logged no shield or trident model.
- **Speckling found:** fine hatching on parts of arms and armour. Sodium's own log line named the cause: our vertex consumer did not take its optimised path, so its positions differed very slightly from the original's and the exact depth test failed on some pixels.
- **Speckle fix, checked outside the game:** the consumer now also implements Sodium's `VertexBufferWriter`. In a plain JVM, Sodium 0.9.2's real classes accepted it, and positions written by Sodium's own vertex writer arrived identical.

**Read from Punchy's public wiki**
- The facts in the second answer below.

## Inferred (not verified)

- **That the speckling is gone in the game.** If the game's class loading refuses the writer, the log says so and the old behaviour remains.
- That the same cause made the trident banding in 0.2.0.
- **Punchy: everything.** In particular whether its arm accepts our stripe.
- **Shader packs:** the look, and whether the stronger `[shaderPack]` values suit Solas. They are an estimate.
- Cape (the dev account has none), armour trims, player skins other than the dev default, left-handed play.
- Not Enough Animations, which is in your instance, with any of this.
- Another mod's worn things: covered if drawn as models, not if drawn as bare geometry.
- Fabulous graphics.
- The command text: the run called the code directly.

## Answers to the prompt's questions

### Which route draws each case, and which cases are not covered?

The routes are in the table under "What was built".

**Not covered**
- **Armour on Punchy's arms.** Punchy draws it after our hook and offers no hook for its model. With a chestplate on, expect the armour over the shimmer, so possibly **no visible shimmer on Punchy's arms**.
- Vanilla's bare arm shows no armour, so there is none to cover.
- The map's own surface (bare geometry).
- Movement's climbing arms.
- Anything another mod draws on the player as bare geometry or its own block model.
- Spectators and invisible bodies, deliberately.

**Old routes kept:** Punchy's, because nothing could be proven there. They are the two API calls that showed in your 0.1.0 test, now amber. Vanilla's and PAL's old routes are replaced.

### What does Punchy's API allow for a moving stripe?

From https://wiki.punchymod.com/ (home, API, player rig; read through a fetch agent, the last fifth of the API page only as a summary):

- `armOverlays`: layers of a texture with an ARGB tint, optionally full bright, asked every frame, at most eight an arm. **No texture coordinates or scrolling**, so it carries a breathing, flashing wash but no moving stripe.
- `drawOnArm`: once a frame per arm, giving the posed arm part and a `SubmitNodeCollector`, after its layers and **before its flames and armour**. From 1.21.5 the sleeve is part of the arm part.
- So the stripe is drawn by us through `drawOnArm`. The wiki shows only `submitModelPart` on that collector; **custom geometry, which the stripe needs, is not mentioned**. If it does not show, the wash from `armOverlays` remains, and `punchyStripe = false` turns the attempt off.
- Players can switch a mod's registrations off under Punchy → Compatibility → "Mods using Punchy's API".

### What would Movement need from Equipment to shimmer its climbing arms?

One call, **not built**, made right after Movement submits each arm:

```java
// …equipmentofarrakis.api.ShieldShimmerApi
/** Draws the local player's shimmer over a model part just submitted with this pose. Does nothing without a shield up. */
public static void drawOver(OrderedSubmitNodeCollector out, PoseStack poseStack, ModelPart part);
```

- It would wrap what `BodyShimmer.vanillaArm` already does: `ShieldShimmer.frame`, the body stripe and `ShimmerDraw.part`.
- Movement must pass the **same pose and part** it drew, as a model part, so the depths match.
- Movement calls it only when Equipment is loaded; no hard dependency either way.
- If Movement draws its arms some other way than as model parts, it needs a colour call instead and gets no moving stripe.

## Numbers

| | Normal | Shader pack in use |
|---|---|---|
| Wash (`washOpacity`) | 0.3 | 0.55 |
| Stripe (`stripeOpacity`) | 0.85 | 0.85 |
| Hit and break flash (`flashOpacity`) | 0.7 | 0.9 |

| | |
|---|---|
| Colours | wash `#ffb02e`, stripe `#ffe9a8` |
| `[body]` | `stripeDirection` up, `sweepSeconds` 1.6, `stripeSpacing` 1.2 blocks (0.75 blocks a second), `punchyStripe` true |
| `[item]` | unchanged from 0.2.0 |
| Breathing | 3 s, dipping by 40% |
| Hit, dropped, break | 0.15 s, 1 s, 0.6 s |
| Tests | 21 |

## Surprises, problems, deviations

1. **The speckle fix came after the one allowed dev run**, so it has not been seen on screen. I did not run the client again.
2. The fix reads Sodium's vertex block (positions first, by the format's size). A future Sodium could change that interface.
3. Under PAL's block at normal FOV only the blade is in view, so the arm shimmer is seen there only at a wide FOV.
4. The access transformer in 0.2.0 listed every item field twice; fixed.
5. The old `[arm]` section in your client config is no longer used.
6. Everything drawn on the shielded player is drawn two more times (wash and stripe). The cost was not measured.

## How the owner can see it

`IslandCraft-EquipmentOfArrakis-0.3.0.jar` is in ArrakisTest01's `mods`; 0.2.0 was removed. Nothing else there was changed. The shield is off when the game starts.

```
/arrakis-shieldfx on
/arrakis-shieldfx hit
/arrakis-shieldfx shot
/arrakis-shieldfx break
/arrakis-shieldfx body off      (and body on)
/arrakis-shieldfx item off      (and item on)
/arrakis-shieldfx state
/give @s diamond_chestplate
```

Start with **shaders off**. Answer **yes / no / wrong**; "wrong" includes speckles, a box floating round a limb, or flicker.

| Case | Shaders off | Solas on |
|---|---|---|
| Punchy on, empty hand | | |
| Punchy on, sword | | |
| Punchy on, block item | | |
| Punchy on: does the stripe **move**? | | |
| Punchy on, wearing a chestplate | | |
| Punchy off, empty hand | | |
| Weapons block (hold right-click) | | |
| Weapons stab (Left Ctrl + attack) | | |
| F5 back, no armour | | |
| F5 front, no armour | | |
| F5 back, with armour | | |
| F5 front, with armour | | |
| Fine speckling anywhere? (**should be no**) | | |
| Inventory picture (**must be no**) | | |

"Punchy off" is Punchy's **Enable Punchy** setting. For Solas, tune `washOpacity`, `stripeOpacity` and `flashOpacity` under `[shaderPack]` in `config\islandcraft_equipmentofarrakis-client.toml`.

### Log lines (`logs\latest.log`)

| Line contains | Means |
|---|---|
| `ShieldFX: drawing the shimmer through Sodium's vertex writer` | the speckle fix is in use |
| `could not use Sodium's vertex writer` | it is not; send me the line |
| `ShimmerConsumer does not support optimized vertex writing` or `$Proxy` in a Sodium warning | send me the line |
| `ShieldFX registered with Punchy's armOverlays` / `drawOnArm` | Punchy accepted us |
| `ShieldFX body drew route=punchy-wash(layer-handed-over)` | Punchy took the wash |
| `ShieldFX body drew route=punchy-stripe` | the stripe was submitted; only your eyes say it showed |
| `ShieldFX Punchy drawOnArm failed` | send me the line |
| `ShieldFX body drew route=first-person-arm` / `pal-first-person` / `player-model` | which route drew |
| `ShieldFX item drew` | the item shimmer drew |

If the game crashes with the shimmer up, send the newest file in `crash-reports`.

## Suggested next steps (IDEA's view)

1. Check for speckles first; it is the one change made after testing.
2. If Punchy's armour hides the shimmer on its arms, decide whether that matters. The glow and the item still show.
3. If the Punchy stripe does not show, accept the wash and delete the stripe attempt.
4. Tune the shader strengths with Solas, then settle them.
5. Next: the call for Movement, then the server-driven state for other players.

## Owner observations (human)
