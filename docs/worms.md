# What Equipment reads from Worms of Arrakis

Worms offers no events or packets for other mods, so Equipment matches two ids by name. **A rename in Worms breaks
this silently:** nothing fails, the effects just stop. There is no compile or runtime dependency.

The ids are written in one place, `core/WormSignals.java`.

| Id | Kind | Read as |
|---|---|---|
| `islandcraft_wormsofarrakis:freeze_speed` | transient `movement_speed` modifier, `ADD_MULTIPLIED_TOTAL` | amount -1 or less means held |
| `islandcraft_wormsofarrakis:arrakis_death_camera` | entity type | the view is a death view while this is the camera entity |

| Signal | Read by | Effect |
|---|---|---|
| A player's modifier reaches -1 | server, every tick | a shield that is up or dropped shatters and its battery is emptied; one waiting to return has its battery emptied; nothing turns on or returns while held |
| The modifier is gone | server | a shattered shield returns once the battery is full, no sooner than half a second later |
| Camera entity is the death camera | client | every HUD layer but chat is hidden; own held and worn things and shimmer are not drawn |
| Another player is invisible **and** at -1 | client | their held and worn things are not drawn |

Also relied on: Worms setting a swallowed player invisible, and removing the freeze in the same server tick as the
kill.

Without Worms, nothing sends these. To fake the freeze:

```
/attribute @s minecraft:movement_speed modifier add islandcraft_wormsofarrakis:freeze_speed -1 add_multiplied_total
/attribute @s minecraft:movement_speed modifier remove islandcraft_wormsofarrakis:freeze_speed
```
