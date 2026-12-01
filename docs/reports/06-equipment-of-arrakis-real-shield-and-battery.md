# Report — Prompt 06 Real shield and battery

Status: done (step 1 of 2: the shield stops no damage yet); a second player on a real network and the physical H key are left to the owner. Tag `equipment-06`.

## What was built

0.6.0, now needed on server **and** client, with Curios required.

1. **Items and slots.** `arrakis_holtzman_shield` ("Holtzman Shield") and `arrakis_shield_battery` ("Shield Battery"), stack size 1, in the Combat creative tab and by `/give`, no recipes. Curios slots `arrakis_shield` ("Shield") and `arrakis_battery` ("Battery"), one each. Placeholder textures are the vanilla heart of the sea and echo shard, referenced by path.
2. **Battery.** Capacity 100, recharge from 1 s after the last drain at 10 per second, all three properties of the battery item. Charge is a data component on the stack, shown as the item bar and in the tooltip. Recharges only while worn.
3. **Server-owned state.** H (rebindable) asks; the server decides. Refusals appear on the action bar. Drain, shatter, return when full, the 1 s drop, removal, death, logout, dimension change and the worm's hold work as the prompt describes.
4. **Sync.** The client only draws what it is told. Its own state decisions are gone; HUD and gear hiding in the worm death view are as in 0.5.0.
5. **Power number.** Water 0.4.0's look: `0xFF46D6C8`, one-pixel black outline, centred, top at `guiHeight - 48`, above the XP level layer. Client switch "Show the power number", default on.
6. **Commands.** `/arrakis_shield state | drain <amount> | power <amount> | shot | on | off [player]`, operators only. `/arrakis-shieldfx` and the three test keys are removed.
7. **Log.** One line per state change with its reason: `ShieldFX server <name>: <from> -> <to> (<reason>) [signal], charge N`.
8. `docs/api.md`, `docs/worms.md` and the mod description are updated. `ShieldShimmerApi.wrap` keeps its signature.

No new mixins and no access transformers.

**Sounds** (vanilla placeholders, played by the server, all in `server/ShieldSounds.java`):

| Event | Sound | Volume, pitch |
|---|---|---|
| On, and return after a shatter | `block.beacon.activate` | 0.6, 1.7 |
| Off by H or command | `block.beacon.deactivate` | 0.6, 1.7 |
| Shatter | `item.shield.break` | 1.0, 0.9 |

Removal, death and logout are silent.

## Confirmed (tested, or read from code or the jar)

**Build:** 48 unit tests, none failing. The rules (`core/ShieldRules`, `Battery`, `BatterySpec`, `ShieldState`, `WormRules`) hold no game types.

**Dedicated server** (run from source, without Worms): Curios loaded 13 slot types (11 of its own and our 2) and 1 entity file, the server reached "Done", and `help` listed all six commands. No client connected to it.

**Dev client** (single player, with the real Worms and Water builds, Sodium and Iris with shaders off; a temporary scripted harness, never committed):

- Of the two player slots there, the shield was accepted only by Shield, the battery only by Battery, and dirt by neither.
- Both items are in the Combat tab. Tooltip: `Shield Battery, Slot: Battery, Charge: 100 / 100`.
- Both slot icons draw.
- H (sent as a key click by the harness) toggled on and off. Refusals seen: no shield, no battery, not full (with the number), spectator, held. `on` while already on was refused.
- Drain showed the hit, the number fell and refilled, and the shield stayed up while recharging. A 40-point refill caused 41 Curios "state changed" events (the drain and 40 whole points) and **no** equip or unequip events.
- Drain to zero shattered; it returned by itself 11 s later (1 s delay, 10 s of recharge). H while waiting cancelled the return.
- Removing the shield, removing the battery, and swapping in a different battery each turned it off with no sound.
- `shot` dropped it for 1 s and it came back.
- Nether and back: still up.
- Death: off, nothing pending. With `keep_inventory` false both worn items dropped; with it true they stayed.
- Relog: charge kept, state off.
- Real worm attack: shatter and number 0 at zero speed, `on` refused while held, HUD and gear hidden in the death view. Released with `hunt stop` after the death camera, it returned when full. (Report 05 had left that release to the owner.)
- Real worm kill: off, nothing returned, including in the gap where Worms removes the freeze just before killing.
- Power number: no overlap with Water's HUD, or with Water's three HUD switches off (the vanilla layout), at XP level 30. Hidden with F1, in creative, with the switch off, with no battery worn and in the death view. No adjustment was needed.
- A stand-in second player given an "up" signal drew body and item shimmer, with no hotbar glow for the viewer.

## Inferred (not verified)

- A real second player: delivery to trackers, the snapshot when tracking starts, and hearing the sounds.
- A real client joining a dedicated server.
- The physical H key, rebinding it, and holding it (the code ignores key repeat).
- Curios appears to send worn stacks to players tracking the wearer, so they would also receive the battery's charge, up to 10 times a second while it refills.
- In a pack with other curio slots, a slot that accepts everything would also accept these items. Slots that go by item tags would not.
- Equipping by right-click, and trading or dropping a partly charged battery (the charge is on the stack, so it should travel with it).

## Answers to the prompt's questions

### (a) Which Curios facts were right, and what did the slots need?

| Fact given | Result |
|---|---|
| `CuriosApi.getCuriosInventory` returns an `Optional` | Right |
| Items implement `ICurioItem` or use `registerCurio` | Available, but not needed: plain items work in slots |
| Slot files are JSON with `order`, `icon`, `validators` | Right |
| Slots go in `data/<modid>/curios/slots/` | Right; the slot id is the file name, without the namespace |
| A file in `data/<modid>/curios/entities/` gives them to players | Right: `{"entities": [...], "slots": [...]}` |
| `curios:tag` reads item tag `curios:<slot id>` | Right, **but it also accepts anything tagged `curios:curio`** |

Because of the last row, the slots use our own validator, `islandcraft_equipmentofarrakis:own_tag`, registered with `CuriosSlotTypes.registerPredicate`. The slots also needed:

- item tags `data/curios/tags/item/arrakis_shield.json` and `arrakis_battery.json`;
- lang keys `curios.identifier.<slot>` and `curios.modifiers.<slot>`;
- `assets/minecraft/atlases/gui.json`, because a slot icon is a GUI-atlas sprite and item textures are not in that atlas.

Maven: repository `https://maven.theillusivec4.top/`, `top.theillusivec4.curios:curios-neoforge:15.0.0+26.1.2`, as `implementation` (compile and dev run). Curios is LGPL.

Charge changes: Curios compares worn stacks each tick. Same item with different components raises a state change, not unequip and equip (seen in the event counts above). The default drop rule follows normal game rules.

### (b) How is the state kept and synced, and what does a second player receive?

**Kept:** the server holds one `ShieldRules` per player, in memory: off, up or waiting; the drop timer; the last drain; the last release; held. Nothing is saved. Charge lives only on the battery stack.

**Synced:** one payload, `(player id, signal, ticks)`, with signal OFF, UP, HIT, DROP or BREAK. It is sent to the player and everyone tracking them on each change; as a snapshot to a watcher when tracking starts; and to the player again after a dimension change or respawn. The only message from client to server is an empty "H was pressed"; the client sends no state and no charge.

**A second player receives** those signals for that player and draws body and item shimmer, hit, drop and break. They are not told "waiting" or "held". Someone who starts tracking during a break or a wait is told OFF, so they miss a break in progress.

**One client could not test** the real network path to a second player. The stand-in called the client's receive method directly, so it tested drawing only.

### (c) What does step 2 hook, and can a breaking hit's leftover reach the player when Weapons' block or parry is involved?

Order in `LivingEntity.hurtServer`: invulnerability checks, `LivingIncomingDamageEvent`, item blocking and `LivingShieldBlockEvent`, helmet, invulnerability frames, then armour and magic reductions, `LivingDamageEvent.Pre`, absorption, health.

Weapons (read only) blocks through the `blocks_attacks` component, and `server/ServerGuard.onShieldBlock` handles block, parry and stamina, then posts `api/MeleeGuardEvent`.

**Yes, from Equipment alone**, with either hook:

| Hook | Effect with Weapons |
|---|---|
| `LivingIncomingDamageEvent` (shield first) | `setAmount(leftover)`; block or parry then acts on the leftover. `MeleeGuardEvent.damage()` still reports the original. If the shield takes it all and cancels, no parry, stagger or stamina cost happens |
| `LivingDamageEvent.Pre` (shield last) | A parry leaves nothing, so the shield pays nothing. `setNewDamage(leftover)` reaches the player. Armour has already reduced the hit, and the handler must not kill from inside the event |

Step 2 needs to decide which side of the block the shield sits on. It also needs:

- which damage the shield stops at all (melee, projectiles, fire, falls, and so on);
- Weapons' slow stab, damage type `WeaponTags.SLOW_STAB` (a `SLOW_ATTACK` tag), which is presumably meant to pass through; `WeaponsApi.isSlow` is there too, so an optional dependency or a shared tag is a design choice;
- Weapons' own cancellations of stab wind-up and staggered attacks happen in `LivingIncomingDamageEvent`, so the shield must not pay for a cancelled hit;
- an "absorb this much, return the leftover" method in `ShieldRules`; today's `drain` returns only whether there was a battery;
- knockback, which still applies when damage is only reduced.

## Numbers

| What | Value |
|---|---|
| Capacity | 100 |
| Recharge delay after a drain | 20 ticks |
| Recharge rate | 10 per second, written to the stack in whole points |
| Empty to full, including the delay | 11 s |
| Drop | 20 ticks |
| Wait after a worm releases before a return | 10 ticks, and only when full |
| Hit pulse, break (client look, configurable) | 0.15 s, 0.6 s by default |
| Slot order | Shield 200, Battery 201 |
| Power number | colour `0xFF46D6C8`, top at `guiHeight - 48` |
| Worm attack in the dev run | freeze to zero speed 4.0 s; death camera 6.5 s; death 12.3 s |

## Surprises, problems, deviations

- **An empty slot looks filled.** The requested placeholder icons draw in full colour, so an empty Shield slot looks like it holds a heart of the sea. Hover, or look for the battery's charge bar. Greyed silhouettes of our own would fix it.
- **The number does not stay at 0 in a worm attack.** The battery is emptied at the hold, but it still recharges while worn and held, so it climbs again after 1 s. This follows "recharges while worn"; say if a hold should stop recharge.
- **Two dev-client launches, not one.** The first crashed during mod loading because my temporary harness touched the items too early. The mod was not at fault. It left `run/crash-reports/crash-2026-12-01_12.07.38-client.txt`.
- **Fixed after the dev run, not re-run in game:** `/arrakis_shield state` could have hidden a battery swap made in the same tick. It now only reads.
- **Worms' `nokill` still does not work** (`setNoKill` is never called), so use `hunt stop` to be released alive.
- A relog or death forgets what was left of the 1 s recharge delay.

Choices I made where the prompt did not say:

- Becoming a spectator switches off a shield that is on or waiting.
- Swapping in a different shield or battery counts as removal; an identical copy does not.
- A pending return waits half a second after a worm releases, to cover the gap before a kill.
- `on` while waiting or already on is refused. `power 0` while up shatters.
- The drop length is fixed on the server, so the client setting `dropSeconds` is gone.
- Removing `/arrakis-shieldfx` also removed its separate body and item shimmer switches.

## How the owner can see it

Survival world with cheats on. The jar is in the instance's `mods` folder. Log lines are in `logs/latest.log`; search for `ShieldFX server`. Answer each **yes / no / wrong**.

Setup:

```
/gamemode survival
/gamerule keep_inventory true
/give @s islandcraft_equipmentofarrakis:arrakis_holtzman_shield
/give @s islandcraft_equipmentofarrakis:arrakis_shield_battery
```

| # | Do | Expect | Log line contains |
|---|---|---|---|
| 1 | Look in the creative Combat tab | Both items | |
| 2 | Open the Curios slots (inventory button, or G) and put each item in; try the wrong slot | Each fits only its own; teal number 100 above the XP level | |
| 3 | H, then H | On with sound, shimmer and glow; off with sound | `off -> up (key)`, `up -> off (key)` |
| 4 | H with the shield taken out; with the battery taken out | A short action-bar reason | `refused (no_shield)`, `refused (no_battery)` |
| 5 | `/arrakis_shield power 40`, then H | "Shield: battery N / 100" | `refused (not_full)` |
| 6 | `/gamemode spectator`, H, `/gamemode survival` | Refused | `refused (spectator)` |
| 7 | Full and on: `/arrakis_shield drain 40` | Hit flash; number falls, then refills after 1 s; shield stays on | `command drain 40: 100 -> 60) [hit]` |
| 8 | `/arrakis_shield drain 200` and wait | Break; returns by itself after about 11 s | `up -> waiting (shattered`, `waiting -> up (battery full, returning)` |
| 9 | Drain 200 again, press H within 10 s | Does not return | `waiting -> off (key, return cancelled)` |
| 10 | With it on, drag the shield out of its slot; repeat with the battery | Off at once, no break, no sound | `(shield removed)`, `(battery removed)` |
| 11 | `/arrakis_shield drain 90`, save and quit, rejoin | Charge kept (a little refilled), shield off | `up -> off (logout)` |
| 12 | On, then `/kill` | Off after respawn, nothing returns | `up -> off (death)` |
| 13 | On, `/arrakis_shield shot` | Shimmer drops for 1 s and returns | `(command shot) [drop]`, `(drop over)` |
| 14 | On: `/arrakis_worm_test hunt stop` (so it is in your chat history), then `/arrakis_worm_test hunt trigger self small strike crash`. At zero speed, watch and press H | Break; number 0, then climbing; "you are held fast"; HUD and gear hidden in the death view | `shattered, held by a worm`, `refused (held)` |
| 15 | In the same attack, as soon as the death view starts, send `hunt stop` (T, up, up, Enter). You have about 5 s | You live; shield returns when full | `(released)`, `battery full, returning` |
| 16 | Run the attack again and let it kill you | Off after respawn, no return | `waiting -> off (death)` |
| 17 | With it on, press F5 | Body and item look as in 0.5.0 | |

If you have a second player: they should see your body and item shimmer, including when they arrive after you switched it on, and hear the sounds.

## Suggested next steps (IDEA's view)

1. Step 2: damage. Decide first whether the shield sits before or after Weapons' block, and which damage it stops.
2. Decide whether a worm's hold should also stop recharge.
3. Our own slot icons and item textures, then final sounds.
4. A two-client test before relying on the sync.

## Owner observations (human)
