package com.paulorchard.islandcraft.equipmentofarrakis.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.core.CutterEffects;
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
    private static volatile CutterEffects effects = CutterEffects.DEFAULTS;

    private CutterTuningLoader() {}

    public static CutterTuning get() {
        return current;
    }

    /** The sparks, drips, burst and heat glow: the file's {@code effects} object. */
    public static CutterEffects effects() {
        return effects;
    }

    static void register(IEventBus modBus) {
        modBus.addListener((AddClientReloadListenersEvent event) -> event.addListener(
                EquipmentOfArrakis.id("cutter_ray_tuning"), (ResourceManagerReloadListener) CutterTuningLoader::reload));
    }

    private static void reload(ResourceManager manager) {
        Optional<Resource> resource = manager.getResource(FILE);
        if (resource.isEmpty()) {
            current = CutterTuning.DEFAULTS;
            effects = CutterEffects.DEFAULTS;
            EquipmentOfArrakis.LOGGER.info("CutterRay tuning loaded (defaults)");
            logEffects("defaults");
            return;
        }
        try (Reader reader = resource.get().openAsReader()) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            current = parse(json);
            EquipmentOfArrakis.LOGGER.info("CutterRay tuning loaded (file)");
            try {
                effects = effects(object(json, "effects"));
                logEffects(json.has("effects") ? "file" : "defaults, no effects object");
            } catch (Exception e) {
                effects = CutterEffects.DEFAULTS;
                logEffects("defaults, the effects object is broken: " + e);
            }
        } catch (Exception e) {
            current = CutterTuning.DEFAULTS;
            effects = CutterEffects.DEFAULTS;
            EquipmentOfArrakis.LOGGER.warn("CutterRay tuning file is broken, using defaults: {}", e.toString());
            EquipmentOfArrakis.LOGGER.info("CutterRay tuning loaded (defaults)");
            logEffects("defaults");
        }
    }

    private static void logEffects(String from) {
        CutterEffects e = effects;
        EquipmentOfArrakis.LOGGER.info("CutterRay effects tuning loaded ({}): sparks {}/tick, drips {}/s cool {} s, heat glow {}..{} px",
                from, e.sparks().perTick(), e.drips().perSecond(), e.drips().coolS(), e.heatGlow().startPx(),
                e.heatGlow().atBreakPx());
    }

    private static CutterEffects effects(JsonObject json) {
        CutterEffects d = CutterEffects.DEFAULTS;
        JsonObject s = object(json, "sparks");
        JsonObject r = object(json, "drips");
        JsonObject b = object(json, "burst");
        JsonObject h = object(json, "heat_glow");
        CutterEffects.Sparks ds = d.sparks();
        CutterEffects.Drips dr = d.drips();
        return new CutterEffects(
                new CutterEffects.Sparks(number(s, "per_tick", ds.perTick()), number(s, "speed", ds.speed()),
                        number(s, "speed_spread", ds.speedSpread()), number(s, "life_s", ds.lifeS()),
                        number(s, "cone_deg", ds.coneDeg()), number(s, "gravity", ds.gravity()),
                        number(s, "streak_s", ds.streakS()), number(s, "width_px", ds.widthPx()),
                        number(s, "bounce", ds.bounce()), colours(s, "colours", ds.colours())),
                new CutterEffects.Drips(number(r, "per_second", dr.perSecond()), number(r, "hang_s", dr.hangS()),
                        number(r, "slide_speed", dr.slideSpeed()), number(r, "detach_per_s", dr.detachPerS()),
                        number(r, "cool_s", dr.coolS()), number(r, "size_px", dr.sizePx()),
                        r.has("trail") ? r.get("trail").getAsBoolean() : dr.trail(), colours(r, "colours", dr.colours())),
                new CutterEffects.Burst((int) number(b, "sparks", d.burst().sparks()),
                        (int) number(b, "molten_bits", d.burst().moltenBits())),
                new CutterEffects.HeatGlow(number(h, "start_px", d.heatGlow().startPx()),
                        number(h, "at_break_px", d.heatGlow().atBreakPx()), colours(h, "colours", d.heatGlow().colours())));
    }

    /** A list of \"#rrggbb\" colours, at least one. */
    private static int[] colours(JsonObject json, String key, int[] fallback) {
        if (!json.has(key)) return fallback;
        var array = json.getAsJsonArray(key);
        if (array.isEmpty()) throw new IllegalArgumentException(key + " needs at least one colour");
        int[] out = new int[array.size()];
        for (int i = 0; i < out.length; i++) {
            JsonObject one = new JsonObject();
            one.add("c", array.get(i));
            out[i] = colour(one, "c", 0xFFFFFF);
        }
        return out;
    }

    private static CutterTuning parse(JsonObject json) {
        CutterTuning d = CutterTuning.DEFAULTS;
        JsonObject hand = object(json, "first_person_hand");
        JsonObject beam = object(json, "beam");
        JsonObject glow = object(json, "glow");
        JsonObject impact = object(json, "impact");
        return new CutterTuning(
                json.has("pal_pose") ? json.get("pal_pose").getAsBoolean() : d.palPose(),
                triple(hand, "translation", d.handTranslation()),
                triple(hand, "rotation", d.handRotation()),
                triple(hand, "scale", d.handScale()),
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
