package com.paulorchard.islandcraft.equipmentofarrakis.client;

import com.paulorchard.islandcraft.equipmentofarrakis.core.ShimmerLook;
import com.paulorchard.islandcraft.equipmentofarrakis.core.Strength;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * {@code config/islandcraft_equipmentofarrakis-client.toml}. Read every time it is used, so a saved file
 * takes effect without a restart.
 */
public final class ClientConfig {
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.IntValue EFFECT_STRENGTH;
    private static final ModConfigSpec.BooleanValue HIDE_BODY;
    private static final ModConfigSpec.BooleanValue SHOW_POWER_NUMBER;
    private static final ModConfigSpec.ConfigValue<String> COLOUR;
    private static final ModConfigSpec.ConfigValue<String> FLASH_COLOUR;
    private static final ModConfigSpec.IntValue THICKNESS;
    private static final ModConfigSpec.DoubleValue OPACITY;
    private static final ModConfigSpec.DoubleValue BREATHE_DEPTH;
    private static final ModConfigSpec.DoubleValue BREATHE_SECONDS;
    private static final ModConfigSpec.DoubleValue HIT_SECONDS;
    private static final ModConfigSpec.DoubleValue BREAK_SECONDS;
    private static final ModConfigSpec.DoubleValue BREAK_FLASH_SECONDS;

    private static final ModConfigSpec.DoubleValue WASH_OPACITY;
    private static final ModConfigSpec.DoubleValue STRIPE_OPACITY;
    private static final ModConfigSpec.DoubleValue FLASH_OPACITY;
    private static final ModConfigSpec.DoubleValue SWEEP_SECONDS;
    private static final ModConfigSpec.DoubleValue STRIPE_SPACING;

    private static final ModConfigSpec.ConfigValue<String> BODY_DIRECTION;
    private static final ModConfigSpec.DoubleValue BODY_SWEEP_SECONDS;
    private static final ModConfigSpec.DoubleValue BODY_STRIPE_SPACING;
    private static final ModConfigSpec.BooleanValue PUNCHY_STRIPE;

    private static final ModConfigSpec.DoubleValue SHADER_WASH_OPACITY;
    private static final ModConfigSpec.DoubleValue SHADER_STRIPE_OPACITY;
    private static final ModConfigSpec.DoubleValue SHADER_FLASH_OPACITY;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        EFFECT_STRENGTH = builder.comment("Strength of the shimmer on items and body, in percent. 100 is the intended look.",
                        "The hotbar glow is not changed by this.")
                .defineInRange("effectStrength", Strength.DEFAULT, Strength.MIN, Strength.MAX);
        SHOW_POWER_NUMBER = builder.comment("The worn battery's charge as a number above the XP level.")
                .define("showPowerNumber", true);
        builder.push("glow");
        COLOUR = builder.comment("Base colour, #rrggbb.").define("colour", "#ffb02e", ClientConfig::isColour);
        FLASH_COLOUR = builder.comment("Colour of the hit and break flashes.")
                .define("flashColour", "#ffe9a8", ClientConfig::isColour);
        THICKNESS = builder.comment("How far the glow reaches from the hotbar, in GUI pixels.")
                .defineInRange("thickness", 7, 1, 16);
        OPACITY = builder.comment("Opacity at the brightest point of the steady glow.")
                .defineInRange("opacity", 0.85, 0.05, 1.0);
        BREATHE_DEPTH = builder.comment("Share of that opacity lost at the dimmest point of the pulse.")
                .defineInRange("breatheDepth", 0.4, 0.0, 1.0);
        BREATHE_SECONDS = builder.comment("Length of one breathing pulse.")
                .defineInRange("breatheSeconds", 3.0, 0.2, 20.0);
        builder.pop();
        builder.push("timing");
        HIT_SECONDS = builder.comment("Length of the hit pulse.").defineInRange("hitSeconds", 0.15, 0.05, 2.0);
        BREAK_SECONDS = builder.comment("Length of the whole break, flash included.")
                .defineInRange("breakSeconds", 0.6, 0.1, 5.0);
        BREAK_FLASH_SECONDS = builder.comment("The part of breakSeconds before the glow splits.")
                .defineInRange("breakFlashSeconds", 0.12, 0.0, 1.0);
        builder.pop();
        builder.comment("Strength of the shimmer on items and body, and the held item's stripe.",
                "Colours and breathing pulse are the glow's.").push("item");
        WASH_OPACITY = builder.comment("Even colour over the whole item.")
                .defineInRange("washOpacity", 0.22, 0.0, 1.0);
        STRIPE_OPACITY = builder.comment("The stripe that sweeps along the item.")
                .defineInRange("stripeOpacity", 0.6, 0.0, 1.0);
        FLASH_OPACITY = builder.comment("Even colour at the height of a hit or break flash.")
                .defineInRange("flashOpacity", 0.55, 0.0, 1.0);
        SWEEP_SECONDS = builder.comment("Time for one stripe to reach where the one ahead of it was.")
                .defineInRange("sweepSeconds", 1.6, 0.2, 20.0);
        STRIPE_SPACING = builder.comment("Distance between stripes, in item widths.")
                .defineInRange("stripeSpacing", 1.2, 0.3, 8.0);
        builder.pop();
        builder.comment("The stripe on the body and arms. Its wash and stripe strengths are the item's.").push("body");
        BODY_DIRECTION = builder.comment("Which way the stripe travels: up or down.")
                .define("stripeDirection", "up", value -> "up".equals(value) || "down".equals(value));
        BODY_SWEEP_SECONDS = builder.comment("Time for one stripe to reach where the one ahead of it was.",
                        "The same value as item.sweepSeconds keeps body and item in step.",
                        "Speed is stripeSpacing divided by this, in blocks a second.")
                .defineInRange("sweepSeconds", 1.6, 0.2, 20.0);
        BODY_STRIPE_SPACING = builder.comment("Height between stripes, in blocks.")
                .defineInRange("stripeSpacing", 1.2, 0.3, 8.0);
        PUNCHY_STRIPE = builder.comment("Draw the moving stripe on Punchy's arms. Off leaves the breathing wash.")
                .define("punchyStripe", true);
        builder.pop();
        builder.comment("Used instead of the item strengths while an Iris shader pack is in use.").push("shaderPack");
        SHADER_WASH_OPACITY = builder.comment("Even colour over the whole item or body.")
                .defineInRange("washOpacity", 0.28, 0.0, 1.0);
        SHADER_STRIPE_OPACITY = builder.comment("The sweeping stripe.")
                .defineInRange("stripeOpacity", 0.43, 0.0, 1.0);
        SHADER_FLASH_OPACITY = builder.comment("Even colour at the height of a hit or break flash.")
                .defineInRange("flashOpacity", 0.5, 0.0, 1.0);
        builder.pop();
        builder.comment("When a sandworm of Worms of Arrakis takes you.").push("wormAttack");
        HIDE_BODY = builder.comment("Hide your body too while the view is the death camera's. Held items, armour and",
                        "the HUD are hidden either way.")
                .define("hideBody", false);
        builder.pop();
        SPEC = builder.build();
    }

    private ClientConfig() {}

    private static boolean isColour(Object value) {
        return value instanceof String text && text.matches("#[0-9a-fA-F]{6}");
    }

    private static int rgb(ModConfigSpec.ConfigValue<String> value) {
        return Integer.parseInt(value.get().substring(1), 16);
    }

    private static long millis(ModConfigSpec.DoubleValue seconds) {
        return Math.round(seconds.get() * 1000);
    }

    public static int effectStrength() { return EFFECT_STRENGTH.get(); }
    public static boolean hideBody() { return HIDE_BODY.get(); }
    public static boolean showPowerNumber() { return SHOW_POWER_NUMBER.get(); }
    public static int colour() { return rgb(COLOUR); }
    public static int flashColour() { return rgb(FLASH_COLOUR); }
    public static int thickness() { return THICKNESS.get(); }
    public static float opacity() { return OPACITY.get().floatValue(); }
    public static float breatheDepth() { return BREATHE_DEPTH.get().floatValue(); }
    public static float breatheSeconds() { return BREATHE_SECONDS.get().floatValue(); }
    public static long hitMillis() { return millis(HIT_SECONDS); }
    public static long breakMillis() { return millis(BREAK_SECONDS); }
    public static long breakFlashMillis() { return millis(BREAK_FLASH_SECONDS); }
    public static long bodySweepMillis() { return millis(BODY_SWEEP_SECONDS); }
    public static float bodyStripeSpacing() { return BODY_STRIPE_SPACING.get().floatValue(); }
    public static boolean bodyStripeUp() { return "up".equals(BODY_DIRECTION.get()); }
    public static boolean punchyStripe() { return PUNCHY_STRIPE.get(); }
    public static long sweepMillis() { return millis(SWEEP_SECONDS); }
    public static float stripeSpacing() { return STRIPE_SPACING.get().floatValue(); }

    public static ShimmerLook.Settings shimmer(boolean shaderPack) {
        return new ShimmerLook.Settings(
                (shaderPack ? SHADER_WASH_OPACITY : WASH_OPACITY).get().floatValue(),
                (shaderPack ? SHADER_STRIPE_OPACITY : STRIPE_OPACITY).get().floatValue(),
                (shaderPack ? SHADER_FLASH_OPACITY : FLASH_OPACITY).get().floatValue(),
                breatheSeconds(), breatheDepth(), breakMillis(), breakFlashMillis());
    }
}
