# The "shield up" marker, for other mods

Since 0.8.0. Equipment of Arrakis puts a mob effect on a player while their Holtzman shield protects them.

| | |
|---|---|
| Effect id | `islandcraft_equipmentofarrakis:shield_up` |
| On | exactly while the shield is **up and not dropped**: the times it stops damage |
| Off | the shield is switched off, dropped (by a shot, throw or cast), shattered or waiting to return, the shield or battery is taken off, the player dies, logs out or becomes a spectator |
| Effects of its own | none: no attribute, no ticking, no damage |

## How to use it

- **Match it by id only**, and only for presence: `player.hasEffect(holder)`. The duration (30 s, topped up every ~20 s)
  and the amplifier (0) mean nothing and may change.
- **Its absence means nothing.** Without this mod, with a shield that is off, or with another mod's shield, the effect is
  simply not there. Do not treat it as "not shielded".
- Look the effect up by id at the time you use it, and treat "no such effect" as "not there" (as Worms of Arrakis's
  `WormAggro.registerEffectMultiplier` does). Do not depend on this mod at compile time.
- Do not add or remove it yourself. It is rewritten from the shield's state every tick: an added one is removed
  within a tick when the shield is not up, and a removal (milk, `/effect clear`, a totem) is refused while it is up.
- It is invisible to the player: ambient, not visible, no icon on the HUD, nothing in the inventory's effects list, no
  particles. Other players' clients receive it (and also draw nothing).

## For a datapack or command

```
/data get entity @s active_effects
/effect give @s islandcraft_equipmentofarrakis:shield_up     (removed again within a tick if the shield is not up)
```

The log says when it changes: `ShieldFX marker <player>: added (<reason>)` and `removed (<reason>)`.
