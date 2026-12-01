# Report — Prompt 08 Shield up marker

Status: done; one thing cannot be seen in single player (a real logout and a saved stale marker). Tag `equipment-08`, version 0.8.0.

## What was built

- **The effect** `islandcraft_equipmentofarrakis:shield_up` (name "Shield Up"): a mob effect that does nothing. It has no attribute modifiers, no ticking and no damage. No Worms or Weapons dependency, no config key.
- **When it is on:** exactly while the shield is up and not dropped. The rule is `core/MarkerRule.wanted(mode, droppedTicks)`, with no engine types and unit-tested.
- **One source of truth:** `server/ShieldMarker.sync` reads the shield's own state (`ShieldRules.mode()` and `dropped()`) and adds or removes the effect to match. It runs on every state change the server already handles (the listener in `ShieldServer`, so it is the same instant as the signal) and once per tick. It adds no state of its own.
- **Invisible:** applied as ambient, not visible, no icon. The HUD and particles follow those flags. The inventory's effects list ignores them, so a client-side extension (`client/MarkerLook`, NeoForge `IClientMobEffectExtensions`) hides it there and on the HUD.
- **Kept on:** applied for 600 ticks; topped up only when under 200 are left. A refresh is sent about once every 401 ticks.
- **Cannot be removed by others:** milk, `/effect clear` and a totem all go through `MobEffectEvent.Remove`; a listener cancels it for this effect while the shield is up. The mod's own removals pass.
- **Stale marker:** the shield is memory only, so on login any saved marker is removed.
- **Log:** `ShieldFX marker <name>: added (<reason>)` and `removed (<reason>)`. Refreshes are logged at debug only.
- **Docs:** `docs/shield-up-marker.md`.

## Confirmed (tested, or read from code or the jar)

Dedicated server, no Worms or Weapons: starts clean, "Done", no errors (run twice, before and after the client-side hiding).

Dev client (single player, shaders off, no Weapons or Worms), server and client each asked for the effect:

| Case | Result |
|---|---|
| Before the shield is on | absent on both |
| `arrakis_shield on` | added the same tick; present on both, `ambient=true visible=false icon=false` |
| H key | removed at once (`removed (key)`) |
| Drop by a snowball | removed (`launched minecraft:snowball`); still absent 14 ticks after a second shot; back on `drop over` |
| Shatter (`/damage @s 112 minecraft:mob_attack`) | removed in the same tick; back on `battery full, returning` |
| Shield taken off, battery taken off | removed (`shield removed`, `battery removed`) |
| `/effect clear @a` and `/effect clear @a ...:shield_up` | other effects cleared; marker stays |
| Milk bucket, really drunk | strength removed; marker stays |
| Totem of undying | strength removed, regeneration and absorption given; marker stays |
| Spectator | removed (`spectator`); not back on its own |
| Death and respawn | removed (`death`); absent after respawn |
| Traffic | over 450 ticks one refresh (server add calls = 1; the client saw the duration jump up twice, the first being the first application) |
| HUD and inventory | screenshots: nothing in the HUD; after the extension nothing in the effects panel. Before it the panel showed "Shield Up 00:29" with a missing texture |

Read from code: Worms' `HuntAdapter.hasEffect` is `p.hasEffect(holder)` with the holder from the effect id. See answer (c).

## Inferred (not verified)

- A real logout, and the login cleanup of a saved marker (single player could not log out mid-script; the logout path shows `removed (logout)` only when a marker was on, and it was).
- A real second player receiving the effect, and the effect with a mod that cancels `MobEffectEvent.Applicable`.
- Crash-saved markers: that the cleanup on login catches them.
- Behaviour with Worms installed (not run).
- Checklist row 14 (an effect given by hand with the shield off is removed within a tick) and the exact field names in `/data get entity` output: from the code, not run.

## Answers to the prompt's questions

### (a) How is the effect kept on without resending it every tick?

It is applied once with a duration of 600 ticks. The per-tick check only reads the remaining duration, and re-applies when under 200 are left. That is one packet when the shield goes up, and one refresh about every 20 s. Measured: one refresh in 450 ticks.

### (b) Can another effect or mod remove or hide it, and what happens then?

- **Removal** (milk, `/effect clear`, totem, other mods calling `removeEffect` or `removeAllEffects`): refused while the shield is up, by cancelling `MobEffectEvent.Remove`. A mod that removes the effect without that event (clearing the effect map directly) would remove it; the next tick puts it back.
- **Adding it by hand** when the shield is not up: removed within a tick.
- **Hiding:** a mod that changes how effects draw can show it; that is harmless. A mod that blocks adding it (`MobEffectEvent.Applicable`) would leave no marker, and Worms would see no shielded player; nothing breaks.
- **An effect that replaces it:** effects of one type do not stack; a longer duration from outside is kept, and the amplifier does not matter.

### (c) Does Worms' multiplier read it as presence only?

Yes. `HuntAdapter.hasEffect(UUID, String)` looks the effect up by id in the mob effect registry and returns `p.hasEffect(holder)`. Duration, amplifier, ambient and visible are not read. If the registry has no such id (Equipment absent), it returns false.

## Numbers

| What | Value |
|---|---|
| Duration applied | 600 ticks (30 s) |
| Refreshed when under | 200 ticks |
| Refresh period | every 401 ticks |
| Refreshes seen in 450 ticks | 1 |
| Unit tests | 64 (was 60; +4) |

## Surprises, problems, deviations

- **The inventory list ignores "no icon".** Vanilla's flags only keep it off the HUD; I added a client extension to hide it in the inventory list too. Without Equipment on the client, it would be drawn, so the mod is needed on both sides, as it already is.
- **The dev window was closed or used by someone during two runs.** In the first, the client closed at row 11. In the second, arrow, rod, pearl, death and H-key lines appeared that my script did not make. I discarded those parts, shortened the waiting row and ran the traffic row again alone (450 ticks instead of 1000), then once more for the screenshot. Five dev-client runs in all; the logs are in `run/stills-prompt-08` (not committed).
- The effect has no icon texture, so anything that draws it anyway shows a missing-texture square.
- An effect given by hand with the shield off disappears within a tick, by design.

## How the owner can see it

Survival, cheats on; the log is `logs/latest.log` and `ShieldFX marker` lines. Answer **yes / no / wrong**.

Setup: `/give @s islandcraft_equipmentofarrakis:arrakis_holtzman_shield`, `/give @s islandcraft_equipmentofarrakis:arrakis_shield_battery`, put both on, `/give @s minecraft:milk_bucket`, `/give @s minecraft:snowball 16`, `/gamerule keep_inventory true`.
Check with `/data get entity @s active_effects` (the marker shows as `islandcraft_equipmentofarrakis:shield_up`, `ambient: 1b`, `show_icon: 0b`, `show_particles: 0b`). Typing `/effect give @s ` also lists it.

| # | Do | Expect | Log |
|---|---|---|---|
| 1 | `/data get entity @s active_effects` with the shield off | no `shield_up` | |
| 2 | H (shield up) and the same command | `shield_up` listed; no icon on the HUD; none in the inventory (E) | `marker ...: added (key)` |
| 3 | H again | gone at once | `removed (key)` |
| 4 | Shield up, throw a snowball; check at once, again after 1 s | gone, then back | `removed (launched minecraft:snowball)`, `added (drop over)` |
| 5 | `/damage @s 112 minecraft:mob_attack`; check; wait for the shield to return | gone; back when it returns | `removed (shattered, ...)`, `added (battery full, returning)` |
| 6 | Shield up; take the shield out of its slot; check | gone | `removed (shield removed)` |
| 7 | Put it back, H; take the battery out; check | gone | `removed (battery removed)` |
| 8 | Shield up; `/effect give @s minecraft:strength 600`; `/effect clear @s` | strength gone, `shield_up` stays | no `removed` line |
| 9 | Shield up; `/effect clear @s islandcraft_equipmentofarrakis:shield_up` | stays | no `removed` line |
| 10 | Shield up; strength again; drink the milk bucket | strength gone, `shield_up` stays | no `removed` line |
| 11 | Shield up; `/gamemode spectator` | gone | `removed (spectator)` |
| 12 | `/gamemode survival`, H, then `/kill @s` | gone, and absent after respawn | `removed (death)` |
| 13 | Shield up; leave the world (save and quit), rejoin | gone | `removed (logout)` |
| 14 | `/effect give @s islandcraft_equipmentofarrakis:shield_up` with the shield off | gone within a tick | `removed (tick check)` |

## Suggested next steps (IDEA's view)

1. Worms' own prompt: register `islandcraft_equipmentofarrakis:shield_up` with a factor of 3 (its `WormAggro.registerEffectMultiplier`).
2. Check the marker with a second player and with Worms installed.
3. If a mod needs to know which player is shielded without reading effects, a tiny server API could follow; nothing asks for it yet.

## Owner observations (human)
