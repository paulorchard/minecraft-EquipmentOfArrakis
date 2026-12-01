# Report — Prompt 05 Worm attack shield break and vanish

Status: done, with two paths left to the owner: release alive after the death camera, and `hunt stop` during the slowdown, with real Worms (Worms' `nokill` does not work). Tag `equipment-05`.

## What was built

0.5.0, still client only.

1. **Shield shatters at zero speed.** When the freeze modifier reaches -1, a shield that is up, hit or dropped breaks with the existing break effect, once per freeze. While held it cannot be raised; `/arrakis-shieldfx on` says "The shield cannot be raised: you are held at zero speed". Released alive, it stays off. Any death turns it off.
2. **HUD and gear vanish with the death camera.** While the camera entity is the death camera: every GUI layer but `minecraft:chat` is cancelled; first-person hands and arms are not drawn; your own held items, armour, head item, cape, wings, stuck arrows and stingers, shoulder parrots and shimmer are not drawn. Once you are invisible, your player is not drawn at all, which also removes what other mods add through the player renderer. All of it is decided from the current camera entity every time; nothing is remembered.
3. **Other players** who are invisible and at -1 have no held or worn things drawn. An invisibility potion alone is untouched.
4. **Armour hook removed:** its three mixins, `FirstPersonArmour` and the `firstPersonArmour` key. The API and `docs/api.md` stay.

New client key `[wormAttack] hideBody` (default false), on the config screen as "Hide body in death view".

The two Worms ids are in `core/WormSignals.java` and documented in `docs/worms.md`. Rules are in `core/WormRules.java` and `core/ShieldState.java`, free of engine classes.

**Mixins and access transformers:** none new. `LivingEntityRendererMixin` is the only mixin left. Everything new uses NeoForge events: `ClientTickEvent`, `RenderGuiLayerEvent.Pre`, `RenderHandEvent`, `RenderArmEvent`, `RenderPlayerEvent.Pre`, `ClientPlayerNetworkEvent.Clone` and a render state modifier.

## Confirmed (tested, or read from code or the jar)

**Build and server**
- 33 unit tests pass (8 new).
- A dedicated server without Worms loaded the 0.5.0 jar, reached `Done` and stopped.

**One dev-client run**, shaders off, with Sodium, Iris, GeckoLib and the Worms jar from ArrakisTest01. A temporary harness (not in the repository) drove it on a built sand floor. Stills are in `run/stills-prompt-05/`, not committed.

| Case | Result |
|---|---|
| Faked freeze at -0.5, then removed | shield stays up |
| Faked -1, shield up | breaks at once |
| Faked -1, shield dropped | breaks; does not come back |
| Faked -1, shield off | stays off |
| `on` while held; after release | refused with the message; stays off until turned on |
| `/kill` | shield off |
| Invisibility potion, third person | armour and items drawn as vanilla does |
| Stand-in other player: invisible | armour and sword drawn (vanilla) |
| The same, also at -1 | nothing drawn |
| The same, at -1 but visible | drawn normally |
| Three real Worms attacks (small crash) | shield broke at zero speed each time |
| In the death view, first and third person | no HUD, hands or gear; the only GUI layer drawn was `minecraft:chat`; no hand was drawn |
| Death screen after a worm kill | normal, buttons present |
| Respawn after a worm kill | HUD and gear back, shield off |
| `hideBody` on | your player not drawn from the first frame of the death view |

The stand-in is a player added to this client only. It tests drawing, not the network.

**Read from code**
- `movement_speed` is a synced attribute. The server sends its changes, transient modifiers included, to the player **and to every client tracking them**, and again when tracking starts. The invisible flag is sent the same way.
- Respawn points the camera at the new player.
- Vanilla draws first-person hands whatever the camera entity is, and NeoForge draws your own body when the camera is something else. That is why they stayed visible.
- Worms removes the freeze just before the kill.

## Inferred (not verified)

- **That another real client receives the modifier.** The server code sends it; one client cannot show it.
- **Release alive after the death camera**, and **`hunt stop` during the slowdown**, with real Worms. The first was blocked by the `nokill` bug; the script's attempt at the second was refused because the player was still dead. The release before zero was tested with the faked modifier.
- Shaders, Punchy, PAL, Weapons, Water and Movement with 0.5.0. In particular, whether Punchy draws arms of its own in the death view.
- The new config section on the config screen; the script set `hideBody` directly.

## Answers to the prompt's questions

### Did the client receive the freeze modifier and the death camera type as described?

**Yes, both**, in all three attacks, in single player. The modifier arrived as -0.025 on its first tick and reached -1 after 3.9 s. The camera entity was `islandcraft_wormsofarrakis:arrakis_death_camera`.

### In what order do zero speed, the camera switch and the invisibility happen, and how far apart?

**Zero speed → camera → invisible → death.** Times from the first sign of the freeze:

| | Attack 1 | Attack 2 | Attack 3 |
|---|---|---|---|
| Zero speed | 3.95 s | 3.90 s | 3.90 s |
| Death camera | 6.53 s | 6.50 s | 6.53 s |
| Invisible | 6.79 s | 6.75 s | 6.76 s |
| Freeze removed and death | 12.28 s | 12.25 s | 12.27 s |

- The shield breaks about 2.6 s before the camera switches, so the break is seen from your own eyes.
- The camera starts when you cross the worm's **mouth** disc; you are made invisible at the **throat** disc.
- **Your bare body is visible between the two: 268, 253 and 234 ms** for a small worm, without gear. Worms' own table puts the mouth-to-throat gap at about 0.4 s (medium), 0.7 s (large) and 1.0 s (huge), so expect it that long. `hideBody = true` removes it.
- After the kill the body stayed invisible, and about 1 s later the client removed it. No body came back behind the death screen.
- A player caught late in a group attack goes to -1 at once, so these can happen almost together. Not tested.

### What would the real, server-side shield need to read to apply the same break?

- On the server, the player's `movement_speed` modifier `islandcraft_wormsofarrakis:freeze_speed`, checked each tick; amount -1 (or less) → shatter, once, and refuse to raise while it stays. No client input is needed.
- Death: `LivingDeathEvent`.
- Do not rely on the modifier at the moment of death: Worms removes it just before the kill. The break at zero happens seconds earlier.
- Better: ask Worms for an event ("player held at zero"). Reading an id by name breaks silently.

## Numbers

| | |
|---|---|
| Tests | 33 |
| Zero speed to camera switch | 2.6 s (small crash) |
| Bare body, small worm | 0.23 to 0.27 s |
| Camera switch to death | 5.75 s |
| Mixins left | 1 |

## Surprises, problems, deviations

1. **Worms' `nokill` kills.** `hunt trigger self <size> strike <type> nokill` reads the word but nothing calls `HuntEvent.setNoKill`, so the event keeps `noKill = false`. Both `nokill` runs ended `1 killed`. Worms was not changed. To release alive instead, use `/arrakis_worm_test hunt stop` during the death view.
2. **Watchers may see a swallowed player's gear for about a second at the kill.** Worms removes the freeze before killing, and the rule asks for "invisible and at -1". The player is still invisible while the death animation runs, so armour would show. Not tested. A fix would be to keep hiding a player who was hidden when they died; I did not add it, as it goes beyond the rule given.
3. Only GUI **layers** are hidden. Anything a mod draws outside them, and toasts, would stay.
4. A swallowed player's own client draws nothing for them once invisible, so their name tag and any glow outline go too.
5. Something outside the script pressed Respawn once during the dev run, probably a click on the window. It behaved as a normal respawn.

## How the owner can see it

`IslandCraft-EquipmentOfArrakis-0.5.0.jar` is in ArrakisTest01's `mods`; 0.4.0 was removed. You need operator rights and to stand on sand. **These attacks really kill you, `nokill` included**, so first:

```
/gamerule keep_inventory true
```

Answer **yes / no / wrong**.

| # | Do | Expect | Answer |
|---|---|---|---|
| 1 | Wear armour, hold a weapon, `/arrakis-shieldfx on`, then `/arrakis_worm_test hunt trigger self small strike crash`. The freeze comes after about 16 s | at zero speed the shield shatters (item, body, hotbar); the HUD stays | |
| 2 | While held, before the camera switches (about 2.5 s): press T, up arrow to `/arrakis-shieldfx on` (type it once beforehand) | refused: "you are held at zero speed" | |
| 3 | Watch the camera switch | everything but chat goes | |
| 4 | Same attack, F5 to third person before the switch | no held items or armour where you were eaten | |
| 5 | The death screen | looks and works as normal | |
| 6 | Respawn | HUD and gear back, shield off | |
| 7 | Trigger again; **after** the camera switches, `/arrakis_worm_test hunt stop` | released alive: HUD and gear back, shield off | |
| 8 | `/arrakis-shieldfx on`, trigger, then `/arrakis_worm_test hunt stop` **while still slowing down** | shield stays on | |
| 9 | `/effect give @s invisibility 30`, F5 | armour and items still drawn, as vanilla | |
| 10 | `/arrakis-shieldfx on`, `/kill` | shield off after respawn | |
| 11 | With Punchy on, repeat 3 in first person | no arms in the death view | |
| 12 | With Solas on, repeat 1 and 3 | same as shaders off | |

A quick look at the HUD hiding without an attack: `/arrakis_worm_test camera preview small 8`. Everything should return by itself after 8 s.

**Log lines** (`logs\latest.log`; each ends with the time since the attack's first sign)

| Line contains | Means |
|---|---|
| `ShieldFX worm freeze modifier seen` | the client received the freeze |
| `ShieldFX worm slowed to zero` | amount reached -1 |
| `ShieldFX worm shield broken` / `shield was off, nothing to break` | what happened to the shield |
| `ShieldFX worm death camera seen` | the view switched |
| `ShieldFX worm hidden: HUD` / `hidden: own gear` | something was suppressed |
| `ShieldFX worm bare body was visible for N ms` | the gap before Worms hid you |
| `ShieldFX worm restored` | the view left the death camera |
| `ShieldFX shield off: death` | a death turned the shield off |

## Suggested next steps (IDEA's view)

1. Fix `nokill` in Worms (one call to `setNoKill`), so release alive can be tested properly.
2. Run the checklist, mainly rows 7, 8 and 11.
3. Decide about `hideBody`: the bare body shows for up to about a second with large worms.
4. Test with a second client, and decide about item 2 under Surprises.
5. For the real shield, have Worms post an event for "held at zero".

## Owner observations (human)
