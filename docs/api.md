# Equipment of Arrakis — client API

Since 0.4.0. Client only: do not touch it from code that runs on a dedicated server.

Since 0.6.0 the mod itself is needed on server and client and requires Curios. Whether a shield is up is decided by the
server; this API only draws what the server has said.

## `ShieldShimmerApi.wrap`

```java
// com.paulorchard.islandcraft.equipmentofarrakis.api.ShieldShimmerApi
public static SubmitNodeCollector wrap(SubmitNodeCollector collector);
```

Puts the **local player's** shield shimmer on arms that another mod draws. Draw the arms, and what is worn on them,
into the returned collector instead of `collector`.

**What gets a shimmer**

| Submitted through the result | Shimmer |
|---|---|
| `submitModelPart` (a bare arm, its sleeve included) | yes |
| `submitModel`, and so `EquipmentLayerRenderer.renderLayers` (armour, dye, trim, glint) | yes, once per model and pose |
| `submitItem` with `ItemDisplayContext.HEAD` | yes |
| `order(n)` | returns a collector that behaves the same |
| Anything else (custom geometry, block models, other items, text) | passed on, no shimmer |

Hand it nothing but the arms and what is on them. Anything else drawn as a model through it shimmers too.

**When it does nothing** (it returns `collector` itself): no shield up, including dropped and broken; spectator; a
screen or the HUD being drawn; an Iris shadow pass; the local player in a sandworm's death view.

**Invisible player:** model parts (and a `PlayerModel`) get nothing; other models, such as armour, still shimmer.
Whether to draw a bare arm at all stays your decision.

**Followed automatically:** the player's "Shield effect strength", the shader-pack strengths, breathing, hit and break.

**Rules**
- Call it each frame. The result holds that frame's look; do not keep it.
- Draw with the same collector calls you would use anyway. The shimmer needs the exact geometry of what it covers,
  and takes it from your submission.
- The stripe travels along **+y of the space your poses are in**. For camera-relative world drawing
  (`SubmitCustomGeometryEvent`) that is up.
- Passing a collector that already shimmers returns it unchanged.

**Later:** naming another player will be an added overload, `wrap(collector, player)`. This one will keep meaning the
local player.

## Using it as an optional dependency

**Compile.** Copy `IslandCraft-EquipmentOfArrakis-0.4.0.jar` into your mod's `libs/` and add to `build.gradle`:

```groovy
dependencies {
    compileOnly files('libs/IslandCraft-EquipmentOfArrakis-0.4.0.jar')
}
```

`compileOnly` means it is not packaged and not required. To run it in your dev client, put the same jar in `run/mods`,
and from 0.6.0 a Curios jar beside it.

**Declare** it, so that an older Equipment without the API is refused with a clear message
(`src/main/templates/META-INF/neoforge.mods.toml`):

```toml
[[dependencies.${mod_id}]]
    modId="islandcraft_equipmentofarrakis"
    type="optional"
    versionRange="[0.4.0,)"
    ordering="NONE"
    side="CLIENT"
```

**Guard.** Keep every mention of the API in one nested class that is only reached when the mod is loaded:

```java
final class EquipmentShimmer {
    private static final boolean PRESENT = ModList.get().isLoaded("islandcraft_equipmentofarrakis");

    static SubmitNodeCollector wrap(SubmitNodeCollector collector) {
        return PRESENT ? Calls.wrap(collector) : collector;
    }

    private static final class Calls {
        static SubmitNodeCollector wrap(SubmitNodeCollector collector) {
            return ShieldShimmerApi.wrap(collector);
        }
    }
}
```

**Use**, in a renderer that submits an arm and then its armour:

```java
SubmitNodeCollector output = EquipmentShimmer.wrap(event.getSubmitNodeCollector());
// ...use output for submitModelPart(...) and for EquipmentLayerRenderer.renderLayers(...)
```
