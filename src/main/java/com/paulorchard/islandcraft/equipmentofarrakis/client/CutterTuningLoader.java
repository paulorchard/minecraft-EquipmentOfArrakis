package com.paulorchard.islandcraft.equipmentofarrakis.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.core.CutterTuning;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;

import java.io.Reader;
import java.util.Optional;

/**
 * Reads {@code assets/islandcraft_equipmentofarrakis/cutter_ray/tuning.json} on every resource reload (F3 + T), through
 * the resource packs, so a pack with the same path replaces it. A missing or broken file gives the compiled defaults.
 */
public final class CutterTuningLoader {
    private static final Identifier FILE = EquipmentOfArrakis.id("cutter_ray/tuning.json");
    private static volatile CutterTuning current = CutterTuning.DEFAULTS;

    private CutterTuningLoader() {}

    public static CutterTuning get() {
        return current;
    }

    static void register(IEventBus modBus) {
        modBus.addListener((AddClientReloadListenersEvent event) -> event.addListener(
                EquipmentOfArrakis.id("cutter_ray_tuning"), (ResourceManagerReloadListener) CutterTuningLoader::reload));
    }

    private static void reload(ResourceManager manager) {
        Optional<Resource> resource = manager.getResource(FILE);
        if (resource.isEmpty()) {
            current = CutterTuning.DEFAULTS;
            EquipmentOfArrakis.LOGGER.info("CutterRay tuning loaded (defaults)");
            return;
        }
        try (Reader reader = resource.get().openAsReader()) {
            current = parse(JsonParser.parseReader(reader).getAsJsonObject());
            EquipmentOfArrakis.LOGGER.info("CutterRay tuning loaded (file)");
        } catch (Exception e) {
            current = CutterTuning.DEFAULTS;
            EquipmentOfArrakis.LOGGER.warn("CutterRay tuning file is broken, using defaults: {}", e.toString());
            EquipmentOfArrakis.LOGGER.info("CutterRay tuning loaded (defaults)");
        }
    }

    private static CutterTuning parse(JsonObject json) {
        CutterTuning d = CutterTuning.DEFAULTS;
        JsonObject hand = object(json, "first_person_hand");
        JsonObject first = object(json, "first_person_muzzle");
        JsonObject third = object(json, "third_person_muzzle");
        JsonObject beam = object(json, "beam");
        JsonObject glow = object(json, "glow");
        JsonObject impact = object(json, "impact");
        return new CutterTuning(
                json.has("pal_pose") ? json.get("pal_pose").getAsBoolean() : d.palPose(),
                triple(hand, "translation", d.handTranslation()),
                triple(hand, "rotation", d.handRotation()),
                triple(hand, "scale", d.handScale()),
                triple(first, "right_down_forward", d.firstMuzzle()),
                triple(third, "right_up_forward", d.thirdMuzzle()),
                number(third, "shoulder_drop", d.shoulderDrop()),
                number(beam, "thickness_px", d.beamPixels()),
                colour(beam, "colour", d.coreColour()),
                number(glow, "thickness_px", d.glowPixels()),
                colour(glow, "colour", d.glowColour()),
                number(glow, "alpha", d.glowAlpha()),
                number(beam, "ramp_ticks", d.rampTicks()),
                number(impact, "square_px", d.impactPixels()),
                number(impact, "square_lift", d.impactLift()),
                number(impact, "glow_px", d.impactGlowPixels()),
                number(impact, "glow_alpha", d.impactGlowAlpha()),
                number(impact, "glow_lift", d.impactGlowLift()),
                number(glow, "muzzle_glow_px", d.muzzleGlowPixels()));
    }

    /** "#rrggbb" (or "rrggbb"), or a number. */
    private static int colour(JsonObject json, String key, int fallback) {
        if (!json.has(key)) return fallback;
        var element = json.get(key);
        if (element.getAsJsonPrimitive().isNumber()) return element.getAsInt() & 0xFFFFFF;
        String text = element.getAsString().trim();
        return Integer.parseInt(text.startsWith("#") ? text.substring(1) : text, 16) & 0xFFFFFF;
    }

    private static JsonObject object(JsonObject json, String key) {
        return json.has(key) ? json.getAsJsonObject(key) : new JsonObject();
    }

    private static double number(JsonObject json, String key, double fallback) {
        return json.has(key) ? json.get(key).getAsDouble() : fallback;
    }

    private static double[] triple(JsonObject json, String key, double[] fallback) {
        if (!json.has(key)) return fallback;
        JsonElement element = json.get(key);
        var array = element.getAsJsonArray();
        if (array.size() != 3) throw new IllegalArgumentException(key + " needs 3 numbers");
        return new double[] {array.get(0).getAsDouble(), array.get(1).getAsDouble(), array.get(2).getAsDouble()};
    }
}
