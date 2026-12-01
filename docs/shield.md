# What the Holtzman shield stops

Since 0.7.0. Decided on the server. Only a shield that is **up and not dropped** protects.

## Tags

A datapack or another mod adds to these. Anything not listed passes.

| Tag | Kind | Meaning |
|---|---|---|
| `islandcraft_equipmentofarrakis:shield_stopped` | damage type | stopped, and drains the battery |
| `islandcraft_equipmentofarrakis:shield_slow` | damage type | slow enough to pass; **wins** over `shield_stopped` |
| `islandcraft_equipmentofarrakis:shield_passing_attackers` | entity type | every hit dealt directly by this entity passes |

**Shipped in `shield_stopped`:** `mob_attack`, `mob_attack_no_aggro`, `player_attack`, `sting`, `spear`,
`mace_smash`, `#minecraft:is_projectile` (`arrow`, `trident`, `mob_projectile`, `unattributed_fireball`, `fireball`,
`wither_skull`, `thrown`, `wind_charge`), `spit`, `#minecraft:is_explosion` (`explosion`, `player_explosion`,
`fireworks`, `bad_respawn_point`), and, if present, `#islandcraft_weaponsofarrakis:melee`.

**Shipped in `shield_slow`:** Weapons of Arrakis's `arrakis_slow_stab` and `#...:slow_attack`, both optional.

**Shipped in `shield_passing_attackers`:** `guardian`, `elder_guardian`. Their beam ends in an ordinary `mob_attack`.

To add a damage type, put this file in your datapack (tags merge):

```
data/islandcraft_equipmentofarrakis/tags/damage_type/shield_stopped.json
{ "values": ["mypack:needler"] }
```

## Cost

The hit's strength before armour (after difficulty scaling), in whole points, rounded up. Inside the half second of
invulnerability after a hit, only what a stronger hit has over the earlier one counts, as in vanilla.

## Shooting

A player launching any projectile drops their shield for 1 s: any entity that is a vanilla `Projectile`, freshly
spawned, owned by a player in the same dimension. A rocket boosting an elytra does not count.

## Log

```
ShieldFX hit <name>: <damage type>, raw <n>, charge <before> -> <after>, leftover <n> (<cancel | at_block | breaking>)
```
