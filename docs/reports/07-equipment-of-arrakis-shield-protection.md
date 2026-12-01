# Report — Prompt 07 Shield protection

Status: done; the physical keys, a second player and hand-timed block cases are left to the owner. Tag `equipment-07`.

## What was built

0.7.0. Everything is decided on the server.

1. **The shield stops damage.** Melee, projectiles and explosions drain the battery by the hit's strength before armour, whole points rounded up. A covered hit takes no health, absorption or durability, gives no knockback or explosion push and no rider effect, and shows the shield's hit flash and sound in place of the hurt reaction.
2. **Breaking hit.** The shield takes what is left and shatters; the rest goes on normally.
3. **Block, parry, stab** from Weapons work with the shield up.
4. **Shooting drops it** for 1 s, any projectile.
5. **Tags**, for datapacks and other mods (`docs/shield.md`):

| Tag | Contents |
|---|---|
| `shield_stopped` (damage type) | `mob_attack`, `mob_attack_no_aggro`, `player_attack`, `sting`, `spear`, `mace_smash`, `#minecraft:is_projectile`, `spit`, `#minecraft:is_explosion`, optional `#islandcraft_weaponsofarrakis:melee` |
| `shield_slow` (damage type, wins) | optional `islandcraft_weaponsofarrakis:arrakis_slow_stab`, optional `#islandcraft_weaponsofarrakis:slow_attack` |
| `shield_passing_attackers` (entity type) | `guardian`, `elder_guardian` |

`#minecraft:is_projectile` is `arrow`, `trident`, `mob_projectile`, `unattributed_fireball`, `fireball`, `wither_skull`, `thrown`, `wind_charge`. `#minecraft:is_explosion` is `explosion`, `player_explosion`, `fireworks`, `bad_respawn_point`.

**The unclear ones**, all passing, as you preferred: sonic boom, lightning, thorns, falling blocks (anvil and stalactite too), cactus, and the guardian beam. Fireballs are both fire and projectile; I count the impact as a projectile (stopped, no ignition) and burning as fire (passes).

6. **Sound:** `block.amethyst_cluster.break`, volume 1.0, pitch 1.5, in `server/ShieldSounds.java`.
7. **Art:** battery is the vanilla copper ingot. The shield is the vanilla amethyst shard recoloured by an atlas `paletted_permutations` source with my own two 7-colour strips (`#ffb02e` is the middle of the yellow ramp). Empty slots show faded silhouettes I drew.
8. **Log:** one line per hit the shield acts on:
   `ShieldFX hit <name>: <type>, raw <n>, charge <a> -> <b>, leftover <n> (<cancel | at_block | breaking>)`. A shatter also logs its state change.

No new mixins. Two lines added to the access transformer: `LivingEntity.lastHurt` (to give the same invulnerability a taken hit would) and `FireworkRocketEntity.isAttachedToEntity` (to tell a boost rocket from a shot).

**Resource packs:** a pack's copper ingot texture applies to the battery. For the shield, a pack's amethyst shard is read, but only pixels exactly matching the seven vanilla colours turn yellow; others keep the pack's colour. So a repainted shard will not be yellow.

## Confirmed (tested, or read from code or the jar)

**Build:** 60 unit tests, none failing. The damage rules (`core/DamageRules`) hold no game types.

**Dedicated server** without Weapons or Worms: started, loaded the tags with no error, listed the commands, stopped.

**Dev client** (single player, real Weapons 0.4.0 and Player Animation Library, no Water or Worms, shaders off, scripted):

| Case | Seen |
|---|---|
| Covered melee, 8 | charge -8; health, chest durability unchanged; no hunger, knockback, red flash or hurt sound |
| Second hit within the window | 8 then 8 cost 8 once; then 12 cost 4 |
| Breaking, charge 5, hit 8 | leftover 3 reached absorption, with hunger and knockback |
| Breaking, blocked / parried | block took part of the 3; parry took all of it |
| Breaking flame arrow | player on fire |
| Block, full battery | charge -8, stamina, sword durability 1, no health, push or hunger |
| Parry | same, plus stagger; the staggered husk's next hit drained nothing |
| Wind-up | drained, no health; breaking in the wind-up: Weapons stopped the leftover |
| Slow stab: open, blocked, parried | no drain; Weapons' own results |
| From behind with sword raised | covered, sword not worn |
| Arrow from front with sword raised | covered; no fire, nothing stuck, sword not worn |
| Vanilla off-hand shield | see answer (c) |
| TNT | charge -34, pushed 0.00; shield off, the same TNT command pushed 2.7 |
| Flame arrow, poison arrow | charge -4, no fire or poison, arrow not stuck |
| Guardian's melee call | passed |
| `/damage` of fire, fall, magic, sonic boom, thorns, cactus, lightning, falling block, indirect magic | no drain |
| `/damage` of mob attack, arrow, explosion | drained |
| Creative, invulnerable | no drain |
| Normal-AI husk | 3 per hit |
| Snowball, rod, ender pearl, bow, placed firework | dropped for 1 s; no protection while dropped |
| Boost-style rocket, arrow with no owner | no drop |
| Item art and empty slots | seen on screen |

## Inferred (not verified)

- Real keys: the block was held and clicks sent by the script; the stab was requested server-side, not by sneak and attack.
- A real elytra boost (the script made the same attached rocket), crossbow, trident, potions, wind charge, modded projectiles.
- A second player: that they hear the hit sound and see the flash, and player-against-player.
- Drowning, lava, wither and starvation pass (they are in no tag; not run).
- Worms kills pass: its `swallowed` type and `generic_kill` are in no tag the shield stops (read from both mods; no Worms run).
- A real guardian beam (only its closing melee call was run).
- Spear charges: the knockback is stopped by the same rule (read from code).

## Answers to the prompt's questions

### Which hooks, and what about other mods' shield-like or damage-changing handlers?

| Hook | Priority | Used for |
|---|---|---|
| `LivingIncomingDamageEvent` | normal | decide and drain; cancel a covered hit; lower a breaking one |
| `LivingShieldBlockEvent` | lowest | a covered hit that is being blocked: the shield takes the whole of it |
| `LivingDamageEvent.Pre` | lowest | backstop: nothing of a covered hit reaches health |
| `LivingDamageEvent.Post` | normal | record the hit for the invulnerability window |
| `LivingKnockBackEvent`, `ExplosionKnockbackEvent` | normal | no push in the tick of a covered hit |
| `PlayLevelSoundEvent.AtPosition` | normal | no hurt sound for a covered, blocked hit |
| `EntityJoinLevelEvent` | lowest | drop on launching |

A covered hit is cancelled at once unless vanilla's own block sum says the item in use would take part of it; then it is left to flow so that block and parry happen.

Another mod's handler:

- **Earlier** (incoming at high or highest): if it cancels, the shield pays nothing; if it changes the amount, the shield pays the changed amount.
- **Also at normal:** order between mods is not guaranteed.
- **Later** (incoming at low or lowest): it never sees a covered, unblocked hit. For a breaking hit it sees only the leftover, and may change or cancel it; the drain stands.
- Another **block** handler at lowest could override ours; the `Pre` backstop still keeps health safe.
- A mod that absorbs in `LivingDamageEvent.Pre` gets nothing to absorb from a covered hit.
- Damage dealt by setting health directly bypasses the shield. A mod's own damage type passes until tagged.

### What still leaks through a fully covered hit?

| Leak | Source |
|---|---|
| Shoulder parrots fly off (vanilla removes them before any event) | read from code |
| Ravager roar still pushes you (the client applies it), and the ender dragon's wing push | read from code |
| A wind charge that lands near you still pushes; it does no damage, so there is no hit | read from code |
| A spear charge can still dismount you | read from code |
| **Blocked hits only:** the block's own sound, its item durability, Weapons stamina (all intended); vanilla still fires its "entity hurt player" advancement trigger and blocked-damage statistic, and records the attacker, so your pets may retaliate | read from code |
| An axe that hits a raised vanilla shield still disables it | read from code |

For an unblocked covered hit nothing is recorded: your pets do not react, a sleeper is not woken, and an arrow bounces off as it does from an invulnerable target. Tested and not leaking: health, absorption, armour durability, fire, poison, hunger, knockback, explosion push, hurt sound, red flash.

### A vanilla off-hand shield raised while this shield is up?

Tested: vanilla's block happens as usual (its sound; 9 durability for the 8-damage hit) **and** the battery drains the full 8. No health, and the small push a block normally gives is stopped. So both pay. From the code: on a breaking hit the vanilla shield then blocks the leftover.

### What would Worms need to read to give more attention to a shielded player on sand?

Today the state is only in Equipment's server memory (and what it tells clients), so Worms can read nothing. The smallest step, matching how Equipment already reads Worms by name: Equipment puts a transient, zero-amount attribute modifier with a fixed id (say `islandcraft_equipmentofarrakis:shield_up`) on the player while the shield is up and not dropped. Worms checks for it each tick and combines it with its own "standing on sand" test; no dependency either way. The alternative is a small server API, `isShieldUp(player)`, with Equipment as an optional dependency of Worms. Not built.

## Numbers

| What | Value |
|---|---|
| Cost | hit strength before armour, rounded up |
| Invulnerability after a covered hit | as a taken hit (20 ticks; only a stronger hit counts in the first 10) |
| Drop on launching | 20 ticks |
| `/damage @s 8 minecraft:mob_attack` | charge 100 -> 92 |
| `/damage @s 112 minecraft:mob_attack` | charge 100 -> 0, leftover 12.00 |
| Husk, Normal | 3 per hit |
| Summoned arrow below | 4 |
| TNT in the dev run | about 30 to 34 |

## Surprises, problems, deviations

- **Vanilla still knocks you back and plays the hurt sound for a hit blocked whole.** Both are suppressed for covered hits.
- **The guardian beam ends in an ordinary mob attack**, so damage types alone could not let it pass; hence the entity tag.
- **Weapons' guard claims a share of any damage type in vanilla's sum** and then declines non-melee itself. The shield handles that case so the sword is not worn.
- **A covered, unblocked hit in the stab wind-up** is cancelled by the shield before Weapons' protection runs; the result is the same, but Weapons logs nothing.
- **`/arrakis_shield power` does not pause recharge**, so a low charge climbs at once. Use `/damage @s 112` to see a breaking hit.
- **Three dev-client runs, not one.** In the first my script's commands were wrong and the shield was never up. The second missed the breaking cases, for the reason above. The third covered those, the empty slots and a real husk.
- `data/.../gui.json` for the old slot icons is gone; the new icons are ordinary GUI sprites.

Choices I made:

- A firework placed on a block counts as launching one. An eye of ender is not a projectile, and a riptide trident launches nothing, so neither drops the shield.
- Multishot is one drop.
- A hit vanilla ignores (inside the window) drains nothing, but an explosion's push with it is still stopped.
- The hit sound also plays for `/arrakis_shield drain`.

## How the owner can see it

Survival, cheats on. Log: `logs/latest.log`, search `ShieldFX`. Answer each **yes / no / wrong**.

Setup:

```
/difficulty normal
/gamemode survival
/gamerule keep_inventory true
/gamerule spawn_mobs false
/give @s islandcraft_equipmentofarrakis:arrakis_holtzman_shield
/give @s islandcraft_equipmentofarrakis:arrakis_shield_battery
/give @s minecraft:diamond_sword
/give @s minecraft:diamond_chestplate
```

**Between rows**, to heal and refill (press H if the shield is off):

```
/kill @e[type=!player]
/effect clear @s
/effect give @s minecraft:instant_health 1 10
/arrakis_shield power 100
```

| # | Do | Expect | Log contains |
|---|---|---|---|
| 1 | Take both items out of their slots, then put them back | Faded outlines when empty; yellow shard and copper ingot | |
| 2 | `/damage @s 8 minecraft:mob_attack` | Shield flash and chime; no hearts lost, no red flash or tilt | `raw 8.00, charge 100 -> 92, leftover 0.00 (cancel)` |
| 3 | `/summon minecraft:husk ~ ~ ~2` and let it hit | No hearts, hunger or push; 3 per hit | `charge 100 -> 97` |
| 4 | `/summon minecraft:arrow ~ ~1.2 ~4 {Motion:[0.0d,0.05d,-1.6d],Fire:2000s}` | No hearts, not on fire | `minecraft:arrow, raw 4.00, charge 100 -> 96` |
| 5 | `/summon minecraft:arrow ~ ~1.2 ~4 {Motion:[0.0d,0.05d,-1.6d],item:{id:"minecraft:tipped_arrow",count:1,components:{"minecraft:potion_contents":{potion:"minecraft:poison"}}}}` | No poison | `charge 100 -> 96` |
| 6 | `/damage @s 8 minecraft:explosion`; then, where holes do not matter, `/summon minecraft:tnt ~3 ~ ~ {fuse:10s}` | Drains; TNT does not push you | `charge 100 -> 92`; then about `100 -> 68` |
| 7 | `/damage @s 4 minecraft:in_fire`, then `fall`, `magic`, `drown`, `sonic_boom`, `thorns`, `lightning_bolt`, `cactus`, `falling_block` | Hearts lost, charge stays 100 | no `ShieldFX hit` line |
| 8 | `/damage @s 112 minecraft:mob_attack` with the chestplate on | Breaks; you lose about 5 hearts; returns after about 11 s | `charge 100 -> 0, leftover 12.00 (breaking)` |
| 9 | `/summon minecraft:husk ~ ~ ~3`, hold block facing it (block already up) | Block sound, stamina spent, no hearts or push; drains 3 | `(at_block)`, `charge 100 -> 97` |
| 10 | Same, raising the block just as it swings (parry) | Anvil and sparks, husk staggered; drains 3 | `(at_block)` |
| 11 | Same husk, turn your back while blocking | Covered; drains 3 | `(cancel)` |
| 12 | `/summon minecraft:husk ~ ~ ~2`, then `/arrakis-weapons stabme` | Hearts lost; no drain | no `ShieldFX hit` line for it |
| 13 | `/summon minecraft:husk ~ ~ ~4`, sneak and attack just before it reaches you | If it hits during the wind-up: drains 3, no hearts | `charge 100 -> 97` |
| 14 | `/summon minecraft:husk ~ ~ ~2`; keep throwing snowballs (`/give @s minecraft:snowball 16`) | Shield drops each time; hits then cost hearts | `(launched minecraft:snowball) [drop]` |
| 15 | Cast a fishing rod; shoot a bow; throw an ender pearl | Each drops it for 1 s | `(launched ...) [drop]` |
| 16 | Wearing an elytra, boost with a firework | No drop | no `launched` line |
| 17 | H off, `/damage @s 4 minecraft:mob_attack` | Hearts lost, no drain | no `ShieldFX hit` line |
| 18 | `/damage @s 112 minecraft:mob_attack`, wait 2 s, then `/damage @s 4 minecraft:arrow` (shield waiting) | The second costs hearts, no drain | one `ShieldFX hit` line only |
| 19 | `/gamemode creative`, `/damage @s 8 minecraft:mob_attack` | Nothing | no `ShieldFX hit` line |
| 20 | `/give @s minecraft:shield`, put it in the off hand, empty main hand, hold block facing a husk | Vanilla shield wears, battery drains too, no hearts | `(at_block)` |
| 21 | `/arrakis_worm_test hunt trigger self small strike crash` | Dies as before | `shattered, held by a worm`; no `ShieldFX hit` |

Hard to do by hand, and left to the dev run: a breaking hit that is parried, and a staggered attacker draining nothing. `/arrakis-weapons debug` turns on Weapons' own log lines.

## Suggested next steps (IDEA's view)

1. Decide the balance: 100 charge is about 33 husk hits, or three close TNT blasts.
2. The Worms marker in answer (d), if shields should attract worms.
3. A two-client test.
4. Real art and sounds.

## Owner observations (human)
